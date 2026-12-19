package net.xalcon.energyconverters.common.tiles;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.xalcon.energyconverters.common.energy.ConverterEnergyHandler;
import net.xalcon.energyconverters.common.init.ModBlockEntities;
import org.jspecify.annotations.Nullable;

/**
 * An EU consumer (1.12 TileEntityConsumerEu and TileEntityConsumerFe): Tech Reborn's cables and machines, or anything else giving
 * NeoForge's energy, put energy into the bridge through it.
 */
public class EnergyConsumerBlockEntity extends ConverterBlockEntity {
    // One for each side (and one for no side), so what goes through each side can be told apart
    private final ConverterEnergyHandler[] energyHandlers = new ConverterEnergyHandler[SIDES + 1];

    public EnergyConsumerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENERGY_CONSUMER_EU.get(), pos, state);
    }

    public EnergyHandler getEnergyHandler() {
        return this.getEnergyHandler(null);
    }

    /**
     * @return the energy handler for a side (null for none)
     */
    public EnergyHandler getEnergyHandler(@Nullable Direction side) {
        int index = sideIndex(side);
        ConverterEnergyHandler handler = this.energyHandlers[index];
        if (handler == null) {
            handler = new ConverterEnergyHandler(this, false, side);
            this.energyHandlers[index] = handler;
        }
        return handler;
    }
}
