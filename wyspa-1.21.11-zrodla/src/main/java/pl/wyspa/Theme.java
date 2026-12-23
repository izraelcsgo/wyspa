package pl.wyspa;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public enum Theme {
    CIEMNY("Ciemny", 0xF71C1C1E, 0xFF2C2C2E, 0xFF0A84FF, 0xFFFFFFFF, 0xFF98989F),
    JASNY("Jasny", 0xF0F2F2F5, 0xFFFFFFFF, 0xFF2F6BFF, 0xFF15151A, 0xFF66666F),
    SPOTIFY("Spotify", 0xF00C0C0C, 0xFF1A1A1A, 0xFF1DB954, 0xFFFFFFFF, 0xFFA7A7A7),
    FIOLET("Fiolet", 0xF0150F22, 0xFF241A38, 0xFFA66BFF, 0xFFFFFFFF, 0xFFAA9CC4),
    ROZ("Róż", 0xF01D0F16, 0xFF331A27, 0xFFFF5C9D, 0xFFFFFFFF, 0xFFC99AAE);

    public final String label;
    public final int bg, card, accent, text, dim;
    public static Theme current = CIEMNY;
    public static boolean slide = false;
    public static float hudX = 0.5f, hudY = 0.01f, hudScale = 1f;
    public static boolean island = true;

    Theme(String label, int bg, int card, int accent, int text, int dim) {
        this.label = label; this.bg = bg; this.card = card; this.accent = accent; this.text = text; this.dim = dim;
    }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("wyspa.txt"); }

    public static void load() {
        try {
            String[] s = Files.readString(file()).trim().split(",");
            current = valueOf(s[0]);
            slide = Boolean.parseBoolean(s[1]);
            hudX = Float.parseFloat(s[2]);
            hudY = Float.parseFloat(s[3]);
            hudScale = Float.parseFloat(s[4]);
            island = Boolean.parseBoolean(s[5]);
        } catch (IOException | RuntimeException ignored) { }
    }

    public static void save() {
        try { Files.writeString(file(), String.join(",", current.name(), "" + slide, "" + hudX, "" + hudY,
                "" + hudScale, "" + island)); }
        catch (IOException ignored) { }
    }
}
