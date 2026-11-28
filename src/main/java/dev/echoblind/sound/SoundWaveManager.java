package dev.echoblind.sound;

import dev.echoblind.config.EchoConfig;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class SoundWaveManager {
    private static final ArrayDeque<SoundWave> Q = new ArrayDeque<>();

    private SoundWaveManager() {}

    public static void onSound(SoundInstance sound) {
        if (sound == null) return;

        // SoundSystem can call play() while resources are being reloaded.
        // Some SoundInstance implementations are not fully resolved at that point.
        // Never let an unavailable sound/resource crash the render thread.
        try {
            EchoConfig config = EchoConfig.get();
            if (config == null || !config.enabled) return;

            float volume = sound.getVolume();
            if (!Float.isFinite(volume) || volume < config.minVolume || volume <= 0.0f) return;

            Identifier soundId = sound.getId();
            if (soundId == null) return;

            String path = soundId.getPath().toLowerCase(Locale.ROOT);
            if ((path.contains("step") || path.contains("footstep")) && !config.footsteps) return;

            SoundCategory category = sound.getCategory();
            if (category == null) return;
            if (category == SoundCategory.HOSTILE && !config.hostileMobs) return;
            if (category == SoundCategory.BLOCKS && !config.blocks) return;
            if ((category == SoundCategory.WEATHER || category == SoundCategory.AMBIENT)
                    && !config.environment) return;

            double x = sound.getX();
            double y = sound.getY();
            double z = sound.getZ();
            float pitch = sound.getPitch();
            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                    || !Float.isFinite(pitch)) return;

            float multiplier = Float.isFinite(config.volumeMultiplier)
                    ? Math.max(0.0f, config.volumeMultiplier) : 1.0f;
            float strength = Math.min(1.0f, volume * multiplier);
            float minRadius = Float.isFinite(config.minRadius) ? config.minRadius : 2.0f;
            float maxRadius = Float.isFinite(config.maxRadius) ? config.maxRadius : 24.0f;
            float radius = minRadius + (maxRadius - minRadius) * (float) Math.pow(strength, 0.72);
            float duration = Float.isFinite(config.waveDuration)
                    ? Math.max(0.2f, config.waveDuration * (0.35f + 0.65f * strength)) : 1.0f;

            synchronized (Q) {
                int maxWaves = Math.max(1, config.maxWaves);
                while (Q.size() >= maxWaves) Q.removeFirst();
                Q.addLast(new SoundWave(x, y, z, volume, pitch, soundId,
                        System.currentTimeMillis(), radius, duration));
            }
        } catch (RuntimeException ignored) {
            // Ignore sounds that are not ready/resolvable during resource reload.
        }
    }

    public static List<SoundWave> snapshot() {
        long now = System.currentTimeMillis();
        synchronized (Q) {
            Q.removeIf(wave -> wave.expired(now));
            return new ArrayList<>(Q);
        }
    }
}
