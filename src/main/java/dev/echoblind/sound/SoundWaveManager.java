package dev.echoblind.sound;

import dev.echoblind.config.EchoConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import java.util.*;

public final class SoundWaveManager {
    private static final ArrayDeque<SoundWave> Q = new ArrayDeque<>();
    private static final Map<String, Long> LAST_SOURCE_SOUND = new HashMap<>();
    private SoundWaveManager() {}

    public static void onSound(SoundInstance sound) {
        if (sound == null) return;
        try {
            EchoConfig c = EchoConfig.get();
            if (c == null || !c.enabled) return;
            float volume = sound.getVolume();
            if (!Float.isFinite(volume) || volume < c.minVolume || volume <= 0) return;
            Identifier id = sound.getId();
            SoundCategory category = sound.getCategory();
            if (id == null || category == null) return;
            String path = id.getPath().toLowerCase(Locale.ROOT);
            if ((path.contains("step") || path.contains("footstep")) && !c.footsteps) return;
            if (category == SoundCategory.HOSTILE && !c.hostileMobs) return;
            if (category == SoundCategory.BLOCKS && !c.blocks) return;
            if ((category == SoundCategory.WEATHER || category == SoundCategory.AMBIENT) && !c.environment) return;

            double x=sound.getX(), y=sound.getY(), z=sound.getZ();
            float pitch=sound.getPitch();
            if (!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z)||!Float.isFinite(pitch)) return;
            if (isExcluded(x,y,z,c)) return;

            long now=System.currentTimeMillis();
            String sourceKey=id+"@"+Math.floor(x/2.0)+","+Math.floor(y/2.0)+","+Math.floor(z/2.0);
            synchronized (Q) {
                long cooldown=Math.max(100,Math.min(3000,c.sourceCooldownMs));
                Long last=LAST_SOURCE_SOUND.get(sourceKey);
                if(last!=null&&now-last<cooldown)return;
                LAST_SOURCE_SOUND.put(sourceKey,now);
                LAST_SOURCE_SOUND.entrySet().removeIf(e->now-e.getValue()>10000);
                addWave(x,y,z,volume,pitch,id,now,c);
            }
        } catch (RuntimeException ignored) {}
    }

    private static boolean isExcluded(double x,double y,double z,EchoConfig c) {
        MinecraftClient mc=MinecraftClient.getInstance();
        if(mc.world==null)return false;
        BlockPos pos=BlockPos.ofFloored(x,y,z);
        if(containsId(c.excludedBlocks,Registries.BLOCK.getId(mc.world.getBlockState(pos).getBlock())))return true;
        if(containsId(c.excludedBlocks,Registries.BLOCK.getId(mc.world.getBlockState(pos.down()).getBlock())))return true;

        var box=new net.minecraft.util.math.Box(x-2.5,y-2.5,z-2.5,x+2.5,y+2.5,z+2.5);
        for(Entity entity:mc.world.getOtherEntities(null,box,Entity::isAlive)) {
            if(containsId(c.excludedEntities,Registries.ENTITY_TYPE.getId(entity.getType())))return true;
            if(entity instanceof ItemEntity item
                    &&containsId(c.excludedItems,Registries.ITEM.getId(item.getStack().getItem())))return true;
        }
        if(mc.player!=null&&mc.player.squaredDistanceTo(x,y,z)<=16) {
            if(stackExcluded(mc.player.getMainHandStack(),c)||stackExcluded(mc.player.getOffHandStack(),c))return true;
        }
        return false;
    }

    private static boolean stackExcluded(ItemStack stack,EchoConfig c) {
        return !stack.isEmpty()&&containsId(c.excludedItems,Registries.ITEM.getId(stack.getItem()));
    }

    private static boolean containsId(String list,Identifier id) {
        if(list==null||list.isBlank()||id==null)return false;
        for(String entry:list.split("[,;\\s]+"))if(entry.trim().equalsIgnoreCase(id.toString()))return true;
        return false;
    }

    private static void addWave(double x,double y,double z,float volume,float pitch,Identifier id,long now,EchoConfig c) {
        while(Q.size()>=Math.max(1,c.maxWaves))Q.removeFirst();
        float strength=Math.min(1.0f,volume*Math.max(0,c.volumeMultiplier));
        float radius=Math.max(2,Math.min(c.maxRadius,c.minRadius+(c.maxRadius-c.minRadius)*(float)Math.pow(strength,.72)));
        float duration=Math.max(.25f,c.waveDuration*(.35f+.65f*strength));
        Q.addLast(new SoundWave(x,y,z,volume,pitch,id,now,radius,duration));
    }

    public static List<SoundWave> snapshot() {
        long now=System.currentTimeMillis();
        synchronized(Q) {
            Q.removeIf(w->w.expired(now));
            return new ArrayList<>(Q);
        }
    }
}
