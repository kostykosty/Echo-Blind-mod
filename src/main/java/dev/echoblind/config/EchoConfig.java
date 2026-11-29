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
            performanceMode = false, testMode = false, mapEnabled = false;
    public String excludedBlocks = "minecraft:redstone_wire,minecraft:repeater,minecraft:comparator,minecraft:redstone_torch,minecraft:redstone_wall_torch";
    public String excludedItems = "minecraft:redstone";
    public String excludedEntities = "";
    public float minVolume = .04f, volumeMultiplier = 1, maxRadius = 36, minRadius = 4,
            waveDuration = 2.8f, waveSpeed = 18, opacity = .88f, glow = 1,
            blindnessOpacity = .35f;
    public int maxWaves = 16, color = 0xFF45E8FF, updateRate = 2, gridResolution = 2,
            mapX = 8, mapY = 8, mapSize = 128, sourceCooldownMs = 650;

    public static EchoConfig get() {
        if (I == null) load();
        return I;
    }

    public static void load() {
        try {
            if (Files.exists(P)) I = G.fromJson(Files.readString(P), EchoConfig.class);
        } catch (Exception ignored) {}
        if (I == null) I = new EchoConfig();
        if (I.maxWaves <= 0) I.maxWaves = 16;
        if (I.blindnessOpacity < 0 || I.blindnessOpacity > 1) I.blindnessOpacity = .35f;
        if (I.mapSize < 64 || I.mapSize > 256) I.mapSize = 128;
        if (I.sourceCooldownMs < 100 || I.sourceCooldownMs > 3000) I.sourceCooldownMs = 650;
        if (I.excludedBlocks == null) I.excludedBlocks = "";
        if (I.excludedItems == null) I.excludedItems = "";
        if (I.excludedEntities == null) I.excludedEntities = "";
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(P.getParent());
            Files.writeString(P, G.toJson(I == null ? new EchoConfig() : I));
        } catch (Exception ignored) {}
    }
}
