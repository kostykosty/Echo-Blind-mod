package dev.echoblind.client;

import dev.echoblind.EchoBlind;
import dev.echoblind.config.EchoConfig;
import dev.echoblind.config.EchoConfigScreen;
import dev.echoblind.item.ModItems;
import dev.echoblind.sound.SoundWave;
import dev.echoblind.sound.SoundWaveManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.Entity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

public final class EchoBlindClient implements ClientModInitializer {
    private static KeyBinding openConfigKey;
    private static KeyBinding emitSoundKey;

    @Override
    public void onInitializeClient() {
        EchoConfig.load();
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(EchoBlind.MOD_ID, "controls"));
        openConfigKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.echo_blind.open_config", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O, category));
        emitSoundKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.echo_blind.emit_sound", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, category));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openConfigKey.wasPressed()) mc.setScreen(new EchoConfigScreen(mc.currentScreen));
            while (emitSoundKey.wasPressed()) {
                if (mc.player != null && mc.world != null) {
                    mc.world.playSound(mc.player, mc.player.getBlockPos(),
                            SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.PLAYERS, 1.0f, 1.0f);
                }
            }
        });

        EchoWorldRenderer.register();
        HudElementRegistry.addFirst(Identifier.of(EchoBlind.MOD_ID, "blindfold"), (g, tick) -> {
            if (!blindfolded()) return;
            EchoConfig c = EchoConfig.get();
            float opacity = c.testMode ? MathHelper.clamp(c.blindnessOpacity, 0, 1)
                    : (SoundWaveManager.snapshot().isEmpty() ? 1.0f : 1.0f);
            g.fill(0, 0, g.getScaledWindowWidth(), g.getScaledWindowHeight(),
                    (Math.round(opacity * 255) << 24));
        });
        // Draw projected world-space wavefront points after the black blindfold overlay.
        HudElementRegistry.addLast(Identifier.of(EchoBlind.MOD_ID, "sonar_overlay"), (g, tick) -> {
            if (blindfolded() && EchoConfig.get().enabled) EchoWorldRenderer.renderOverlay(g);
        });
        HudElementRegistry.addLast(Identifier.of(EchoBlind.MOD_ID, "map"), (g, tick) -> {
            if (blindfolded() && EchoConfig.get().mapEnabled) renderMap(g);
        });
    }

    public static boolean blindfolded() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player != null && mc.player.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItems.BLINDFOLD);
    }

    private static void renderMap(DrawContext g) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        EchoConfig c = EchoConfig.get();
        int size = MathHelper.clamp(c.mapSize, 64, 256);
        int x = MathHelper.clamp(c.mapX, 0, Math.max(0, g.getScaledWindowWidth() - size));
        int y = MathHelper.clamp(c.mapY, 0, Math.max(0, g.getScaledWindowHeight() - size));
        int cx = x + size / 2, cy = y + size / 2;
        float range = Math.max(8, c.maxRadius), scale = (size * .44f) / range;
        g.fill(x, y, x + size, y + size, 0xB0101820);
        circle(g, cx, cy, (int)(range * scale), 0x7045E8FF, 80);
        circle(g, cx, cy, (int)(range * scale / 2), 0x5045E8FF, 48);
        g.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0xFFFFFFFF);

        if (c.obstacleHints) {
            double px = mc.player.getX(), pz = mc.player.getZ();
            int py = mc.player.getBlockY();
            for (int i = 0; i < 48; i++) {
                double a = Math.PI * 2 * i / 48;
                for (float r = 1; r <= range; r += 2) {
                    BlockPos p = BlockPos.ofFloored(px + Math.sin(a) * r, py, pz - Math.cos(a) * r);
                    if (!mc.world.getBlockState(p).getCollisionShape(mc.world, p).isEmpty()) {
                        int sx = cx + (int)(Math.sin(a) * r * scale);
                        int sy = cy - (int)(Math.cos(a) * r * scale);
                        g.fill(sx - 1, sy - 1, sx + 2, sy + 2, 0xD0F0C36A);
                        break;
                    }
                }
            }
        }
        for (Entity e : mc.world.getOtherEntities(mc.player,
                mc.player.getBoundingBox().expand(range, 8, range), Entity::isAlive)) {
            double dx = e.getX() - mc.player.getX(), dz = e.getZ() - mc.player.getZ();
            double dist = Math.hypot(dx, dz);
            if (dist > range) continue;
            float a = (float)Math.atan2(dz, dx) - (float)Math.toRadians(mc.player.getYaw()) + (float)Math.PI / 2;
            int sx = cx + (int)(Math.sin(a) * dist * scale), sy = cy - (int)(Math.cos(a) * dist * scale);
            g.fill(sx - 2, sy - 2, sx + 3, sy + 3,
                    e instanceof net.minecraft.entity.mob.HostileEntity ? 0xFFFF5555 : 0xFF55FF55);
        }
        long now = System.currentTimeMillis();
        for (SoundWave w : SoundWaveManager.snapshot()) {
            double dx = w.x() - mc.player.getX(), dz = w.z() - mc.player.getZ();
            double dist = Math.hypot(dx, dz);
            if (dist > range) continue;
            float a = (float)Math.atan2(dz, dx) - (float)Math.toRadians(mc.player.getYaw()) + (float)Math.PI / 2;
            int sx = cx + (int)(Math.sin(a) * dist * scale), sy = cy - (int)(Math.cos(a) * dist * scale);
            int radius = (int)(w.age(now) * c.waveSpeed * scale);
            int color = (MathHelper.clamp((int)(255 * (1 - w.age(now) / w.duration()) * c.opacity), 0, 255) << 24)
                    | (c.color & 0xFFFFFF);
            if (radius > 0) circle(g, sx, sy, radius, color, 48);
        }
    }

    private static void circle(DrawContext g, int cx, int cy, int r, int color, int segments) {
        if (r <= 0) return;
        for (int i = 0; i < segments; i++) {
            double a = Math.PI * 2 * i / segments;
            int x = cx + (int)(Math.cos(a) * r), y = cy + (int)(Math.sin(a) * r);
            g.fill(x - 1, y - 1, x + 2, y + 2, color);
        }
    }
}

