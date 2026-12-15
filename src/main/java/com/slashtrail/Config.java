package com.slashtrail;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Config sederhana: .minecraft/config/slash_trail.properties (dibuat otomatis). */
public final class Config {
    public static boolean enabled = true;
    public static boolean swordsOnly = true;      // hanya item di tag pedang
    public static boolean firstPerson = true;     // tampilkan trail di first person
    public static int lifetime = 4;               // umur partikel (tick); Bedrock: tiap segmen pita hilang dalam 0,2 dtk = 4 tick
    public static float size = 0.07f;             // setengah lebar partikel (blok); lebar jejak = 2x nilai ini
    public static float firstPersonScale = 0.5f;  // pengecil ukuran di first person (partikel sangat dekat kamera)
    public static float alpha = 0.6f;             // kepekatan awal jejak (0..1)
    public static int density = 9;                // jumlah titik sepanjang bilah per irisan
    public static int substeps = 4;               // irisan per tick (makin besar makin halus)
    public static int color = 0xFFFFFF;           // warna RGB (hex)
    public static double armLength = 0.62;        // jarak bahu ke tangan
    public static double bladeStart = 0.15;       // awal bilah dari tangan
    public static double bladeLength = 1.0;       // panjang bilah
    public static double sweepStart = 0.7;        // sudut sapuan awal (radian, + = ke sisi tangan)
    public static double sweepEnd = -0.9;         // sudut sapuan akhir

    /** Naik tiap kali default berubah; file config lama dengan versi lebih rendah diabaikan dan ditulis ulang. */
    private static final int VERSION = 2;

    private Config() {}

    public static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("slash_trail.properties");
        Properties p = new Properties();
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file)) {
                p.load(r);
            } catch (IOException ignored) {
            }
        }
        if ((int) num(p, "config_version", 1) < VERSION) p.clear();
        enabled = bool(p, "enabled", enabled);
        swordsOnly = bool(p, "swords_only", swordsOnly);
        firstPerson = bool(p, "first_person", firstPerson);
        lifetime = Math.max(2, (int) num(p, "lifetime", lifetime));
        size = (float) num(p, "size", size);
        firstPersonScale = (float) num(p, "first_person_scale", firstPersonScale);
        alpha = (float) num(p, "alpha", alpha);
        density = Math.max(2, (int) num(p, "density", density));
        substeps = Math.max(1, (int) num(p, "substeps", substeps));
        try {
            color = Integer.parseInt(p.getProperty("color", String.format("%06X", color)).replace("#", ""), 16) & 0xFFFFFF;
        } catch (NumberFormatException ignored) {
        }
        armLength = num(p, "arm_length", armLength);
        bladeStart = num(p, "blade_start", bladeStart);
        bladeLength = num(p, "blade_length", bladeLength);
        sweepStart = num(p, "sweep_start", sweepStart);
        sweepEnd = num(p, "sweep_end", sweepEnd);

        Properties out = new Properties();
        out.setProperty("enabled", String.valueOf(enabled));
        out.setProperty("swords_only", String.valueOf(swordsOnly));
        out.setProperty("first_person", String.valueOf(firstPerson));
        out.setProperty("lifetime", String.valueOf(lifetime));
        out.setProperty("config_version", String.valueOf(VERSION));
        out.setProperty("size", String.valueOf(size));
        out.setProperty("first_person_scale", String.valueOf(firstPersonScale));
        out.setProperty("alpha", String.valueOf(alpha));
        out.setProperty("density", String.valueOf(density));
        out.setProperty("substeps", String.valueOf(substeps));
        out.setProperty("color", String.format("%06X", color));
        out.setProperty("arm_length", String.valueOf(armLength));
        out.setProperty("blade_start", String.valueOf(bladeStart));
        out.setProperty("blade_length", String.valueOf(bladeLength));
        out.setProperty("sweep_start", String.valueOf(sweepStart));
        out.setProperty("sweep_end", String.valueOf(sweepEnd));
        try (Writer w = Files.newBufferedWriter(file)) {
            out.store(w, "Slash Trail config");
        } catch (IOException ignored) {
        }
    }

    private static boolean bool(Properties p, String k, boolean d) {
        return Boolean.parseBoolean(p.getProperty(k, String.valueOf(d)));
    }

    private static double num(Properties p, String k, double d) {
        try {
            return Double.parseDouble(p.getProperty(k, String.valueOf(d)));
        } catch (NumberFormatException e) {
            return d;
        }
    }
}
