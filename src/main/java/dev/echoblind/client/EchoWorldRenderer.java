package dev.echoblind.client;

import dev.echoblind.config.EchoConfig;
import dev.echoblind.item.ModItems;
import dev.echoblind.sound.SoundWave;
import dev.echoblind.sound.SoundWaveManager;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.World;
import java.util.*;

public final class EchoWorldRenderer {
    private record Node(int x, int y, int z, double distance) {}
    private static final int MAX_VISITED = 30000;
    private static final Map<Long, List<Node>> FIELD_CACHE = new HashMap<>();
    private EchoWorldRenderer() {}

    public static void register() {
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(EchoWorldRenderer::renderWorld);
    }

    private static boolean active(MinecraftClient mc) {
        return mc.player != null && mc.world != null
                && mc.player.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItems.BLINDFOLD)
                && EchoConfig.get().enabled;
    }

    private static void renderWorld(WorldRenderContext context) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!active(mc) || mc.gameRenderer == null) return;
        var matrices = context.matrices();
        var consumers = context.consumers();
        var camera = mc.gameRenderer.getCamera();
        if (matrices == null || consumers == null || camera == null) return;

        List<SoundWave> waves = SoundWaveManager.snapshot();
        Set<Long> activeIds = new HashSet<>();
        for (SoundWave wave : waves) activeIds.add(wave.createdAt());
        FIELD_CACHE.keySet().removeIf(id -> !activeIds.contains(id));

        var cameraPos = camera.getCameraPos();
        var consumer = consumers.getBuffer(RenderLayers.lines());
        matrices.push();
        matrices.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        long now = System.currentTimeMillis();
        for (SoundWave wave : waves) {
            double front = Math.min(wave.radius(), wave.age(now) * Math.max(1, EchoConfig.get().waveSpeed));
            if (front <= 0) continue;
            List<Node> field = field(mc.world, wave);
            int alpha = MathHelper.clamp((int)(255 * (1 - wave.age(now) / wave.duration())
                    * EchoConfig.get().opacity), 35, 255);
            drawFront(field, front, matrices, consumer,
                    (alpha << 24) | (EchoConfig.get().color & 0xFFFFFF), EchoConfig.get().performanceMode);
        }
        matrices.pop();
    }

    // Render projected 3D wavefront points after the blindfold overlay, so sonar is visible
    // even when the black screen opacity is 100%.
    public static void renderOverlay(DrawContext g) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!active(mc) || mc.gameRenderer == null) return;
        var camera = mc.gameRenderer.getCamera();
        if (camera == null) return;
        EchoConfig c = EchoConfig.get();
        double yaw = Math.toRadians(camera.getYaw()), pitch = Math.toRadians(camera.getPitch());
        double cy = Math.cos(yaw), sy = Math.sin(yaw), cp = Math.cos(pitch), sp = Math.sin(pitch);
        double camX = camera.getCameraPos().x, camY = camera.getCameraPos().y, camZ = camera.getCameraPos().z;
        int width = g.getScaledWindowWidth(), height = g.getScaledWindowHeight();
        double focal = height / (2.0 * Math.tan(Math.toRadians(70) / 2.0));
        long now = System.currentTimeMillis();
        for (SoundWave wave : SoundWaveManager.snapshot()) {
            double front = Math.min(wave.radius(), wave.age(now) * Math.max(1, c.waveSpeed));
            if (front <= 0) continue;
            List<Node> nodes = field(mc.world, wave);
            int alpha = MathHelper.clamp((int)(255 * (1 - wave.age(now) / wave.duration()) * c.opacity), 45, 255);
            int color = (alpha << 24) | (c.color & 0xFFFFFF);
            int drawn = 0, limit = c.performanceMode ? 420 : 850;
            for (Node node : nodes) {
                if (node.distance < front - .9 || node.distance > front + .15) continue;
                double dx = node.x + .5 - camX, dy = node.y + .5 - camY, dz = node.z + .5 - camZ;
                double right = dx * cy - dz * sy;
                double forward = dx * (-sy * cp) + dy * (-sp) + dz * (cy * cp);
                double up = dx * (sy * sp) + dy * cp - dz * (cy * sp);
                if (forward <= .15) continue;
                int sx = (int)(width / 2.0 + right * focal / forward);
                int screenY = (int)(height / 2.0 - up * focal / forward);
                if (sx < -4 || sx > width + 4 || screenY < -4 || screenY > height + 4) continue;
                int point = Math.max(2, Math.min(5, (int)(focal / forward * .055)));
                g.fill(sx-point, screenY-point, sx+point+1, screenY+point+1, color);
                drawn++;
                if (drawn >= limit) break;
            }
        }
    }

    private static List<Node> field(World world, SoundWave wave) {
        return FIELD_CACHE.computeIfAbsent(wave.createdAt(),
                id -> buildField(world, wave, Math.max(8, wave.radius())));
    }

    private static List<Node> buildField(World world, SoundWave wave, double radius) {
        BlockPos origin = BlockPos.ofFloored(wave.x(), wave.y(), wave.z());
        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(Node::distance));
        HashMap<Long, Double> best = new HashMap<>();
        ArrayList<Node> result = new ArrayList<>();
        open.add(new Node(origin.getX(), origin.getY(), origin.getZ(), 0));
        best.put(origin.asLong(), 0.0);
        // Six-axis flood fill prevents diagonal corner cutting through solid blocks.
        final int[][] dirs = {{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
        while (!open.isEmpty() && best.size() < MAX_VISITED) {
            Node n = open.poll();
            long key = BlockPos.asLong(n.x, n.y, n.z);
            if (n.distance > best.getOrDefault(key, Double.POSITIVE_INFINITY) + 1e-5) continue;
            result.add(n);
            for (int[] dir : dirs) {
                int x=n.x+dir[0], y=n.y+dir[1], z=n.z+dir[2];
                BlockPos pos = new BlockPos(x,y,z);
                if (!world.isChunkLoaded(pos)) continue;
                if (!world.getBlockState(pos).getCollisionShape(world,pos).isEmpty()) continue;
                double next=n.distance+1.0;
                if (next>radius+1) continue;
                long nextKey=pos.asLong();
                if (next>=best.getOrDefault(nextKey,Double.POSITIVE_INFINITY)) continue;
                best.put(nextKey,next);
                open.add(new Node(x,y,z,next));
            }
        }
        return result;
    }

    private static void drawFront(List<Node> field, double front,
            net.minecraft.client.util.math.MatrixStack matrices,
            net.minecraft.client.render.VertexConsumer consumer, int color, boolean fast) {
        int rendered=0, limit=fast?350:700;
        for (Node n:field) {
            if (n.distance<front-.9 || n.distance>front+.15) continue;
            VertexRendering.drawOutline(matrices,consumer,VoxelShapes.fullCube(),n.x,n.y,n.z,color,1.35f);
            if (++rendered>=limit) break;
        }
    }
}
