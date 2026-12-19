package net.xalcon.energyconverters.common.tiles;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.xalcon.energyconverters.common.init.ModBlockEntities;

/**
 * An MJ consumer (1.12 TileEntityConsumerMj): BuildCraft's engines and kinesis pipes put power into the bridge through it.
 */
public class MjConsumerBlockEntity extends MjConverterBlockEntity {
    public MjConsumerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENERGY_CONSUMER_MJ.get(), pos, state);
    }
}
