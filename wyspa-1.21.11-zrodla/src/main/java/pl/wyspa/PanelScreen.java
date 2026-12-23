package pl.wyspa;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public class PanelScreen extends Screen {
    private static final String[] TABS = {"Gracze", "Profil", "Spotify", "Mody", "Ustawienia"};
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int W = 540, H = 460;
    private static int tab = 0;

    private record Button(int x, int y, int w, int h, Runnable action) { }

    private final List<Button> buttons = new ArrayList<>();
    private final long opened = System.currentTimeMillis();
    private String query = "";
    private float indicator = tab;
    private int scroll, px, py, mx, my;

    public PanelScreen() { super(Component.literal("Wyspa")); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        if (minecraft.level != null) renderBlurredBackground(g);
        g.fill(0, 0, width, height, 0x55000000);
    }

    /** Zmniejsza panel, gdy okno gry jest małe. */
    private float fit() {
        double f = Draw.factor();
        return (float) Math.min(1, Math.min(width * f / (W + 20), height * f / (H + 20)));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        double f = Draw.factor();
        int sw = (int) (width * f), sh = (int) (height * f);
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 260f);
        float ease = 1 - (1 - t) * (1 - t) * (1 - t);
        float s = fit() * (Theme.slide ? 1 : 0.9f + 0.1f * ease);
        float offset = Theme.slide ? (1 - ease) * sh : 0;
        px = (sw - W) / 2;
        py = (sh - H) / 2;
        // pozycja myszy w układzie panelu (po odwróceniu skali animacji)
        mx = (int) ((mouseX * f - sw / 2.0) / s + sw / 2.0);
        my = (int) ((mouseY * f - offset - sh / 2.0) / s + sh / 2.0);
        buttons.clear();

        Draw.begin(g);
        g.pose().translate(sw / 2f, sh / 2f + offset);
        g.pose().scale(s, s);
        g.pose().translate(-sw / 2f, -sh / 2f);

        Theme th = Theme.current;
        Draw.shadow(g, px, py, W, H, 24);
        Draw.round(g, px, py, W, H, 24, th.bg);

        Draw.round(g, px + 18, py + 18, 34, 34, 10, th.accent);
        Draw.center(g, "W", px + 35, py + 29, 0xFFFFFFFF);
        Draw.text(g, "Wyspa", px + 62, py + 20, 200, th.text);
        Draw.text(g, "Panel graczy", px + 62, py + 37, 200, th.dim);
        pill(g, px + W - 46, py + 21, 28, 28, "×", th.card, th.text, this::onClose);

        int online = 0, ping = 0;
        if (minecraft.getConnection() != null && minecraft.player != null) {
            online = minecraft.getConnection().getOnlinePlayers().size();
            PlayerInfo me = minecraft.getConnection().getPlayerInfo(minecraft.player.getUUID());
            if (me != null) ping = me.getLatency();
        }
        stat(g, 0, "ONLINE", 0xFF0A84FF, String.valueOf(online), "na serwerze");
        stat(g, 1, "PING", 0xFFBF5AF2, ping + " ms", "Twoje połączenie");
        stat(g, 2, "FPS", 0xFF30D158, String.valueOf(minecraft.getFps()), "klatek na sekundę");
        segments(g);

        int x = px + 18, y = py + 194, w = W - 36;
        if (tab == 0 || tab == 3) {
            Draw.round(g, x, y, w, 30, 11, th.card);
            boolean caret = System.currentTimeMillis() / 500 % 2 == 0;
            Draw.text(g, query.isEmpty() ? (tab == 0 ? "Szukaj gracza" : "Szukaj moda") : query + (caret ? "|" : ""),
                    x + 14, y + 10, w - 28, query.isEmpty() ? th.dim : th.text);
            y += 40;
        }
        switch (tab) {
            case 0 -> players(g, x, y, w, mouseX, mouseY);
            case 1 -> profile(g, x, y, w);
            case 2 -> spotify(g, x, y, w);
            case 3 -> mods(g, x, y, w);
            default -> settings(g, x, y, w);
        }
        Draw.end(g);
    }

    private boolean hover(int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void pill(GuiGraphics g, int x, int y, int w, int h, String label, int bg, int color, Runnable action) {
        Draw.round(g, x, y, w, h, h / 2, bg);
        if (hover(x, y, w, h)) Draw.round(g, x, y, w, h, h / 2, 0x22FFFFFF);
        Draw.center(g, label, x + w / 2, y + h / 2 - 5, color);
        buttons.add(new Button(x, y, w, h, action));
    }

    private void stat(GuiGraphics g, int i, String name, int dot, String value, String sub) {
        Theme th = Theme.current;
        int w = (W - 36 - 20) / 3, x = px + 18 + i * (w + 10), y = py + 66;
        Draw.round(g, x, y, w, 76, 16, th.card);
        Draw.round(g, x + 14, y + 13, 8, 8, 4, dot);
        Draw.text(g, name, x + 27, y + 12, w - 36, dot);
        Draw.big(g, value, x + 14, y + 28, th.text);
        Draw.text(g, sub, x + 14, y + 57, w - 24, th.dim);
    }

    private void segments(GuiGraphics g) {
        Theme th = Theme.current;
        int x = px + 18, y = py + 154, w = W - 36, each = (w - 4) / TABS.length;
        Draw.round(g, x, y, w, 30, 11, th.card);
        indicator += (tab - indicator) * 0.25f;
        Draw.round(g, x + 2 + Math.round(indicator * each), y + 2, each, 26, 9, (th.dim & 0xFFFFFF) | 0x66000000);
        for (int i = 0; i < TABS.length; i++) {
            int n = i;
            Draw.center(g, TABS[i], x + 2 + i * each + each / 2, y + 10, th.text);
            buttons.add(new Button(x + 2 + i * each, y, each, 30, () -> { tab = n; scroll = 0; query = ""; }));
        }
    }

    private void empty(GuiGraphics g, int x, int y, int w, String message) {
        Draw.round(g, x, y, w, 60, 16, Theme.current.card);
        Draw.center(g, message, x + w / 2, y + 25, Theme.current.dim);
    }

    private void players(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        if (minecraft.getConnection() == null || minecraft.level == null) return;
        Theme th = Theme.current;
        String q = query.toLowerCase(Locale.ROOT);
        List<PlayerInfo> list = minecraft.getConnection().getOnlinePlayers().stream()
                .filter(i -> i.getProfile().name().toLowerCase(Locale.ROOT).contains(q))
                .sorted(Comparator.comparing((PlayerInfo i) -> i.getProfile().name(), String.CASE_INSENSITIVE_ORDER))
                .toList();
        if (list.isEmpty()) { empty(g, x, y, w, "Brak wyników"); return; }
        int rows = Math.max(1, (py + H - 10 - y) / 54);
        scroll = Math.max(0, Math.min(scroll, list.size() - rows));
        ItemStack tooltip = ItemStack.EMPTY;
        for (int i = scroll; i < Math.min(list.size(), scroll + rows); i++) {
            PlayerInfo info = list.get(i);
            int ry = y + (i - scroll) * 54;
            Draw.round(g, x, ry, w, 48, 14, th.card);
            PlayerFaceRenderer.draw(g, info.getSkin(), x + 10, ry + 8, 32);
            Draw.text(g, info.getProfile().name(), x + 52, ry + 11, w - 230, th.text);
            Player p = minecraft.level.getPlayerByUUID(info.getProfile().id());
            if (p == null) {
                Draw.text(g, "poza zasięgiem", x + 52, ry + 28, w - 60, th.dim);
                continue;
            }
            Draw.text(g, String.format(Locale.ROOT, "❤ %.1f", p.getHealth() / 2), x + 52, ry + 28, 80, 0xFFFF453A);
            for (int n = 0; n < SLOTS.length; n++) {
                ItemStack stack = p.getItemBySlot(SLOTS[n]);
                int ix = x + w - 172 + n * 27, iy = ry + 12;
                Draw.round(g, ix, iy, 24, 24, 7, th.bg);
                if (stack.isEmpty()) continue;
                g.renderItem(stack, ix + 4, iy + 4);
                g.renderItemDecorations(font, stack, ix + 4, iy + 4);
                if (hover(ix, iy, 24, 24)) tooltip = stack;
            }
        }
        if (!tooltip.isEmpty()) g.setTooltipForNextFrame(font, tooltip, mouseX, mouseY);
    }

    private void profile(GuiGraphics g, int x, int y, int w) {
        if (minecraft.player == null || minecraft.getConnection() == null) return;
        Theme th = Theme.current;
        Player p = minecraft.player;
        Draw.round(g, x, y, w, 72, 16, th.card);
        PlayerInfo info = minecraft.getConnection().getPlayerInfo(p.getUUID());
        if (info != null) PlayerFaceRenderer.draw(g, info.getSkin(), x + 14, y + 12, 48);
        Draw.text(g, minecraft.getUser().getName(), x + 76, y + 22, w - 90, th.text);
        Draw.text(g, p.getUUID().toString(), x + 76, y + 42, w - 90, th.dim);
        String[][] rows = {
                {"Życie", String.format(Locale.ROOT, "%.1f / %.1f serc", p.getHealth() / 2, p.getMaxHealth() / 2)},
                {"Głód", p.getFoodData().getFoodLevel() + " / 20"},
                {"Poziom", String.valueOf(minecraft.player.experienceLevel)},
                {"Pozycja", p.blockPosition().toShortString()}};
        for (int i = 0; i < rows.length; i++) {
            int ry = y + 82 + i * 40;
            Draw.round(g, x, ry, w, 34, 12, th.card);
            Draw.text(g, rows[i][0], x + 14, ry + 12, 150, th.dim);
            Draw.text(g, rows[i][1], x + w - 14 - Draw.width(rows[i][1]), ry + 12, w, th.text);
        }
    }

    private void spotify(GuiGraphics g, int x, int y, int w) {
        Theme th = Theme.current;
        Draw.round(g, x, y, w, 130, 18, th.card);
        boolean has = !Spotify.title.isEmpty();
        Draw.center(g, has ? Spotify.title : "Włącz muzykę w aplikacji Spotify", x + w / 2, y + 22, th.text);
        Draw.center(g, has ? Spotify.artist : "", x + w / 2, y + 42, th.dim);
        pill(g, x + w / 2 - 150, y + 76, 90, 34, "Wstecz", th.bg, th.text, () -> Spotify.control(0));
        pill(g, x + w / 2 - 50, y + 76, 100, 34, Spotify.playing ? "Pauza" : "Odtwórz", 0xFF1DB954, 0xFFFFFFFF,
                () -> Spotify.control(1));
        pill(g, x + w / 2 + 60, y + 76, 90, 34, "Dalej", th.bg, th.text, () -> Spotify.control(2));
    }

    private void mods(GuiGraphics g, int x, int y, int w) {
        Theme th = Theme.current;
        String q = query.toLowerCase(Locale.ROOT);
        List<ModMetadata> list = FabricLoader.getInstance().getAllMods().stream()
                .map(m -> m.getMetadata())
                .filter(m -> m.getName().toLowerCase(Locale.ROOT).contains(q))
                .sorted(Comparator.comparing(ModMetadata::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
        if (list.isEmpty()) { empty(g, x, y, w, "Brak wyników"); return; }
        int rows = Math.max(1, (py + H - 10 - y) / 40);
        scroll = Math.max(0, Math.min(scroll, list.size() - rows));
        for (int i = scroll; i < Math.min(list.size(), scroll + rows); i++) {
            ModMetadata m = list.get(i);
            int ry = y + (i - scroll) * 40;
            Draw.round(g, x, ry, w, 34, 12, th.card);
            Draw.text(g, m.getName(), x + 14, ry + 12, w - 170, th.text);
            Draw.text(g, m.getVersion().getFriendlyString(), x + w - 144, ry + 12, 130, th.dim);
        }
    }

    private void settings(GuiGraphics g, int x, int y, int w) {
        Theme th = Theme.current;
        int half = (w - 10) / 2;
        pill(g, x, y, half, 36, "Wszystkie opcje", th.card, th.text,
                () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
        pill(g, x + half + 10, y, half, 36, "Grafika", th.card, th.text,
                () -> minecraft.setScreen(new VideoSettingsScreen(this, minecraft, minecraft.options)));
        pill(g, x, y + 44, half, 36, "Dźwięk", th.card, th.text,
                () -> minecraft.setScreen(new SoundOptionsScreen(this, minecraft.options)));
        pill(g, x + half + 10, y + 44, half, 36, "Sterowanie", th.card, th.text,
                () -> minecraft.setScreen(new ControlsScreen(this, minecraft.options)));
        Draw.text(g, "MOTYW", x + 4, y + 100, w, th.dim);
        Theme[] all = Theme.values();
        int each = (w - (all.length - 1) * 8) / all.length;
        for (int i = 0; i < all.length; i++) {
            Theme theme = all[i];
            pill(g, x + i * (each + 8), y + 120, each, 34, theme.label,
                    theme == th ? theme.accent : th.card, theme == th ? 0xFFFFFFFF : th.text,
                    () -> { Theme.current = theme; Theme.save(); });
        }
        pill(g, x, y + 168, w, 36, "Animacja otwierania: " + (Theme.slide ? "wysuwanie" : "powiększanie"),
                th.card, th.text, () -> { Theme.slide = !Theme.slide; Theme.save(); });
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (Button b : List.copyOf(buttons)) {
                if (hover(b.x, b.y, b.w, b.h)) {
                    b.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double dx, double dy) {
        scroll = Math.max(0, scroll - (int) Math.signum(dy));
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if ((tab == 0 || tab == 3) && query.length() < 32 && event.codepoint() >= 32) {
            query += new String(Character.toChars(event.codepoint()));
            scroll = 0;
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (Wyspa.openKey.matches(event)) {
            onClose();
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_BACKSPACE && !query.isEmpty()) {
            query = query.substring(0, query.length() - 1);
            scroll = 0;
            return true;
        }
        return super.keyPressed(event);
    }
}
