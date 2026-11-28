package dev.echoblind.sound;
import net.minecraft.util.Identifier;
public record SoundWave(double x,double y,double z,float volume,float pitch,Identifier soundId,long createdAt,float radius,float duration){
 public float age(long now){return(now-createdAt)/1000f;}
 public boolean expired(long now){return age(now)>=duration;}
}