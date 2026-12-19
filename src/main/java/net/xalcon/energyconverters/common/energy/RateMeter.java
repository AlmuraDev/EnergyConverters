package net.xalcon.energyconverters.common.energy;

import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

/**
 * How much moved a tick, on average over the last second (20 ticks), for the energy bridge's screen. What moves inside a transaction only
 * counts once the transaction is committed.
 */
public final class RateMeter {
    public static final int WINDOW = 20;

    private final long[] ticks = new long[WINDOW];
    private final double[] amounts = new double[WINDOW];
    private final Journal journal = new Journal();
    private int changing;

    public RateMeter() {
        Arrays.fill(this.ticks, Long.MIN_VALUE);
    }

    /**
     * Counts an amount moved in a tick (in a transaction, if one is given).
     */
    public void add(long gameTime, double amount, @Nullable TransactionContext transaction) {
        if (amount <= 0) {
            return;
        }
        int bucket = Math.floorMod(gameTime, WINDOW);
        if (transaction != null) {
            this.changing = bucket;
            this.journal.updateSnapshots(transaction);
        }
        if (this.ticks[bucket] != gameTime) {
            this.ticks[bucket] = gameTime;
            this.amounts[bucket] = 0;
        }
        this.amounts[bucket] += amount;
    }

    /**
     * @return how much moved a tick over the last second
     */
    public double perTick(long gameTime) {
        double total = 0;
        for (int i = 0; i < WINDOW; i++) {
            if (this.ticks[i] <= gameTime && this.ticks[i] > gameTime - WINDOW) {
                total += this.amounts[i];
            }
        }
        return total / WINDOW;
    }

    private record Bucket(int index, long tick, double amount) {
    }

    /**
     * Puts the bucket a transaction changed back when the transaction is aborted.
     */
    private final class Journal extends SnapshotJournal<Bucket> {
        @Override
        protected Bucket createSnapshot() {
            int index = RateMeter.this.changing;
            return new Bucket(index, RateMeter.this.ticks[index], RateMeter.this.amounts[index]);
        }

        @Override
        protected void revertToSnapshot(Bucket snapshot) {
            RateMeter.this.ticks[snapshot.index()] = snapshot.tick();
            RateMeter.this.amounts[snapshot.index()] = snapshot.amount();
        }
    }
}
