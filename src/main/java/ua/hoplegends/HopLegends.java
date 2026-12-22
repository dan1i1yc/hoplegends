package ua.hoplegends;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;

public class HopLegends implements ModInitializer {
    public static Item MIDAS, SHADOW, KATANA, EMERALD, VAMPIRE;

    @Override
    public void onInitialize() {
        MIDAS = register("midas_sword", ToolMaterial.DIAMOND);
        SHADOW = register("shadow_blade", ToolMaterial.DIAMOND);
        KATANA = register("dragon_katana", ToolMaterial.DIAMOND);
        EMERALD = register("emerald_blade", ToolMaterial.DIAMOND);
        VAMPIRE = register("vampire_sabre", ToolMaterial.NETHERITE);
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(tab -> {
            tab.accept(MIDAS);
            tab.accept(SHADOW);
            tab.accept(KATANA);
            tab.accept(EMERALD);
            tab.accept(VAMPIRE);
        });
        Events.register();
    }

    private static Item register(String name, ToolMaterial material) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath("hoplegends", name));
        Item.Properties props = new Item.Properties().sword(material, 3.0F, -2.4F).setId(key);
        return Registry.register(BuiltInRegistries.ITEM, key, new LegendItem(props));
    }
}
