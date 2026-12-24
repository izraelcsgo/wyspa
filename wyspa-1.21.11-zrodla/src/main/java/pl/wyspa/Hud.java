package pl.wyspa;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Dodatkowe elementy HUD, ramka celu i efekty uderzeń. */
public final class Hud {
    public static final class Element {
        final String id;
        float x, y, scale = 1;
        final int[] bounds = new int[4];
        Element(String id, float x, float y) { this.id = id; this.x = x; this.y = y; }
    }

    static final Element FPS = new Element("fps", 0.01f, 0.02f);
    static final Element ARMOR = new Element("armor", 0.01f, 0.40f);
    static final Element TARGET = new Element("target", 0.57f, 0.58f);
    static final Element[] ALL = {FPS, ARMOR, TARGET};
    static final String[] EFFECTS = {"Krytyk", "Magia", "Serca", "Iskry", "Ogień"};

    static boolean fps = true, armor = true, box = true, card = true, effects = true, glass = false;
    static int effect = 0;

    private static LivingEntity target;
    private static long hitAt;

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("wyspa-hud.properties"); }

    static void load() {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file())) { p.load(r); }
        catch (IOException e) { return; }
        fps = Boolean.parseBoolean(p.getProperty("fps", "true"));
        armor = Boolean.parseBoolean(p.getProperty("armor", "true"));
        box = Boolean.parseBoolean(p.getProperty("box", "true"));
        card = Boolean.parseBoolean(p.getProperty("card", "true"));
        effects = Boolean.parseBoolean(p.getProperty("effects", "true"));
        glass = Boolean.parseBoolean(p.getProperty("glass", "false"));
        try {
            effect = Math.floorMod(Integer.parseInt(p.getProperty("effect", "0")), EFFECTS.length);
            for (Element e : ALL) {
                e.x = Float.parseFloat(p.getProperty(e.id + ".x", "" + e.x));
                e.y = Float.parseFloat(p.getProperty(e.id + ".y", "" + e.y));
                e.scale = Float.parseFloat(p.getProperty(e.id + ".s", "1"));
            }
        } catch (NumberFormatException ignored) { }
    }

    static void save() {
        Properties p = new Properties();
        p.setProperty("fps", "" + fps);
        p.setProperty("armor", "" + armor);
        p.setProperty("box", "" + box);
        p.setProperty("card", "" + card);
        p.setProperty("effects", "" + effects);
        p.setProperty("glass", "" + glass);
        p.setProperty("effect", "" + effect);
        for (Element e : ALL) {
            p.setProperty(e.id + ".x", "" + e.x);
            p.setProperty(e.id + ".y", "" + e.y);
            p.setProperty(e.id + ".s", "" + e.scale);
        }
        try (Writer w = Files.newBufferedWriter(file())) { p.store(w, "Wyspa"); }
        catch (IOException ignored) { }
    }

    static void registerHits() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            Minecraft mc = Minecraft.getInstance();
            if (world.isClientSide() && player == mc.player && entity instanceof LivingEntity living) {
                target = living;
                hitAt = System.currentTimeMillis();
                if (effects) {
                    SimpleParticleType[] types = {ParticleTypes.CRIT, ParticleTypes.ENCHANTED_HIT,
                            ParticleTypes.HEART, ParticleTypes.END_ROD, ParticleTypes.FLAME};
                    mc.particleEngine.createTrackingEmitter(living, types[effect]);
                }
            }
            return InteractionResult.PASS;
        });
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.level == null) return;
        if (mc.screen instanceof PanelScreen || mc.screen instanceof HudEditScreen) return;
        Draw.begin(g);
        if (box) drawBox(g, delta.getGameTimeDeltaPartialTick(true));
        drawElements(g, false);
        Draw.end(g);
    }

    /** Cel tylko przez 5 s od trafienia i tylko gdy naprawdę go widać. */
    private static LivingEntity visibleTarget() {
        Minecraft mc = Minecraft.getInstance();
        LivingEntity t = target;
        if (t == null || System.currentTimeMillis() - hitAt > 5000 || t.level() != mc.level
                || !t.isAlive() || t.isInvisible() || mc.player.distanceTo(t) > 32
                || !mc.player.hasLineOfSight(t)) return null;
        return t;
    }

    private static void drawBox(GuiGraphics g, float partial) {
        Minecraft mc = Minecraft.getInstance();
        LivingEntity t = visibleTarget();
        if (t == null || !mc.options.getCameraType().isFirstPerson()) return;
        Vec3 eye = mc.player.getEyePosition(partial);
        double yaw = Math.toRadians(mc.player.getViewYRot(partial));
        double pitch = Math.toRadians(mc.player.getViewXRot(partial));
        Vec3 forward = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 up = right.cross(forward);
        double fov = mc.options.fov().get() * (mc.player.isSprinting() ? 1.15 : 1);
        double screenW = g.guiWidth() * Draw.factor(), screenH = g.guiHeight() * Draw.factor();
        double focal = screenH / 2 / Math.tan(Math.toRadians(fov) / 2);
        Vec3 base = t.getPosition(partial);
        double half = t.getBbWidth() / 2 + 0.1, height = t.getBbHeight() + 0.1;
        double minX = 1e9, minY = 1e9, maxX = -1e9, maxY = -1e9;
        for (int i = 0; i < 8; i++) {
            Vec3 d = base.add((i & 1) == 0 ? -half : half, (i & 2) == 0 ? 0 : height, (i & 4) == 0 ? -half : half)
                    .subtract(eye);
            double depth = d.dot(forward);
            if (depth < 0.1) return;
            double sx = screenW / 2 + d.dot(right) / depth * focal;
            double sy = screenH / 2 - d.dot(up) / depth * focal;
            minX = Math.min(minX, sx); maxX = Math.max(maxX, sx);
            minY = Math.min(minY, sy); maxY = Math.max(maxY, sy);
        }
        int x = (int) minX, y = (int) minY, w = (int) (maxX - minX), h = (int) (maxY - minY);
        int len = Math.max(4, Math.min(w, h) / 4), c = Theme.current.accent;
        for (int sideX = 0; sideX < 2; sideX++) {
            for (int sideY = 0; sideY < 2; sideY++) {
                Draw.round(g, sideX == 0 ? x : x + w - len, sideY == 0 ? y : y + h - 3, len, 3, 1, c);
                Draw.round(g, sideX == 0 ? x : x + w - 3, sideY == 0 ? y : y + h - len, 3, len, 1, c);
            }
        }
    }

    /** preview = tryb edycji, pokazuje przykładowe dane. Wywoływać między Draw.begin i Draw.end. */
    static void drawElements(GuiGraphics g, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        Theme th = Theme.current;
        if (fps) {
            open(g, FPS, 92, 32);
            Draw.round(g, 0, 0, 92, 32, 16, th.bg);
            Draw.center(g, mc.getFps() + " FPS", 46, 12, th.text);
            g.pose().popMatrix();
        }
        if (armor && mc.player != null) {
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                    EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
            open(g, ARMOR, 96, 148);
            Draw.round(g, 0, 0, 96, 148, 18, th.bg);
            for (int i = 0; i < slots.length; i++) {
                ItemStack s = mc.player.getItemBySlot(slots[i]);
                int y = 8 + i * 27;
                Draw.round(g, 8, y, 24, 24, 8, th.card);
                if (s.isEmpty()) continue;
                g.renderItem(s, 12, y + 4);
                String text = s.isDamageableItem()
                        ? String.format(Locale.ROOT, "%d%%", 100 * (s.getMaxDamage() - s.getDamageValue()) / s.getMaxDamage())
                        : "x" + s.getCount();
                Draw.text(g, text, 40, y + 8, 52, th.text);
            }
            g.pose().popMatrix();
        }
        LivingEntity t = card ? visibleTarget() : null;
        if (card && (t != null || preview)) {
            float hp = t == null ? 14 : t.getHealth(), max = t == null ? 20 : t.getMaxHealth();
            open(g, TARGET, 190, 56);
            Draw.round(g, 0, 0, 190, 56, 18, th.bg);
            Draw.text(g, t == null ? "Cel" : t.getName().getString(), 14, 11, 100, th.text);
            String value = String.format(Locale.ROOT, "%.1f ❤", hp / 2);
            Draw.text(g, value, 176 - Draw.width(value), 11, 70, th.dim);
            Draw.round(g, 14, 34, 162, 8, 4, th.card);
            int fill = Math.round(162 * Math.max(0, Math.min(1, hp / max)));
            if (fill >= 8) Draw.round(g, 14, 34, fill, 8, 4, 0xFF30D158);
            g.pose().popMatrix();
        }
    }

    private static void open(GuiGraphics g, Element e, int w, int h) {
        int screenW = (int) (g.guiWidth() * Draw.factor()), screenH = (int) (g.guiHeight() * Draw.factor());
        int realW = Math.round(w * e.scale), realH = Math.round(h * e.scale);
        int x = Math.max(2, Math.min(screenW - realW - 2, Math.round(e.x * screenW)));
        int y = Math.max(2, Math.min(screenH - realH - 2, Math.round(e.y * screenH)));
        e.bounds[0] = x; e.bounds[1] = y; e.bounds[2] = realW; e.bounds[3] = realH;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(e.scale, e.scale);
    }
}
