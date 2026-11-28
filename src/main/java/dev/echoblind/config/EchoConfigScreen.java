package dev.echoblind.config;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class EchoConfigScreen extends Screen {
 private final Screen parent; private final EchoConfig c; private int page=0;
 public EchoConfigScreen(Screen parent){super(Text.literal("\u041d\u0430\u0441\u0442\u0440\u043e\u0439\u043a\u0438 Echo Blind"));this.parent=parent;this.c=EchoConfig.get();}
 @Override protected void init(){
  int x=width/2-145,y=Math.max(48,height/7);
  if(page==0){
   toggle(x,y,"\u042d\u0445\u043e\u043b\u043e\u043a\u0430\u0446\u0438\u044f",()->c.enabled,v->c.enabled=v);y+=22;
   toggle(x,y,"\u0417\u0432\u0443\u043a\u0438 \u0448\u0430\u0433\u043e\u0432",()->c.footsteps,v->c.footsteps=v);y+=22;
   toggle(x,y,"\u0417\u0432\u0443\u043a\u0438 \u0432\u0440\u0430\u0436\u0434\u0435\u0431\u043d\u044b\u0445 \u043c\u043e\u0431\u043e\u0432",()->c.hostileMobs,v->c.hostileMobs=v);y+=22;
   toggle(x,y,"\u0417\u0432\u0443\u043a\u0438 \u0431\u043b\u043e\u043a\u043e\u0432",()->c.blocks,v->c.blocks=v);y+=22;
   toggle(x,y,"\u0417\u0432\u0443\u043a\u0438 \u043e\u043a\u0440\u0443\u0436\u0435\u043d\u0438\u044f",()->c.environment,v->c.environment=v);y+=22;
   cycle(x,y,"\u041c\u0438\u043d\u0438\u043c\u0430\u043b\u044c\u043d\u0430\u044f \u0433\u0440\u043e\u043c\u043a\u043e\u0441\u0442\u044c",()->String.format("%.2f",c.minVolume),()->c.minVolume=step(c.minVolume,.01f,.25f,.01f));y+=22;
   cycle(x,y,"\u0417\u0430\u0434\u0435\u0440\u0436\u043a\u0430 \u043e\u0434\u043d\u043e\u0433\u043e \u0438\u0441\u0442\u043e\u0447\u043d\u0438\u043a\u0430",()->c.sourceCooldownMs+" \u043c\u0441",()->c.sourceCooldownMs=c.sourceCooldownMs>=3000?100:c.sourceCooldownMs+100);
  }else if(page==1){
   toggle(x,y,"\u041f\u043e\u0434\u0441\u043a\u0430\u0437\u043a\u0438 \u043e \u043f\u0440\u0435\u043f\u044f\u0442\u0441\u0442\u0432\u0438\u044f\u0445",()->c.obstacleHints,v->c.obstacleHints=v);y+=22;
   toggle(x,y,"\u041f\u043e\u043a\u0430\u0437\u044b\u0432\u0430\u0442\u044c ID \u0437\u0432\u0443\u043a\u043e\u0432",()->c.showSoundIds,v->c.showSoundIds=v);y+=22;
   toggle(x,y,"\u0420\u0435\u0436\u0438\u043c \u043f\u0440\u043e\u0438\u0437\u0432\u043e\u0434\u0438\u0442\u0435\u043b\u044c\u043d\u043e\u0441\u0442\u0438",()->c.performanceMode,v->c.performanceMode=v);y+=22;
   cycle(x,y,"\u041c\u0430\u043a\u0441\u0438\u043c\u0430\u043b\u044c\u043d\u044b\u0439 \u0440\u0430\u0434\u0438\u0443\u0441",()->String.format("%.0f",c.maxRadius),()->c.maxRadius=step(c.maxRadius,8,64,4));y+=22;
   cycle(x,y,"\u0414\u043b\u0438\u0442\u0435\u043b\u044c\u043d\u043e\u0441\u0442\u044c \u0432\u043e\u043b\u043d\u044b",()->String.format("%.1f \u0441",c.waveDuration),()->c.waveDuration=step(c.waveDuration,.5f,10,.5f));y+=22;
   cycle(x,y,"\u0421\u043a\u043e\u0440\u043e\u0441\u0442\u044c \u0432\u043e\u043b\u043d\u044b",()->String.format("%.0f \u0431\u043b\u043e\u043a/\u0441",c.waveSpeed),()->c.waveSpeed=step(c.waveSpeed,4,48,2));y+=22;
   cycle(x,y,"\u041c\u0430\u043a\u0441\u0438\u043c\u0443\u043c \u0432\u043e\u043b\u043d",()->Integer.toString(c.maxWaves),()->c.maxWaves=c.maxWaves>=64?4:c.maxWaves+4);
  }else{
   toggle(x,y,"\u0412\u043a\u043b\u044e\u0447\u0438\u0442\u044c \u043a\u0430\u0440\u0442\u0443",()->c.mapEnabled,v->c.mapEnabled=v);y+=22;
   cycle(x,y,"\u0420\u0430\u0437\u043c\u0435\u0440 \u043a\u0430\u0440\u0442\u044b",()->c.mapSize+" px",()->c.mapSize=c.mapSize>=256?64:c.mapSize+16);y+=22;
   cycle(x,y,"\u041f\u043e\u043b\u043e\u0436\u0435\u043d\u0438\u0435 \u043a\u0430\u0440\u0442\u044b \u043f\u043e X",()->c.mapX+" px",()->c.mapX=c.mapX>=600?0:c.mapX+16);y+=22;
   cycle(x,y,"\u041f\u043e\u043b\u043e\u0436\u0435\u043d\u0438\u0435 \u043a\u0430\u0440\u0442\u044b \u043f\u043e Y",()->c.mapY+" px",()->c.mapY=c.mapY>=400?0:c.mapY+16);y+=22;
   toggle(x,y,"\u0422\u0435\u0441\u0442\u043e\u0432\u044b\u0439 \u0440\u0435\u0436\u0438\u043c",()->c.testMode,v->c.testMode=v);y+=22;
   if(c.testMode){cycle(x,y,"\u041f\u0440\u043e\u0437\u0440\u0430\u0447\u043d\u043e\u0441\u0442\u044c \u0447\u0451\u0440\u043d\u043e\u0433\u043e \u044d\u043a\u0440\u0430\u043d\u0430",()->String.format("%.0f%%",c.blindnessOpacity*100),()->c.blindnessOpacity=step(c.blindnessOpacity,0,1,.1f));y+=22;}
   cycle(x,y,"\u041f\u0440\u043e\u0437\u0440\u0430\u0447\u043d\u043e\u0441\u0442\u044c \u0432\u043e\u043b\u043d",()->String.format("%.0f%%",c.opacity*100),()->c.opacity=step(c.opacity,.1f,1,.05f));
  }
  int by=height-48;
  addDrawableChild(ButtonWidget.builder(Text.literal("\u2039 \u041d\u0430\u0437\u0430\u0434"),b->{page=(page+2)%3;refresh();}).dimensions(x,by,90,20).build());
  addDrawableChild(ButtonWidget.builder(Text.literal("\u0421\u0442\u0440\u0430\u043d\u0438\u0446\u0430 "+(page+1)+" / 3"),b->{}).dimensions(x+98,by,94,20).build());
  addDrawableChild(ButtonWidget.builder(Text.literal("\u0414\u0430\u043b\u0435\u0435 \u203a"),b->{page=(page+1)%3;refresh();}).dimensions(x+200,by,90,20).build());
  addDrawableChild(ButtonWidget.builder(Text.literal("\u0421\u043e\u0445\u0440\u0430\u043d\u0438\u0442\u044c \u0438 \u0432\u044b\u0439\u0442\u0438"),b->{EchoConfig.save();close();}).dimensions(width/2-75,by+24,150,20).build());
 }
 private void toggle(int x,int y,String n,BooleanSupplier get,Consumer<Boolean> set){addDrawableChild(ButtonWidget.builder(Text.literal(n+": "+(get.getAsBoolean()?"\u0412\u041a\u041b":"\u0412\u042b\u041a\u041b")),b->{set.accept(!get.getAsBoolean());refresh();}).dimensions(x,y,290,20).build());}
 private void cycle(int x,int y,String n,Supplier<String> val,Runnable action){addDrawableChild(ButtonWidget.builder(Text.literal(n+": "+val.get()+" \u203a"),b->{action.run();refresh();}).dimensions(x,y,290,20).build());}
 private float step(float v,float min,float max,float delta){return v+delta>max+.0001f?min:v+delta;}
 private void refresh(){EchoConfig.save();clearAndInit();}
 @Override public void render(DrawContext g,int mx,int my,float delta){g.fill(0,0,width,height,0xF0101018);super.render(g,mx,my,delta);g.drawCenteredTextWithShadow(textRenderer,title,width/2,Math.max(12,height/10),0xFFFFFF);g.drawCenteredTextWithShadow(textRenderer,Text.literal(new String[]{"\u0417\u0432\u0443\u043a\u0438","\u042d\u0445\u043e\u043b\u043e\u043a\u0430\u0446\u0438\u044f","\u0418\u043d\u0442\u0435\u0440\u0444\u0435\u0439\u0441 \u0438 \u0442\u0435\u0441\u0442\u0438\u0440\u043e\u0432\u0430\u043d\u0438\u0435"}[page]),width/2,Math.max(28,height/10+14),0xAAAAAA);}
 @Override public void close(){EchoConfig.save();if(client!=null)client.setScreen(parent);}
}
