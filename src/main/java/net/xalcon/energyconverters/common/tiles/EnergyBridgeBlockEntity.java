package net.xalcon.energyconverters.common.tiles;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.xalcon.energyconverters.common.EnergyConvertersConfig;
import net.xalcon.energyconverters.common.energy.RateMeter;
import net.xalcon.energyconverters.common.init.ModBlockEntities;
import org.jspecify.annotations.Nullable;

/**
 * The energy bridge's store, in Energy Converters energy (the converters' factors turn each power system's units into it). Energy put in
 * loses the configured share on the way. NeoForge's energy moves it inside transactions, so its changes take part in them; BuildCraft's
 * MJ changes it directly (with its simulate flag).
 * <p>
 * Saved as 1.12's was: {@code energy} (a double).
 */
public class EnergyBridgeBlockEntity extends BlockEntity {
    private static final String ENERGY = "energy";

    private final Journal journal = new Journal();
    // What came in (before the loss) and went out, for the bridge's screen
    private final RateMeter inMeter = new RateMeter();
    private final RateMeter outMeter = new RateMeter();
    private double energyStored;

    public EnergyBridgeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENERGY_BRIDGE.get(), pos, state);
    }

    public double getStoredEnergy() {
        return this.energyStored;
    }

    public double getStoredEnergyMax() {
        return EnergyConvertersConfig.bridgeEnergyBuffer();
    }

    /**
     * @return the game time, for the rate meters (0 outside a level)
     */
    public long gameTime() {
        return this.level == null ? 0 : this.level.getGameTime();
    }

    /**
     * @return the energy put in a tick, over the last second (before the conversion loss)
     */
    public double getInputRate() {
        return this.inMeter.perTick(this.gameTime());
    }

    /**
     * @return the energy taken out a tick, over the last second
     */
    public double getOutputRate() {
        return this.outMeter.perTick(this.gameTime());
    }

    /**
     * @return how much energy can still be put in (before the conversion loss) until the bridge is full
     */
    public double getInsertableEnergy() {
        double kept = EnergyConvertersConfig.keptOnConversion();
        double room = Math.max(0, this.getStoredEnergyMax() - this.energyStored);
        return kept <= 0 ? Double.MAX_VALUE : room / kept;
    }

    /**
     * Puts energy in, inside a transaction.
     *
     * @return how much of the energy offered was used (the loss included)
     */
    public double addEnergy(double amountIn, TransactionContext transaction) {
        return this.add(amountIn, transaction, false);
    }

    /**
     * Puts energy in outside of a transaction.
     *
     * @return how much of the energy offered was (or would be) used (the loss included)
     */
    public double addEnergy(double amountIn, boolean simulate) {
        return this.add(amountIn, null, simulate);
    }

    /**
     * Takes energy out, inside a transaction.
     *
     * @return how much was taken
     */
    public double takeEnergy(double maxAmount, TransactionContext transaction) {
        return this.take(maxAmount, transaction, false);
    }

    /**
     * Takes energy out outside of a transaction.
     *
     * @return how much was (or would be) taken
     */
    public double takeEnergy(double maxAmount, boolean simulate) {
        return this.take(maxAmount, null, simulate);
    }

    private double add(double amountIn, @Nullable TransactionContext transaction, boolean simulate) {
        if (amountIn <= 0) {
            return 0;
        }
        double kept = EnergyConvertersConfig.keptOnConversion();
        double amount = amountIn * kept;
        double max = this.getStoredEnergyMax();
        if (amount + this.energyStored > max) {
            amount = Math.max(0, max - this.energyStored);
        }
        if (!simulate && amount > 0) {
            this.set(this.energyStored + amount, transaction);
        }
        // Everything offered is used up when all of it is lost
        double used = kept <= 0 ? amountIn : amount / kept;
        if (!simulate) {
            this.inMeter.add(this.gameTime(), used, transaction);
        }
        return used;
    }

    private double take(double maxAmount, @Nullable TransactionContext transaction, boolean simulate) {
        if (maxAmount <= 0) {
            return 0;
        }
        double amount = Math.min(maxAmount, this.energyStored);
        if (!simulate && amount > 0) {
            this.set(this.energyStored - amount, transaction);
            this.outMeter.add(this.gameTime(), amount, transaction);
        }
        return amount;
    }

    private void set(double energy, @Nullable TransactionContext transaction) {
        if (transaction != null) {
            this.journal.updateSnapshots(transaction);
            this.energyStored = energy;
        } else {
            this.energyStored = energy;
            this.setChanged();
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.energyStored = Math.max(0, input.getDoubleOr(ENERGY, 0));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putDouble(ENERGY, this.energyStored);
    }

    /**
     * Rolls the store back when a transaction that changed it is aborted.
     */
    private final class Journal extends SnapshotJournal<Double> {
        @Override
        protected Double createSnapshot() {
            return EnergyBridgeBlockEntity.this.energyStored;
        }

        @Override
        protected void revertToSnapshot(Double snapshot) {
            EnergyBridgeBlockEntity.this.energyStored = snapshot;
        }

        @Override
        protected void onRootCommit(Double originalState) {
            EnergyBridgeBlockEntity.this.setChanged();
        }
    }
}
