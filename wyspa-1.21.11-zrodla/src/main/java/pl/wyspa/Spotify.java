package pl.wyspa;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Czyta tytuł z lokalnej aplikacji Spotify. Bez logowania i bez kluczy API. */
public final class Spotify {
    private static final String OS = System.getProperty("os.name").toLowerCase();
    public static volatile String artist = "";
    public static volatile String title = "";
    public static volatile boolean playing = false;
    private static volatile boolean running = true;
    private static volatile Process process;

    public static void start() {
        Thread t = new Thread(Spotify::loop, "wyspa-spotify");
        t.setDaemon(true);
        t.start();
    }

    public static void stop() {
        running = false;
        if (process != null) process.destroy();
    }

    private static void loop() {
        try {
            if (OS.contains("win")) windows();
            else {
                while (running) {
                    if (OS.contains("mac")) {
                        update(read("osascript", "-e", "if application \"Spotify\" is running then tell application \"Spotify\" to if player state is playing then return artist of current track & \" - \" & name of current track"));
                    } else {
                        String status = read("playerctl", "-p", "spotify", "status");
                        update(status.equals("Playing") ? read("playerctl", "-p", "spotify", "metadata", "--format", "{{artist}} - {{title}}") : "");
                    }
                    Thread.sleep(1500);
                }
            }
        } catch (IOException | InterruptedException e) {
            playing = false;
        }
    }

    private static void windows() throws IOException {
        String script = "[Console]::OutputEncoding=[Text.Encoding]::UTF8; "
                + "while(Get-Process -Id " + ProcessHandle.current().pid() + " -ErrorAction SilentlyContinue){"
                + "$t=(Get-Process Spotify -ErrorAction SilentlyContinue | Where-Object {$_.MainWindowTitle} | Select-Object -First 1).MainWindowTitle; "
                + "Write-Output ('T:'+$t); Start-Sleep -Milliseconds 1000}";
        process = new ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-Command", script)
                .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while (running && (line = in.readLine()) != null) {
                if (line.startsWith("T:")) update(line.substring(2));
            }
        }
    }

    private static String read(String... cmd) throws IOException, InterruptedException {
        Process p = new ProcessBuilder(cmd).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        p.waitFor();
        return out;
    }

    /** Tytuł "Wykonawca - Utwór" oznacza odtwarzanie, "Spotify Premium" itp. oznacza pauzę. */
    private static void update(String s) {
        int i = s.indexOf(" - ");
        playing = i > 0;
        if (playing) {
            artist = s.substring(0, i).trim();
            title = s.substring(i + 3).trim();
        }
    }

    /** action: 0 = poprzedni, 1 = play/pauza, 2 = następny */
    public static void control(int action) {
        String[] cmd;
        if (OS.contains("win")) {
            int key = new int[] {177, 179, 176}[action];
            cmd = new String[] {"powershell", "-NoProfile", "-Command", "(New-Object -ComObject WScript.Shell).SendKeys([char]" + key + ")"};
        } else if (OS.contains("mac")) {
            String verb = new String[] {"previous track", "playpause", "next track"}[action];
            cmd = new String[] {"osascript", "-e", "tell application \"Spotify\" to " + verb};
        } else {
            cmd = new String[] {"playerctl", "-p", "spotify", new String[] {"previous", "play-pause", "next"}[action]};
        }
        try { new ProcessBuilder(cmd).start(); }
        catch (IOException ignored) { }
    }
}
