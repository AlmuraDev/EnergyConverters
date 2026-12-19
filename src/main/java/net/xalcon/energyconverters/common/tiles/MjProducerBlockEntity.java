package net.xalcon.energyconverters.common.tiles;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.xalcon.energyconverters.common.energy.mj.MjSupport;
import net.xalcon.energyconverters.common.init.ModBlockEntities;

/**
 * An MJ producer (1.12 TileEntityProducerMj): each tick it gives the bridge's energy as MJ to the BuildCraft receivers around it (a wooden
 * kinesis pipe, machines).
 */
public class MjProducerBlockEntity extends MjConverterBlockEntity {
    public MjProducerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENERGY_PRODUCER_MJ.get(), pos, state);
    }

    @Override
    public void serverTick(ServerLevel level) {
        MjSupport.tickProducer(level, this);
    }
}
