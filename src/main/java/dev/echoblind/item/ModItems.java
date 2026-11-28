package dev.echoblind.item;

import dev.echoblind.EchoBlind;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public final class ModItems {
    public static final Item BLINDFOLD = Registry.register(
        Registries.ITEM,
        Identifier.of(EchoBlind.MOD_ID, "blindfold"),
        new Item(new Item.Settings()
            .registryKey(RegistryKey.of(RegistryKeys.ITEM, Identifier.of(EchoBlind.MOD_ID, "blindfold")))
            .maxCount(1)
            .equippable(EquipmentSlot.HEAD))
    );

    private ModItems() {}

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> entries.add(BLINDFOLD));
        EchoBlind.LOGGER.info("Registered blindfold");
    }
}
