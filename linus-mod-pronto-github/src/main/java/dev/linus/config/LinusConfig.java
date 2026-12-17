package dev.linus.config;

import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.file.*;

/** Live-reloadable server configuration; edit config/linus.json, then run /linus reload. */
public final class LinusConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("linus.json");
    private static final com.google.gson.Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static LinusConfig CURRENT = defaults();
    public boolean enabled = true;
    /** 0.25 = rarer events, 1 = intended cadence, 2 = more frequent. */
    public double eventFrequency = 1.0;
    /** 0..1: higher values increase proximity, persistence and chase odds. */
    public double aggression = 0.45;
    public double chaseFrequency = 0.22;
    public double soundIntensity = 0.8;
    public double psychologicalDifficulty = 0.65;
    public boolean blockDestruction = false;
    public boolean appearInStructures = true;
    public boolean stalking = true;
    public boolean mimicry = true;
    public boolean ambientEvents = true;
    public boolean pursuit = true;
    public boolean doorAndLightInterference = true;

    private static LinusConfig defaults() { return new LinusConfig(); }
    public static LinusConfig get() { return CURRENT; }
    public static void load() {
        try {
            Files.createDirectories(FILE.getParent());
            if (Files.exists(FILE)) {
                LinusConfig c = GSON.fromJson(Files.readString(FILE), LinusConfig.class);
                if (c != null) CURRENT = c;
            } else { CURRENT = defaults(); save(); }
            CURRENT.sanitize();
        } catch (Exception e) { System.err.println("[Linus] Could not load config: " + e); CURRENT = defaults(); }
    }
    public static void save() {
        try { Files.createDirectories(FILE.getParent()); Files.writeString(FILE, GSON.toJson(CURRENT)); }
        catch (IOException e) { System.err.println("[Linus] Could not save config: " + e); }
    }
    private void sanitize() {
        eventFrequency = clamp(eventFrequency, 0, 3); aggression = clamp(aggression, 0, 1);
        chaseFrequency = clamp(chaseFrequency, 0, 1); soundIntensity = clamp(soundIntensity, 0, 1);
        psychologicalDifficulty = clamp(psychologicalDifficulty, 0, 1);
    }
    private static double clamp(double n, double lo, double hi) { return Math.max(lo, Math.min(hi, n)); }
}
