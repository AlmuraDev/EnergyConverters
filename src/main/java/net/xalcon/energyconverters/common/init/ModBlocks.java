package net.xalcon.energyconverters.common.init;

import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.xalcon.energyconverters.EnergyConverters;
import net.xalcon.energyconverters.common.blocks.ConverterBlock;
import net.xalcon.energyconverters.common.blocks.EnergyBridgeBlock;
import net.xalcon.energyconverters.common.blocks.TieredConverterBlock;

/**
 * The blocks, with the 1.12 ids. 1.12's FE, RF and Tesla converters aren't here: NeoForge's energy is the one energy system of 26.3
 * besides MJ, and the EU converters (Tech Reborn's EU being NeoForge's energy) take their place. The MJ converters are always registered,
 * so worlds keep them when BuildCraft is taken out; they only move power while BuildCraft is installed.
 */
public final class ModBlocks {
    public static final DeferredRegister.Blocks REGISTER = DeferredRegister.createBlocks(EnergyConverters.MOD_ID);

    public static final DeferredBlock<EnergyBridgeBlock> ENERGY_BRIDGE = REGISTER.registerBlock(EnergyBridgeBlock.INTERNAL_NAME,
        EnergyBridgeBlock::new, () -> properties().noOcclusion().isRedstoneConductor((state, level, pos) -> false)
            .isSuffocating((state, level, pos) -> false));

    public static final DeferredBlock<TieredConverterBlock> ENERGY_CONSUMER_EU = REGISTER.registerBlock("energy_consumer_eu",
        properties -> new TieredConverterBlock(properties, ModBlockEntities.ENERGY_CONSUMER_EU, false), ModBlocks::properties);
    public static final DeferredBlock<TieredConverterBlock> ENERGY_PRODUCER_EU = REGISTER.registerBlock("energy_producer_eu",
        properties -> new TieredConverterBlock(properties, ModBlockEntities.ENERGY_PRODUCER_EU, true), ModBlocks::properties);

    public static final DeferredBlock<ConverterBlock> ENERGY_CONSUMER_MJ = REGISTER.registerBlock("energy_consumer_mj",
        properties -> new ConverterBlock(properties, ModBlockEntities.ENERGY_CONSUMER_MJ, false), ModBlocks::properties);
    public static final DeferredBlock<ConverterBlock> ENERGY_PRODUCER_MJ = REGISTER.registerBlock("energy_producer_mj",
        properties -> new ConverterBlock(properties, ModBlockEntities.ENERGY_PRODUCER_MJ, true), ModBlocks::properties);

    private ModBlocks() {
    }

    /**
     * 1.12's iron blocks: hardness 2, resistance 5, mined with a pickaxe.
     */
    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(BlockSoundSets.METAL).strength(2.0F, 5.0F)
            .requiresCorrectToolForDrops();
    }
}
