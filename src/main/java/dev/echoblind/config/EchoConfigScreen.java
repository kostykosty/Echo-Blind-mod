package dev.echoblind.config;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class EchoConfigScreen extends Screen {
    private final Screen parent;
    private final EchoConfig c;
    private int page = 0;

    public EchoConfigScreen(Screen parent) {
        super(Text.literal("Настройки Echo Blind"));
        this.parent = parent;
        this.c = EchoConfig.get();
    }

    @Override
    protected void init() {
        int x = width / 2 - 145;
        int y = Math.max(55, height / 6);

        if (page == 0) {
            toggle(x,y,"Эхолокация",()->c.enabled,v->c.enabled=v); y+=24;
            toggle(x,y,"Звуки шагов",()->c.footsteps,v->c.footsteps=v); y+=24;
            toggle(x,y,"Звуки враждебных мобов",()->c.hostileMobs,v->c.hostileMobs=v); y+=24;
            toggle(x,y,"Звуки блоков",()->c.blocks,v->c.blocks=v); y+=24;
            toggle(x,y,"Звуки окружения",()->c.environment,v->c.environment=v); y+=24;
            cycle(x,y,"Минимальная громкость",()->String.format("%.2f",c.minVolume),()->c.minVolume=step(c.minVolume,.01f,.25f,.01f)); y+=24;
            cycle(x,y,"Множитель громкости",()->String.format("%.1f",c.volumeMultiplier),()->c.volumeMultiplier=step(c.volumeMultiplier,.5f,3f,.25f));
        } else if (page == 1) {
            toggle(x,y,"Подсказки о препятствиях",()->c.obstacleHints,v->c.obstacleHints=v); y+=24;
            toggle(x,y,"Эффекты частиц",()->c.particles,v->c.particles=v); y+=24;
            toggle(x,y,"Показывать ID звуков",()->c.showSoundIds,v->c.showSoundIds=v); y+=24;
            toggle(x,y,"Режим производительности",()->c.performanceMode,v->c.performanceMode=v); y+=24;
            cycle(x,y,"Максимальный радиус",()->String.format("%.0f",c.maxRadius),()->c.maxRadius=step(c.maxRadius,8,128,4)); y+=24;
            cycle(x,y,"Минимальный радиус",()->String.format("%.0f",c.minRadius),()->c.minRadius=step(c.minRadius,1,32,1)); y+=24;
            cycle(x,y,"Длительность волны",()->String.format("%.1f с",c.waveDuration),()->c.waveDuration=step(c.waveDuration,.5f,10f,.5f)); y+=24;
            cycle(x,y,"Скорость волны",()->String.format("%.0f",c.waveSpeed),()->c.waveSpeed=step(c.waveSpeed,4,64,2)); y+=24;
            cycle(x,y,"Максимум активных волн",()->Integer.toString(c.maxWaves),()->c.maxWaves=c.maxWaves>=128?4:c.maxWaves+4);
        } else {
            toggle(x,y,"Тестовый режим",()->c.testMode,v->c.testMode=v); y+=24;
            if (c.testMode) {
                cycle(x,y,"Прозрачность чёрного экрана",()->String.format("%.0f%%",c.blindnessOpacity*100),
                        ()->c.blindnessOpacity=step(c.blindnessOpacity,0.0f,1.0f,.1f)); y+=24;
            }
            cycle(x,y,"Прозрачность волн",()->String.format("%.0f%%",c.opacity*100),()->c.opacity=step(c.opacity,.1f,1f,.05f)); y+=24;
            cycle(x,y,"Интенсивность свечения",()->String.format("%.1f",c.glow),()->c.glow=step(c.glow,.2f,3f,.2f)); y+=24;
            cycle(x,y,"Цвет волн",()->colorName(c.color),()->c.color=nextColor(c.color)); y+=24;
            cycle(x,y,"Интервал обновления",()->c.updateRate+" тик.",()->c.updateRate=c.updateRate>=10?1:c.updateRate+1); y+=24;
            cycle(x,y,"Разрешение сетки",()->c.gridResolution+" блок.",()->c.gridResolution=c.gridResolution>=8?1:c.gridResolution+1);
        }

        int by = height - 48;
        addDrawableChild(ButtonWidget.builder(Text.literal("‹ Назад"),b->{page=(page+2)%3;refresh();}).dimensions(x,by,90,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Страница "+(page+1)+" / 3"),b->{}).dimensions(x+98,by,94,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Далее ›"),b->{page=(page+1)%3;refresh();}).dimensions(x+200,by,90,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Сохранить и выйти"),b->{EchoConfig.save();close();}).dimensions(width/2-75,by+24,150,20).build());
    }

    private void toggle(int x,int y,String name,BooleanSupplier get,Consumer<Boolean> set) {
        addDrawableChild(ButtonWidget.builder(label(name,get.getAsBoolean()),b->{set.accept(!get.getAsBoolean());refresh();}).dimensions(x,y,290,20).build());
    }
    private void cycle(int x,int y,String name,Supplier<String> value,Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(name+": "+value.get()+"  ›"),b->{action.run();refresh();}).dimensions(x,y,290,20).build());
    }
    private Text label(String n,boolean v) { return Text.literal(n+": "+(v?"ВКЛ":"ВЫКЛ")); }
    private float step(float v,float min,float max,float delta) { return v+delta>max+.0001f?min:v+delta; }
    private String colorName(int col) {
        return switch(col) { case 0xFFFFFFFF->"Белый"; case 0xFFFF5555->"Красный"; case 0xFF55FF55->"Зелёный"; case 0xFF45E8FF->"Бирюзовый"; default->"Особый"; };
    }
    private int nextColor(int col) {
        return switch(col) { case 0xFF45E8FF->0xFFFFFFFF; case 0xFFFFFFFF->0xFFFF5555; case 0xFFFF5555->0xFF55FF55; default->0xFF45E8FF; };
    }
    private void refresh() { EchoConfig.save(); clearAndInit(); }

    @Override
    public void render(DrawContext g,int mx,int my,float delta) {
        g.fill(0,0,width,height,0xF0101018);
        super.render(g,mx,my,delta);
        g.drawCenteredTextWithShadow(textRenderer,title,width/2,Math.max(12,height/10),0xFFFFFF);
        String section = new String[]{"Общие","Звуки","Визуальные эффекты"}[page];
        g.drawCenteredTextWithShadow(textRenderer,Text.literal(section),width/2,Math.max(28,height/10+14),0xAAAAAA);
    }

    @Override
    public void close() {
        EchoConfig.save();
        if (client != null) client.setScreen(parent);
    }
}
