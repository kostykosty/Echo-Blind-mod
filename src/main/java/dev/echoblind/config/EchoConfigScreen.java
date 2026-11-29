package dev.echoblind.config;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class EchoConfigScreen extends Screen {
    private final Screen parent;
    private final EchoConfig c;
    private int page = 0;
    private TextFieldWidget excludedBlocksField, excludedItemsField, excludedEntitiesField;

    public EchoConfigScreen(Screen parent) {
        super(Text.literal("Настройки Echo Blind"));
        this.parent = parent;
        this.c = EchoConfig.get();
    }

    @Override
    protected void init() {
        int x = width / 2 - 145, y = Math.max(48, height / 7);
        if (page == 0) {
            toggle(x,y,"Эхолокация",()->c.enabled,v->c.enabled=v); y+=22;
            toggle(x,y,"Звуки шагов",()->c.footsteps,v->c.footsteps=v); y+=22;
            toggle(x,y,"Звуки враждебных мобов",()->c.hostileMobs,v->c.hostileMobs=v); y+=22;
            toggle(x,y,"Звуки блоков",()->c.blocks,v->c.blocks=v); y+=22;
            toggle(x,y,"Звуки окружения",()->c.environment,v->c.environment=v); y+=22;
            cycle(x,y,"Минимальная громкость",()->String.format("%.2f",c.minVolume),
                    ()->c.minVolume=step(c.minVolume,.01f,.25f,.01f)); y+=22;
            cycle(x,y,"Задержка одного источника",()->c.sourceCooldownMs+" мс",
                    ()->c.sourceCooldownMs=c.sourceCooldownMs>=3000?100:c.sourceCooldownMs+100);
        } else if (page == 1) {
            toggle(x,y,"Подсказки о препятствиях",()->c.obstacleHints,v->c.obstacleHints=v); y+=22;
            toggle(x,y,"Показывать ID звуков",()->c.showSoundIds,v->c.showSoundIds=v); y+=22;
            toggle(x,y,"Режим производительности",()->c.performanceMode,v->c.performanceMode=v); y+=22;
            cycle(x,y,"Максимальный радиус",()->String.format("%.0f",c.maxRadius),
                    ()->c.maxRadius=step(c.maxRadius,8,64,4)); y+=22;
            cycle(x,y,"Длительность волны",()->String.format("%.1f с",c.waveDuration),
                    ()->c.waveDuration=step(c.waveDuration,.5f,10,.5f)); y+=22;
            cycle(x,y,"Скорость волны",()->String.format("%.0f блок/с",c.waveSpeed),
                    ()->c.waveSpeed=step(c.waveSpeed,4,48,2)); y+=22;
            cycle(x,y,"Максимум волн",()->Integer.toString(c.maxWaves),
                    ()->c.maxWaves=c.maxWaves>=64?4:c.maxWaves+4);
        } else if (page == 2) {
            toggle(x,y,"Включить карту",()->c.mapEnabled,v->c.mapEnabled=v); y+=22;
            cycle(x,y,"Размер карты",()->c.mapSize+" px",()->c.mapSize=c.mapSize>=256?64:c.mapSize+16); y+=22;
            cycle(x,y,"Положение карты по X",()->c.mapX+" px",()->c.mapX=c.mapX>=600?0:c.mapX+16); y+=22;
            cycle(x,y,"Положение карты по Y",()->c.mapY+" px",()->c.mapY=c.mapY>=400?0:c.mapY+16); y+=22;
            toggle(x,y,"Тестовый режим",()->c.testMode,v->c.testMode=v); y+=22;
            if(c.testMode) {
                cycle(x,y,"Прозрачность чёрного экрана",()->String.format("%.0f%%",c.blindnessOpacity*100),
                        ()->c.blindnessOpacity=step(c.blindnessOpacity,0,1,.1f)); y+=22;
            }
            cycle(x,y,"Прозрачность волн",()->String.format("%.0f%%",c.opacity*100),
                    ()->c.opacity=step(c.opacity,.1f,1,.05f));
        } else {
            addDrawableChild(new net.minecraft.client.gui.widget.TextWidget(x,y,290,18,
                    Text.literal("Блоки — ID через запятую"),textRenderer)); y+=20;
            excludedBlocksField = field(x,y,c.excludedBlocks,"minecraft:redstone_wire"); y+=29;
            addDrawableChild(new net.minecraft.client.gui.widget.TextWidget(x,y,290,18,
                    Text.literal("Предметы — ID через запятую"),textRenderer)); y+=20;
            excludedItemsField = field(x,y,c.excludedItems,"minecraft:redstone"); y+=29;
            addDrawableChild(new net.minecraft.client.gui.widget.TextWidget(x,y,290,18,
                    Text.literal("Существа — ID типа через запятую"),textRenderer)); y+=20;
            excludedEntitiesField = field(x,y,c.excludedEntities,"minecraft:bat");
            addDrawableChild(new net.minecraft.client.gui.widget.TextWidget(x,y+24,290,18,
                    Text.literal("Пример: minecraft:redstone_wire, minecraft:repeater"),textRenderer));
        }

        int by = height - 48;
        addDrawableChild(ButtonWidget.builder(Text.literal("‹ Назад"), b -> {
            saveExclusions(); page=(page+3)%4; refresh();
        }).dimensions(x,by,90,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Страница "+(page+1)+" / 4"), b -> {})
                .dimensions(x+98,by,94,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Далее ›"), b -> {
            saveExclusions(); page=(page+1)%4; refresh();
        }).dimensions(x+200,by,90,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Сохранить и выйти"), b -> {
            saveExclusions(); EchoConfig.save(); close();
        }).dimensions(width/2-75,by+24,150,20).build());
    }

    private TextFieldWidget field(int x,int y,String value,String hint) {
        TextFieldWidget f = new TextFieldWidget(textRenderer,x,y,290,20,Text.literal(hint));
        f.setMaxLength(2048); f.setText(value == null ? "" : value); addDrawableChild(f); return f;
    }

    private void saveExclusions() {
        if(page==3) {
            c.excludedBlocks=excludedBlocksField.getText();
            c.excludedItems=excludedItemsField.getText();
            c.excludedEntities=excludedEntitiesField.getText();
            EchoConfig.save();
        }
    }

    private void toggle(int x,int y,String name,BooleanSupplier get,Consumer<Boolean> set) {
        addDrawableChild(ButtonWidget.builder(Text.literal(name+": "+(get.getAsBoolean()?"ВКЛ":"ВЫКЛ")),
                b->{set.accept(!get.getAsBoolean());refresh();}).dimensions(x,y,290,20).build());
    }
    private void cycle(int x,int y,String name,Supplier<String> value,Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(name+": "+value.get()+" ›"),
                b->{action.run();refresh();}).dimensions(x,y,290,20).build());
    }
    private float step(float v,float min,float max,float delta) {
        return v+delta>max+.0001f?min:v+delta;
    }
    private void refresh(){EchoConfig.save();clearAndInit();}
    @Override
    public void render(DrawContext g,int mx,int my,float delta) {
        g.fill(0,0,width,height,0xF0101018);
        super.render(g,mx,my,delta);
        g.drawCenteredTextWithShadow(textRenderer,title,width/2,Math.max(12,height/10),0xFFFFFF);
        String[] names={"Звуки","Эхолокация","Интерфейс и тестирование","Списки исключений"};
        g.drawCenteredTextWithShadow(textRenderer,Text.literal(names[page]),width/2,
                Math.max(28,height/10+14),0xAAAAAA);
    }
    @Override
    public void close(){saveExclusions();EchoConfig.save();if(client!=null)client.setScreen(parent);}
}
