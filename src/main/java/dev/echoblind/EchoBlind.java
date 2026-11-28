package dev.echoblind;
import dev.echoblind.item.ModItems;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
public final class EchoBlind implements ModInitializer {
 public static final String MOD_ID="echo_blind";
 public static final Logger LOGGER=LoggerFactory.getLogger(MOD_ID);
 public void onInitialize(){ModItems.register();LOGGER.info("Echo Blind initialized");}
}