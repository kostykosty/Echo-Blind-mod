package dev.echoblind.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;

public final class EchoConfig {
    private static final Gson G = new GsonBuilder().setPrettyPrinting().create();
    private static final Path P = FabricLoader.getInstance().getConfigDir().resolve("echo-blind.json");
    private static EchoConfig I;

    public boolean enabled = true, showSoundIds = false, obstacleHints = true, particles = true,
            footsteps = true, hostileMobs = true, blocks = true, environment = true,
            performanceMode = false, testMode = false;
    public float minVolume = .04f, volumeMultiplier = 1, maxRadius = 36, minRadius = 4,
            waveDuration = 2.8f, waveSpeed = 18, opacity = .88f, glow = 1,
            blindnessOpacity = .35f;
    public int maxWaves = 32, color = 0xFF45E8FF, updateRate = 2, gridResolution = 2;

    public static EchoConfig get() {
        if (I == null) load();
        return I;
    }

    public static void load() {
        try {
            if (Files.exists(P)) I = G.fromJson(Files.readString(P), EchoConfig.class);
        } catch (Exception ignored) {}
        if (I == null) I = new EchoConfig();
        // Backward-compatible defaults for fields absent in older config files.
        if (I.maxWaves <= 0) I.maxWaves = 32;
        if (I.blindnessOpacity <= 0 || I.blindnessOpacity > 1) I.blindnessOpacity = .35f;
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(P.getParent());
            Files.writeString(P, G.toJson(I == null ? new EchoConfig() : I));
        } catch (Exception ignored) {}
    }
}
