package pl.wyspa;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public final class Theme {
    public static final int[] ACCENTS = {0xFF0A84FF, 0xFF1DB954, 0xFFA66BFF, 0xFFFF5C9D,
            0xFFFF453A, 0xFFFF9F0A, 0xFFE5B800, 0xFF00B8C4};
    /** tło, karta, tekst, tekst przygaszony */
    public static final int[][] BACKGROUNDS = {
            {0xF71C1C1E, 0xFF2C2C2E, 0xFFFFFFFF, 0xFF98989F},
            {0xF7000000, 0xFF161616, 0xFFFFFFFF, 0xFF8E8E93},
            {0xF70F1626, 0xFF1A2540, 0xFFFFFFFF, 0xFF97A3C0},
            {0xF7150F22, 0xFF241A38, 0xFFFFFFFF, 0xFFAA9CC4},
            {0xF71D0F16, 0xFF331A27, 0xFFFFFFFF, 0xFFC99AAE},
            {0xF70E1A14, 0xFF182C22, 0xFFFFFFFF, 0xFF93B5A2},
            {0xF7F2F2F5, 0xFFFFFFFF, 0xFF15151A, 0xFF66666F}};

    public final int bg, card, accent, text, dim;
    public static int accentIndex = 0, backgroundIndex = 0;
    public static Theme current = new Theme();

    private Theme() {
        int[] b = BACKGROUNDS[backgroundIndex];
        bg = b[0]; card = b[1]; text = b[2]; dim = b[3];
        accent = ACCENTS[accentIndex];
    }

    public static void colors(int accent, int background) {
        accentIndex = Math.floorMod(accent, ACCENTS.length);
        backgroundIndex = Math.floorMod(background, BACKGROUNDS.length);
        current = new Theme();
    }

    public static boolean slide = false;
    public static float hudX = 0.5f, hudY = 0.01f, hudScale = 1f;
    public static boolean island = true;

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("wyspa.txt"); }

    public static void load() {
        try {
            String[] s = Files.readString(file()).trim().split(",");
            if (s[0].contains(":")) {
                String[] c = s[0].split(":");
                colors(Integer.parseInt(c[0]), Integer.parseInt(c[1]));
            }
            slide = Boolean.parseBoolean(s[1]);
            hudX = Float.parseFloat(s[2]);
            hudY = Float.parseFloat(s[3]);
            hudScale = Float.parseFloat(s[4]);
            island = Boolean.parseBoolean(s[5]);
        } catch (IOException | RuntimeException ignored) { }
    }

    public static void save() {
        try { Files.writeString(file(), String.join(",", accentIndex + ":" + backgroundIndex, "" + slide, "" + hudX, "" + hudY,
                "" + hudScale, "" + island)); }
        catch (IOException ignored) { }
    }
}
