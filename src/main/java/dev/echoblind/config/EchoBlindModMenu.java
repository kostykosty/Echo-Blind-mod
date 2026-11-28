package dev.echoblind.config;
import com.terraformersmc.modmenu.api.*;
public final class EchoBlindModMenu implements ModMenuApi {
 public ConfigScreenFactory<?> getModConfigScreenFactory(){return EchoConfigScreen::new;}
}