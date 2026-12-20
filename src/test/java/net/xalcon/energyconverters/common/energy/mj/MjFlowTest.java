package net.xalcon.energyconverters.common.energy.mj;

import buildcraft.api.mj.IMjConnector;
import buildcraft.api.mj.IMjReceiver;
import buildcraft.api.mj.MjAPI;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.xalcon.energyconverters.common.blocks.EnergyTier;
import net.xalcon.energyconverters.common.init.ModBlocks;
import net.xalcon.energyconverters.common.tiles.EnergyBridgeBlockEntity;
import net.xalcon.energyconverters.common.tiles.EnergyConsumerBlockEntity;
import net.xalcon.energyconverters.common.tiles.EnergyProducerBlockEntity;
import net.xalcon.energyconverters.common.tiles.MjConsumerBlockEntity;
import net.xalcon.energyconverters.common.tiles.MjProducerBlockEntity;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * BuildCraft's MJ through the bridge, and the whole way from NeoForge's energy (Tech Reborn) to MJ and back. Needs BuildCraft in the
 * tests (-PtestMods); BuildCraft's classes are only touched in {@link Flows}, so without it the tests are skipped.
 */
final class MjFlowTest {

    @Test
    void mjConsumerAndProducer() {
        assumeTrue(MjSupport.isAvailable(), "BuildCraft isn't loaded");
        Flows.mjConsumerAndProducer();
    }

    @Test
    void energyToMjAndBack() {
        assumeTrue(MjSupport.isAvailable(), "BuildCraft isn't loaded");
        Flows.energyToMjAndBack();
    }

    private static final class Flows {
        static EnergyBridgeBlockEntity bridge() {
            return new EnergyBridgeBlockEntity(BlockPos.ZERO, ModBlocks.ENERGY_BRIDGE.get().defaultBlockState());
        }

        static MjConsumerBlockEntity mjConsumer(EnergyBridgeBlockEntity bridge) {
            return new MjConsumerBlockEntity(BlockPos.ZERO.north(), ModBlocks.ENERGY_CONSUMER_MJ.get().defaultBlockState()) {
                @Override
                public @Nullable EnergyBridgeBlockEntity getEnergyBridge() {
                    return bridge;
                }
            };
        }

        static MjProducerBlockEntity mjProducer(EnergyBridgeBlockEntity bridge) {
            return new MjProducerBlockEntity(BlockPos.ZERO.south(), ModBlocks.ENERGY_PRODUCER_MJ.get().defaultBlockState()) {
                @Override
                public @Nullable EnergyBridgeBlockEntity getEnergyBridge() {
                    return bridge;
                }
            };
        }

        /**
         * Something that takes MJ, like a wooden kinesis pipe's section.
         */
        static final class Pipe implements IMjReceiver {
            final long wants;
            long received;

            Pipe(long wants) {
                this.wants = wants;
            }

            @Override
            public long getPowerRequested() {
                return this.wants - this.received;
            }

            @Override
            public long receivePower(long microJoules, boolean simulate) {
                long taken = Math.min(microJoules, this.getPowerRequested());
                if (!simulate) {
                    this.received += taken;
                }
                return microJoules - taken;
            }

            @Override
            public boolean canConnect(IMjConnector other) {
                return true;
            }
        }

