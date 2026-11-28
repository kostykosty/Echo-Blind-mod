package dev.echoblind.client;

import dev.echoblind.EchoBlind;
import dev.echoblind.config.EchoConfig;
import dev.echoblind.item.ModItems;
import dev.echoblind.sound.SoundWave;
import dev.echoblind.sound.SoundWaveManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.List;

public final class EchoBlindClient implements ClientModInitializer {
    private static final int RADAR_BASE = 0xB0101820;

    @Override
    public void onInitializeClient() {
        EchoConfig.load();
        HudElementRegistry.addFirst(Identifier.of(EchoBlind.MOD_ID, "blindfold"), (g, tickCounter) -> {
            if (!blindfolded()) return;
            EchoConfig c = EchoConfig.get();
            float opacity = c.testMode ? MathHelper.clamp(c.blindnessOpacity, 0.0f, 1.0f) : 1.0f;
            int alpha = Math.round(opacity * 255.0f);
            g.fill(0, 0, g.getScaledWindowWidth(), g.getScaledWindowHeight(), (alpha << 24));
        });
        HudElementRegistry.addLast(Identifier.of(EchoBlind.MOD_ID, "echoes"), (g, tickCounter) -> {
            if (blindfolded()) render(g);
        });
    }

    public static boolean blindfolded() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player != null && mc.player.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItems.BLINDFOLD);
    }

    private static void render(DrawContext g) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        EchoConfig c = EchoConfig.get();
        if (c == null || !c.enabled) return;

        int width = g.getScaledWindowWidth();
        int height = g.getScaledWindowHeight();
        int cx = width / 2;
        int cy = height / 2;
        float range = Math.max(8.0f, c.maxRadius);
        float scale = Math.min(3.0f, Math.min(width, height) * 0.40f / range);
        int radarRadius = Math.round(range * scale);
        long now = System.currentTimeMillis();

        // Radar frame: player is the centre; every marker uses real world coordinates.
        g.fill(cx - radarRadius - 3, cy - radarRadius - 3,
                cx + radarRadius + 4, cy + radarRadius + 4, RADAR_BASE);
        drawCircle(g, cx, cy, radarRadius, 0x7045E8FF, 96);
        drawCircle(g, cx, cy, radarRadius / 2, 0x5045E8FF, 64);
        g.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0xFFFFFFFF);

        if (c.obstacleHints) scanObstacles(g, mc, cx, cy, range, scale);
        scanEntities(g, mc, cx, cy, range, scale);

        for (SoundWave wave : SoundWaveManager.snapshot()) {
            double dx = wave.x() - mc.player.getX();
            double dz = wave.z() - mc.player.getZ();
            double distance = Math.sqrt(dx * dx + dz * dz);
            if (distance > range + wave.radius()) continue;

            // Sound origin is plotted at its actual world position relative to the player.
            float angle = (float)Math.atan2(dz, dx) - (float)Math.toRadians(mc.player.getYaw()) + (float)Math.PI / 2.0f;
            int sourceX = cx + (int)(Math.sin(angle) * distance * scale);
            int sourceY = cy - (int)(Math.cos(angle) * distance * scale);

            float age = wave.age(now);
            float worldWaveRadius = Math.max(0.0f, age * Math.max(1.0f, c.waveSpeed));
            int ringRadius = Math.round(worldWaveRadius * scale);
            float fade = Math.max(0.0f, 1.0f - age / Math.max(0.1f, wave.duration()));
            int alpha = MathHelper.clamp((int)(255.0f * fade * c.opacity), 0, 255);
            int color = (alpha << 24) | (c.color & 0x00FFFFFF);

            if (ringRadius > 0) drawCircle(g, sourceX, sourceY, ringRadius, color, c.performanceMode ? 40 : 72);
            int marker = (Math.max(190, alpha) << 24) | 0x00FFFFFF;
            g.fill(sourceX - 3, sourceY - 3, sourceX + 4, sourceY + 4, marker);
            if (c.showSoundIds) {
                g.drawText(mc.textRenderer, wave.soundId().toString(), sourceX + 6, sourceY - 5, color, false);
            }
        }
    }

    private static void scanObstacles(DrawContext g, MinecraftClient mc, int cx, int cy, float range, float scale) {
        World world = mc.world;
        double px = mc.player.getX();
        double pz = mc.player.getZ();
        int baseY = mc.player.getBlockY();
        int step = Math.max(1, mc.options.getViewDistance().getValue() > 8 ? 2 : 1);
        // Sample radial rays and mark the first solid block in each direction.
        int rays = 72;
        for (int i = 0; i < rays; i++) {
            double a = Math.PI * 2.0 * i / rays;
            boolean found = false;
            for (float r = 1.0f; r <= range && !found; r += step) {
                int bx = MathHelper.floor(px + Math.sin(a) * r);
                int bz = MathHelper.floor(pz - Math.cos(a) * r);
                for (int by = baseY - 1; by <= baseY + 2; by++) {
                    BlockPos pos = new BlockPos(bx, by, bz);
                    if (!world.getBlockState(pos).isAir() && world.getBlockState(pos).isOpaque()) {
                        int sx = cx + (int)(Math.sin(a) * r * scale);
                        int sy = cy - (int)(Math.cos(a) * r * scale);
                        g.fill(sx - 2, sy - 2, sx + 3, sy + 3, 0xD0F0C36A);
                        found = true;
                        break;
                    }
                }
            }
        }
    }

    private static void scanEntities(DrawContext g, MinecraftClient mc, int cx, int cy, float range, float scale) {
        double px = mc.player.getX();
        double pz = mc.player.getZ();
        Box area = mc.player.getBoundingBox().expand(range, 8.0, range);
        List<Entity> entities = mc.world.getOtherEntities(mc.player, area, Entity::isAlive);
        for (Entity entity : entities) {
            double dx = entity.getX() - px;
            double dz = entity.getZ() - pz;
            double distance = Math.sqrt(dx * dx + dz * dz);
            if (distance > range) continue;
            float angle = (float)Math.atan2(dz, dx) - (float)Math.toRadians(mc.player.getYaw()) + (float)Math.PI / 2.0f;
            int sx = cx + (int)(Math.sin(angle) * distance * scale);
            int sy = cy - (int)(Math.cos(angle) * distance * scale);
            int color = entity instanceof net.minecraft.entity.mob.HostileEntity ? 0xFFFF5555 : 0xFF55FF55;
            g.fill(sx - 2, sy - 2, sx + 3, sy + 3, color);
        }
    }

    private static void drawCircle(DrawContext g, int cx, int cy, int radius, int color, int segments) {
        if (radius <= 0) return;
        for (int i = 0; i < segments; i++) {
            double a = Math.PI * 2.0 * i / segments;
            int x = cx + (int)(Math.cos(a) * radius);
            int y = cy + (int)(Math.sin(a) * radius);
            g.fill(x - 1, y - 1, x + 2, y + 2, color);
        }
    }
}
