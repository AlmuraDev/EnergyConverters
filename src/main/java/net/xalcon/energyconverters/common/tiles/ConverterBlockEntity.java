package net.xalcon.energyconverters.common.tiles;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.xalcon.energyconverters.common.energy.RateMeter;
import org.jspecify.annotations.Nullable;

import java.lang.ref.WeakReference;

/**
 * A converter's block entity: finds the energy bridge next to it (1.12 TileEntityConverterBase). Converters keep nothing of their own.
 */
public abstract class ConverterBlockEntity extends BlockEntity {
    public static final int SIDES = 6;
    private WeakReference<EnergyBridgeBlockEntity> cachedBridge = new WeakReference<>(null);
    // What this converter moved, in its power system's units (FE, or MJ), for the bridge's screen
    private final RateMeter meter = new RateMeter();
    // The same, for each side it went through (the last one for power that came through no side)
    private final RateMeter[] sideMeters = new RateMeter[SIDES + 1];
    // What a producer found around it: how many blocks take its power (on its last tick), and how much they asked for a tick, over the
    // last second (BuildCraft's pipes ask now and then); requestKnown is false when its power system doesn't say
    private int targets = -1;
    private final RateMeter requested = new RateMeter();
    private boolean requestKnown;

    protected ConverterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        for (int i = 0; i < this.sideMeters.length; i++) {
            this.sideMeters[i] = new RateMeter();
        }
    }

    /**
     * @return a side's index in per-side arrays: the direction's ordinal, or 6 for no side
     */
    public static int sideIndex(@Nullable Direction side) {
        return side == null ? SIDES : side.ordinal();
    }

    /**
     * @return the energy bridge next to this converter, or null when there's none
     */
    public @Nullable EnergyBridgeBlockEntity getEnergyBridge() {
        Level level = this.level;
        if (level == null) {
            return null;
        }
        EnergyBridgeBlockEntity bridge = this.cachedBridge.get();
        if (bridge != null && !bridge.isRemoved() && bridge.getLevel() == level && bridge.getBlockPos().distManhattan(this.worldPosition) == 1) {
            return bridge;
        }
        for (Direction direction : Direction.values()) {
            BlockPos pos = this.worldPosition.relative(direction);
            // Never loads a chunk to look
            if (!level.isLoaded(pos)) {
                continue;
            }
            if (level.getBlockEntity(pos) instanceof EnergyBridgeBlockEntity found && !found.isRemoved()) {
                this.cachedBridge = new WeakReference<>(found);
                return found;
            }
        }
        this.cachedBridge = new WeakReference<>(null);
        return null;
    }

    /**
     * Counts power this converter moved, in its power system's units (in a transaction, if one is given).
     */
    public void recordMoved(double amount, @Nullable TransactionContext transaction) {
        this.recordMoved(amount, null, transaction);
    }

    /**
     * Counts power this converter moved through one of its sides, in its power system's units (in a transaction, if one is given).
     */
    public void recordMoved(double amount, @Nullable Direction side, @Nullable TransactionContext transaction) {
        long gameTime = this.level == null ? 0 : this.level.getGameTime();
        this.meter.add(gameTime, amount, transaction);
        this.sideMeters[sideIndex(side)].add(gameTime, amount, transaction);
    }

    /**
     * @return the power that went through a side a tick, over the last second, in the power system's units
     */
    public double getRate(@Nullable Direction side) {
        return this.sideMeters[sideIndex(side)].perTick(this.level == null ? 0 : this.level.getGameTime());
    }

    /**
     * @return the power this converter moved a tick, over the last second, in its power system's units
     */
    public double getRate() {
        return this.meter.perTick(this.level == null ? 0 : this.level.getGameTime());
    }

    /**
     * Notes what a producer found around it this tick.
     *
     * @param targets how many blocks next to it take its power
     * @param requested how much they asked for (in the power system's units), or -1 when that isn't known
     */
    public void recordTargets(int targets, double requested) {
        this.targets = targets;
        this.requestKnown = requested >= 0;
        if (requested > 0) {
            this.requested.add(this.level == null ? 0 : this.level.getGameTime(), requested, null);
        }
    }

    /**
     * @return how many blocks next to this producer take its power (as of its last tick), or -1 when it hasn't looked
     */
    public int getTargets() {
        return this.targets;
    }

    /**
     * @return how much the blocks next to this producer asked for a tick, over the last second, or -1 when that isn't known
     */
    public double getRequested() {
        return this.requestKnown ? this.requested.perTick(this.level == null ? 0 : this.level.getGameTime()) : -1;
    }

    /**
     * Called each tick on the server, for producers.
     */
    public void serverTick(ServerLevel level) {
    }
}