        static void mjConsumerAndProducer() {
            EnergyBridgeBlockEntity bridge = bridge();
            // What BuildCraft's engines and pipes find
            MjConsumerBlockEntity consumer = mjConsumer(bridge);
            MjProducerBlockEntity producer = mjProducer(bridge);
            assertInstanceOf(BuildCraftMj.Receiver.class, MjAPI.CAP_RECEIVER.getCapability(null, consumer.getBlockPos(),
                consumer.getBlockState(), consumer, Direction.UP));
            assertInstanceOf(BuildCraftMj.Receiver.class, MjAPI.CAP_CONNECTOR.getCapability(null, consumer.getBlockPos(),
                consumer.getBlockState(), consumer, Direction.UP));
            assertInstanceOf(BuildCraftMj.Provider.class, MjAPI.CAP_CONNECTOR.getCapability(null, producer.getBlockPos(),
                producer.getBlockState(), producer, Direction.DOWN));
            assertInstanceOf(BuildCraftMj.Provider.class, MjAPI.CAP_PASSIVE_PROVIDER.getCapability(null, producer.getBlockPos(),
                producer.getBlockState(), producer, Direction.DOWN));
            assertNull(MjAPI.CAP_RECEIVER.getCapability(null, producer.getBlockPos(), producer.getBlockState(), producer, Direction.DOWN),
                "A producer takes no MJ");

            BuildCraftMj.Receiver receiver = BuildCraftMj.receiver(mjConsumer(bridge));
            // An engine gives 10 MJ: 150 in the bridge (1 MJ is 15)
            assertEquals(0, receiver.receivePower(10 * MjAPI.MJ, false));
            assertEquals(150, bridge.getStoredEnergy(), 1e-9);
            assertEquals((long) ((10_000 - 150) / 15d * MjAPI.MJ), receiver.getPowerRequested(), 1);
            assertEquals(0, receiver.receivePower(5 * MjAPI.MJ, true), "Simulated: all of it fits");
            assertEquals(150, bridge.getStoredEnergy(), 1e-9, "Simulating changes nothing");

            BuildCraftMj.Provider provider = BuildCraftMj.provider(producer);
            assertEquals(4 * MjAPI.MJ, provider.extractPower(0, 4 * MjAPI.MJ, false));
            assertEquals(90, bridge.getStoredEnergy(), 1e-6);
            assertEquals(0, provider.extractPower(7 * MjAPI.MJ, 8 * MjAPI.MJ, false), "Less than the minimum: nothing");

            Pipe pipe = new Pipe(2 * MjAPI.MJ);
            assertEquals(2 * MjAPI.MJ, BuildCraftMj.pushPower(producer, bridge, List.of(pipe, receiver)), "Not into the MJ consumer");
            assertEquals(2 * MjAPI.MJ, pipe.received);
            assertEquals(60, bridge.getStoredEnergy(), 1e-6);
        }

        static void energyToMjAndBack() {
            // Tech Reborn -> EU consumer -> bridge -> MJ producer -> a kinesis pipe
            EnergyBridgeBlockEntity bridge = bridge();
            EnergyConsumerBlockEntity consumer = new EnergyConsumerBlockEntity(BlockPos.ZERO.east(),
                ModBlocks.ENERGY_CONSUMER_EU.get().defaultBlockState()) {
                @Override
                public @Nullable EnergyBridgeBlockEntity getEnergyBridge() {
                    return bridge;
                }
            };
            SimpleEnergyHandler generator = new SimpleEnergyHandler(1000, 1000, 1000);
            generator.set(1000);
            try (Transaction transaction = Transaction.openRoot()) {
                int moved = generator.extract(consumer.getEnergyHandler().insert(1000, transaction), transaction);
                transaction.commit();
                assertEquals(EnergyTier.LV.transferRate(), moved);
            }
            assertEquals(32, bridge.getStoredEnergy(), 1e-9);
            Pipe pipe = new Pipe(100 * MjAPI.MJ);
            BuildCraftMj.pushPower(mjProducer(bridge), bridge, List.of(pipe));
            assertEquals((long) (32 / 15d * MjAPI.MJ), pipe.received, 1);
            // Less than a micro-MJ's worth stays behind
            assertEquals(0, bridge.getStoredEnergy(), 1e-4);

            // An engine -> MJ consumer -> bridge -> EU producer -> a Tech Reborn machine
            BuildCraftMj.receiver(mjConsumer(bridge)).receivePower(10 * MjAPI.MJ, false);
            EnergyProducerBlockEntity producer = new EnergyProducerBlockEntity(BlockPos.ZERO.west(),
                ModBlocks.ENERGY_PRODUCER_EU.get().defaultBlockState().setValue(
                    net.xalcon.energyconverters.common.blocks.TieredConverterBlock.TIER, EnergyTier.HV)) {
                @Override
                public @Nullable EnergyBridgeBlockEntity getEnergyBridge() {
                    return bridge;
                }
            };
            SimpleEnergyHandler machine = new SimpleEnergyHandler(10_000, 10_000, 10_000);
            try (Transaction transaction = Transaction.openRoot()) {
                // A cable pulling it in
                int pulled = producer.getEnergyHandler().extract(100, transaction);
                machine.insert(pulled, transaction);
                transaction.commit();
            }
            assertEquals(100, machine.getAmountAsLong());
            assertEquals(50, bridge.getStoredEnergy(), 1e-4);
        }
    }
}
