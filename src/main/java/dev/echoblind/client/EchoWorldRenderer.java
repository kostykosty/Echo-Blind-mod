package dev.echoblind.client;

import dev.echoblind.config.EchoConfig;
import dev.echoblind.item.ModItems;
import dev.echoblind.sound.SoundWave;
import dev.echoblind.sound.SoundWaveManager;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.World;
import java.util.*;

public final class EchoWorldRenderer {
    private record Node(int x,int y,int z,double distance) {}
    private static final int MAX_VISITED=30000;
    private static final Map<Long,List<Node>> FIELD_CACHE=new HashMap<>();
    private EchoWorldRenderer() {}
    public static void register(){WorldRenderEvents.BEFORE_DEBUG_RENDER.register(EchoWorldRenderer::render);}

    private static void render(WorldRenderContext context){
        MinecraftClient mc=MinecraftClient.getInstance();
        if(mc.player==null||mc.world==null||!mc.player.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItems.BLINDFOLD))return;
        EchoConfig c=EchoConfig.get(); if(!c.enabled)return;
        List<SoundWave> waves=SoundWaveManager.snapshot();
        Set<Long> active=new HashSet<>();
        for(SoundWave w:waves)active.add(w.createdAt());
        FIELD_CACHE.keySet().removeIf(id->!active.contains(id));

        var cameraPos=context.gameRenderer().getCamera().getCameraPos();
        var matrices=context.matrices(); var consumer=context.consumers().getBuffer(RenderLayers.lines());
        matrices.push(); matrices.translate(-cameraPos.x,-cameraPos.y,-cameraPos.z);
        long now=System.currentTimeMillis();
        for(SoundWave wave:waves){
            double front=Math.min(Math.max(0,c.maxRadius),wave.age(now)*Math.max(1,c.waveSpeed));
            if(front<=0)continue;
            List<Node> field=FIELD_CACHE.computeIfAbsent(wave.createdAt(),id->buildField(mc.world,wave,Math.max(8,c.maxRadius)));
            float fade=Math.max(0,1-wave.age(now)/Math.max(.1f,wave.duration()));
            int alpha=MathHelper.clamp((int)(255*fade*c.opacity),35,255);
            drawFront(field,front,matrices,consumer,(alpha<<24)|(c.color&0xFFFFFF),c.performanceMode);
        }
        matrices.pop();
    }

    private static List<Node> buildField(World world,SoundWave wave,double radius){
        BlockPos origin=BlockPos.ofFloored(wave.x(),wave.y(),wave.z());
        PriorityQueue<Node> open=new PriorityQueue<>(Comparator.comparingDouble(Node::distance));
        HashMap<Long,Double> best=new HashMap<>();
        ArrayList<Node> result=new ArrayList<>();
        open.add(new Node(origin.getX(),origin.getY(),origin.getZ(),0));best.put(origin.asLong(),0.0);
        while(!open.isEmpty()&&best.size()<MAX_VISITED){
            Node n=open.poll();long key=BlockPos.asLong(n.x,n.y,n.z);
            if(n.distance>best.getOrDefault(key,Double.POSITIVE_INFINITY)+1e-5)continue;
            result.add(n);
            for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)for(int dz=-1;dz<=1;dz++){
                if(dx==0&&dy==0&&dz==0)continue;
                int x=n.x+dx,y=n.y+dy,z=n.z+dz;BlockPos p=new BlockPos(x,y,z);
                if(!world.isChunkLoaded(p)||!world.getBlockState(p).getCollisionShape(world,p).isEmpty())continue;
                double next=n.distance+Math.sqrt(dx*dx+dy*dy+dz*dz);
                if(next>radius+1)continue;
                long nextKey=p.asLong();
                if(next>=best.getOrDefault(nextKey,Double.POSITIVE_INFINITY))continue;
                best.put(nextKey,next);open.add(new Node(x,y,z,next));
            }
        }
        return result;
    }

    private static void drawFront(List<Node> field,double front,net.minecraft.client.util.math.MatrixStack matrices,
            net.minecraft.client.render.VertexConsumer consumer,int color,boolean fast){
        int rendered=0,limit=fast?350:700;
        for(Node n:field){
            if(n.distance<front-.85||n.distance>front+.25)continue;
            VertexRendering.drawOutline(matrices,consumer,VoxelShapes.fullCube(),n.x,n.y,n.z,color,1.35f);
            if(++rendered>=limit)break;
        }
    }
}
