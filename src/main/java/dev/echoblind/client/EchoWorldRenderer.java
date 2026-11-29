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
    private record ScreenPoint(int x, int y, double depth) {}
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

    // Normal world pass remains useful when the blindfold overlay is disabled.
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

    // HUD pass: draw connected projected contour edges AFTER the opaque blindfold layer.
    // These are continuous wavefront contours, not isolated screen-space dots.
    public static void renderOverlay(DrawContext g) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!active(mc) || mc.gameRenderer == null) return;
        var camera = mc.gameRenderer.getCamera();
        if (camera == null) return;
        EchoConfig c = EchoConfig.get();
        double yaw = Math.toRadians(camera.getYaw()), pitch = Math.toRadians(camera.getPitch());
        double cy=Math.cos(yaw), sy=Math.sin(yaw), cp=Math.cos(pitch), sp=Math.sin(pitch);
        double camX=camera.getCameraPos().x, camY=camera.getCameraPos().y, camZ=camera.getCameraPos().z;
        int width=g.getScaledWindowWidth(), height=g.getScaledWindowHeight();
        double focal=height/(2.0*Math.tan(Math.toRadians(70)/2.0));
        long now=System.currentTimeMillis();
        int maxEdges=c.performanceMode?1800:3600;
        int rendered=0;
        for(SoundWave wave:SoundWaveManager.snapshot()) {
            double front=Math.min(wave.radius(),wave.age(now)*Math.max(1,c.waveSpeed));
            if(front<=0)continue;
            List<Node> nodes=field(mc.world,wave);
            HashMap<Long,ScreenPoint> projected=new HashMap<>();
            HashMap<Long,Node> visible=new HashMap<>();
            for(Node n:nodes) {
                if(n.distance<front-1.05||n.distance>front+.15)continue;
                double dx=n.x+.5-camX,dy=n.y+.5-camY,dz=n.z+.5-camZ;
                double right=dx*cy-dz*sy;
                double forward=dx*(-sy*cp)+dy*(-sp)+dz*(cy*cp);
                double up=dx*(sy*sp)+dy*cp-dz*(cy*sp);
                if(forward<=.15)continue;
                int sx=(int)(width/2.0+right*focal/forward);
                int screenY=(int)(height/2.0-up*focal/forward);
                if(sx < -40||sx>width+40||screenY < -40||screenY>height+40)continue;
                long key=BlockPos.asLong(n.x,n.y,n.z);
                projected.put(key,new ScreenPoint(sx,screenY,forward));
                visible.put(key,n);
            }
            int alpha=MathHelper.clamp((int)(255*(1-wave.age(now)/wave.duration())*c.opacity),35,255);
            int color=(alpha<<24)|(c.color&0xFFFFFF);
            int[][] dirs={{1,0,0},{0,1,0},{0,0,1}};
            for(Node n:visible.values()) {
                long key=BlockPos.asLong(n.x,n.y,n.z);
                ScreenPoint a=projected.get(key);
                for(int[] d:dirs) {
                    long nk=BlockPos.asLong(n.x+d[0],n.y+d[1],n.z+d[2]);
                    Node other=visible.get(nk);
                    ScreenPoint b=projected.get(nk);
                    if(other==null||b==null||Math.abs(other.distance-n.distance)>1.05)continue;
                    drawLine(g,a,b,color);
                    if(++rendered>=maxEdges)return;
                }
            }
        }
    }

    private static void drawLine(DrawContext g,ScreenPoint a,ScreenPoint b,int color) {
        int x0=a.x,y0=a.y,x1=b.x,y1=b.y;
        int dx=Math.abs(x1-x0),sx=x0<x1?1:-1;
        int dy=-Math.abs(y1-y0),sy=y0<y1?1:-1;
        int err=dx+dy;
        while(true) {
            int thickness=Math.max(1,Math.min(3,(int)(90.0/Math.max(1,Math.min(a.depth,b.depth)))));
            g.fill(x0-thickness/2,y0-thickness/2,x0+thickness/2+1,y0+thickness/2+1,color);
            if(x0==x1&&y0==y1)break;
            int e2=2*err;
            if(e2>=dy){err+=dy;x0+=sx;}
            if(e2<=dx){err+=dx;y0+=sy;}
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
