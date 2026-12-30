package com.heavenlypath.client;

import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Posisi HUD disimpan di config/heavenlypath-hud.properties */
public final class HudConfig {
    public static int x = 8, y = 8;
    public static float scale = 1f;

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("heavenlypath-hud.properties");
    }

    public static void load() {
        if (!Files.exists(file())) return;
        try (Reader r = Files.newBufferedReader(file())) {
            Properties p = new Properties();
            p.load(r);
            x = Integer.parseInt(p.getProperty("x", "8"));
            y = Integer.parseInt(p.getProperty("y", "8"));
            scale = Float.parseFloat(p.getProperty("scale", "1"));
        } catch (IOException | NumberFormatException e) {
            reset();
        }
    }

    public static void save() {
        try (Writer w = Files.newBufferedWriter(file())) {
            Properties p = new Properties();
            p.setProperty("x", String.valueOf(x));
            p.setProperty("y", String.valueOf(y));
            p.setProperty("scale", String.valueOf(scale));
            p.store(w, "Heavenly Path HUD");
        } catch (IOException e) {
            System.err.println("Gagal menyimpan HUD: " + e.getMessage());
        }
    }

    public static void reset() {
        x = 8;
        y = 8;
        scale = 1f;
    }
    private HudConfig() {}
}
