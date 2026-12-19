package net.xalcon.energyconverters.common.init;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.xalcon.energyconverters.EnergyConverters;
import net.xalcon.energyconverters.common.blocks.ConverterBlockItem;
import org.jspecify.annotations.Nullable;

/**
 * The blocks' items, with the blocks' ids.
 */
public final class ModItems {
    public static final DeferredRegister.Items REGISTER = DeferredRegister.createItems(EnergyConverters.MOD_ID);

    public static final DeferredItem<BlockItem> ENERGY_BRIDGE = REGISTER.registerItem(ModBlocks.ENERGY_BRIDGE.getId().getPath(),
        properties -> new BlockItem(ModBlocks.ENERGY_BRIDGE.get(), properties), () -> new Item.Properties().useBlockDescriptionPrefix());
    public static final DeferredItem<ConverterBlockItem> ENERGY_CONSUMER_EU = converter(ModBlocks.ENERGY_CONSUMER_EU, null);
    public static final DeferredItem<ConverterBlockItem> ENERGY_PRODUCER_EU = converter(ModBlocks.ENERGY_PRODUCER_EU, null);
    public static final DeferredItem<ConverterBlockItem> ENERGY_CONSUMER_MJ = converter(ModBlocks.ENERGY_CONSUMER_MJ, null);
    public static final DeferredItem<ConverterBlockItem> ENERGY_PRODUCER_MJ = converter(ModBlocks.ENERGY_PRODUCER_MJ,
        EnergyConverters.MOD_ID + ".mj_hint");

    private ModItems() {
    }

    private static DeferredItem<ConverterBlockItem> converter(DeferredBlock<?> block, @Nullable String hint) {
        return REGISTER.registerItem(block.getId().getPath(), properties -> new ConverterBlockItem(block.get(), properties, hint),
            () -> new Item.Properties().useBlockDescriptionPrefix());
    }
}
