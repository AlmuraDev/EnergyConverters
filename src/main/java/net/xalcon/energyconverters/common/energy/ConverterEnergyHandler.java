package net.xalcon.energyconverters.common.energy;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.xalcon.energyconverters.common.EnergyConvertersConfig;
import net.xalcon.energyconverters.common.blocks.EnergyTier;
import net.xalcon.energyconverters.common.blocks.TieredConverterBlock;
import net.xalcon.energyconverters.common.tiles.ConverterBlockEntity;
import net.xalcon.energyconverters.common.tiles.EnergyBridgeBlockEntity;
import org.jspecify.annotations.Nullable;

/**
 * An EU converter's NeoForge energy (1.12 ForgeEnergyConsumptionHandler and ForgeEnergyProductionHandler, and the IC2 sink and source):
 * a consumer takes energy in, a producer lets it be taken out, at most its tier's rate at a time. It shows the bridge's energy as its own.
 */
public final class ConverterEnergyHandler implements EnergyHandler {
    private final ConverterBlockEntity converter;
    private final boolean producer;
    private final @Nullable Direction side;

    /**
     * @param side the side of the converter it is for (null for none), so the screens can tell what went through each side
     */
    public ConverterEnergyHandler(ConverterBlockEntity converter, boolean producer, @Nullable Direction side) {
        this.converter = converter;
        this.producer = producer;
        this.side = side;
    }

    /**
     * @return the tier of the converter's block
     */
    public static EnergyTier tier(BlockState state) {
        return state.hasProperty(TieredConverterBlock.TIER) ? state.getValue(TieredConverterBlock.TIER) : EnergyTier.LV;
    }

    private static double ratio() {
        return EnergyConvertersConfig.feConversion();
    }

    @Override
    public long getAmountAsLong() {
        EnergyBridgeBlockEntity bridge = this.converter.getEnergyBridge();
        return bridge == null ? 0 : (long) (bridge.getStoredEnergy() / ratio());
    }

    @Override
    public long getCapacityAsLong() {
        EnergyBridgeBlockEntity bridge = this.converter.getEnergyBridge();
        return bridge == null ? 0 : (long) (bridge.getStoredEnergyMax() / ratio());
    }

    @Override
    public int insert(int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        if (this.producer || amount == 0) {
            return 0;
        }
        EnergyBridgeBlockEntity bridge = this.converter.getEnergyBridge();
        if (bridge == null) {
            return 0;
        }
        double ratio = ratio();
        int accepted = (int) Math.min(Math.min(amount, tier(this.converter.getBlockState()).transferRate()),
            Math.floor(bridge.getInsertableEnergy() / ratio));
        if (accepted <= 0) {
            return 0;
        }
        bridge.addEnergy(accepted * ratio, transaction);
        this.converter.recordMoved(accepted, this.side, transaction);
        return accepted;
    }

    @Override
    public int extract(int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        if (!this.producer || amount == 0) {
            return 0;
        }
        EnergyBridgeBlockEntity bridge = this.converter.getEnergyBridge();
        if (bridge == null) {
            return 0;
        }
        double ratio = ratio();
        int taken = (int) Math.min(Math.min(amount, tier(this.converter.getBlockState()).transferRate()),
            Math.floor(bridge.getStoredEnergy() / ratio));
        if (taken <= 0) {
            return 0;
        }
        bridge.takeEnergy(taken * ratio, transaction);
        this.converter.recordMoved(taken, this.side, transaction);
        return taken;
    }
}
