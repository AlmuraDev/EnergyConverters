package net.xalcon.energyconverters.common.tiles;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.xalcon.energyconverters.common.blocks.EnergyTier;
import net.xalcon.energyconverters.common.blocks.TieredConverterBlock;
import net.xalcon.energyconverters.common.init.ModBlockEntities;
import net.xalcon.energyconverters.common.init.ModBlocks;
import net.xalcon.energyconverters.common.init.ModItems;
import net.xalcon.energyconverters.common.network.BridgeStats;
import net.xalcon.energyconverters.common.network.ConverterStats;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * The blocks' ids and the EU converters' energy: what Tech Reborn's cables and machines do with them (NeoForge's energy, in transactions).
 */
final class EnergyFlowTest {

    static EnergyBridgeBlockEntity bridge() {
        return new EnergyBridgeBlockEntity(BlockPos.ZERO, ModBlocks.ENERGY_BRIDGE.get().defaultBlockState());
    }

    static BlockState tier(TieredConverterBlock block, EnergyTier tier) {
        return block.defaultBlockState().setValue(TieredConverterBlock.TIER, tier);
    }

    static EnergyConsumerBlockEntity consumer(EnergyBridgeBlockEntity bridge, EnergyTier tier) {
        return new EnergyConsumerBlockEntity(BlockPos.ZERO.east(), tier(ModBlocks.ENERGY_CONSUMER_EU.get(), tier)) {
            @Override
            public @Nullable EnergyBridgeBlockEntity getEnergyBridge() {
                return bridge;
            }
        };
    }

    static EnergyProducerBlockEntity producer(EnergyBridgeBlockEntity bridge, EnergyTier tier) {
        return new EnergyProducerBlockEntity(BlockPos.ZERO.west(), tier(ModBlocks.ENERGY_PRODUCER_EU.get(), tier)) {
            @Override
            public @Nullable EnergyBridgeBlockEntity getEnergyBridge() {
                return bridge;
            }
        };
    }

    static int insert(EnergyHandler handler, int amount) {
        try (Transaction transaction = Transaction.openRoot()) {
            int inserted = handler.insert(amount, transaction);
            transaction.commit();
            return inserted;
        }
    }

    static int extract(EnergyHandler handler, int amount) {
        try (Transaction transaction = Transaction.openRoot()) {
            int extracted = handler.extract(amount, transaction);
            transaction.commit();
            return extracted;
        }
    }

    @Test
    void registersTheLegacyIds() {
        assertEquals("energyconverters:energy_bridge", BuiltInRegistries.BLOCK.getKey(ModBlocks.ENERGY_BRIDGE.get()).toString());
        assertEquals("energyconverters:energy_consumer_eu", BuiltInRegistries.BLOCK.getKey(ModBlocks.ENERGY_CONSUMER_EU.get()).toString());
        assertEquals("energyconverters:energy_producer_eu", BuiltInRegistries.BLOCK.getKey(ModBlocks.ENERGY_PRODUCER_EU.get()).toString());
        assertEquals("energyconverters:energy_consumer_mj", BuiltInRegistries.BLOCK.getKey(ModBlocks.ENERGY_CONSUMER_MJ.get()).toString());
        assertEquals("energyconverters:energy_producer_mj", BuiltInRegistries.BLOCK.getKey(ModBlocks.ENERGY_PRODUCER_MJ.get()).toString());
        assertEquals("energyconverters:energy_bridge", BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(ModBlockEntities.ENERGY_BRIDGE.get()).toString());
        assertEquals("energyconverters:energy_consumer_eu",
            BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(ModBlockEntities.ENERGY_CONSUMER_EU.get()).toString());
        assertEquals("[lv, mv, hv, ev, iv]", TieredConverterBlock.TIER.getPossibleValues().stream().map(EnergyTier::getSerializedName).toList()
            .toString());
    }

    @Test
    void tieredItemsKeepTheirTier() {
        // What an item's block state component (TieredConverterBlock.stack) places
        BlockState placed = BlockItemStateProperties.EMPTY.with(TieredConverterBlock.TIER, EnergyTier.HV)
            .apply(ModBlocks.ENERGY_CONSUMER_EU.get().defaultBlockState());
        assertEquals(EnergyTier.HV, placed.getValue(TieredConverterBlock.TIER));
        assertEquals(ModItems.ENERGY_CONSUMER_EU.get(), ModBlocks.ENERGY_CONSUMER_EU.get().asItem());
    }

    @Test
    void convertersHaveNeoForgesEnergyCapability() {
        EnergyBridgeBlockEntity bridge = bridge();
        EnergyConsumerBlockEntity consumer = consumer(bridge, EnergyTier.LV);
        EnergyProducerBlockEntity producer = producer(bridge, EnergyTier.LV);
        assertSame(consumer.getEnergyHandler(Direction.UP), Capabilities.Energy.BLOCK.getCapability(null, consumer.getBlockPos(),
            consumer.getBlockState(), consumer, Direction.UP));
        assertSame(producer.getEnergyHandler(), Capabilities.Energy.BLOCK.getCapability(null, producer.getBlockPos(), producer.getBlockState(),
            producer, null));
        // What goes through each side is told apart
        insert(consumer.getEnergyHandler(Direction.UP), 10);
        insert(consumer.getEnergyHandler(Direction.NORTH), 4);
        assertEquals(10 / 20d, consumer.getRate(Direction.UP), 1e-9);
        assertEquals(4 / 20d, consumer.getRate(Direction.NORTH), 1e-9);
        assertEquals(14 / 20d, consumer.getRate(), 1e-9);
    }

    @Test
    void consumerFillsTheBridgeAtItsTiersRate() {
        EnergyBridgeBlockEntity bridge = bridge();
        EnergyConsumerBlockEntity consumer = consumer(bridge, EnergyTier.HV);
        assertEquals(512, insert(consumer.getEnergyHandler(), 100_000));
        assertEquals(512, bridge.getStoredEnergy());
        assertEquals(0, extract(consumer.getEnergyHandler(), 100), "A consumer gives nothing out");
        for (int i = 0; i < 100; i++) {
            insert(consumer.getEnergyHandler(), 100_000);
        }
        assertEquals(10_000, bridge.getStoredEnergy(), "The bridge holds 10000 at most");
        assertEquals(0, insert(consumer.getEnergyHandler(), 100));
        assertEquals(10_000, consumer.getEnergyHandler().getCapacityAsLong());
    }

    @Test
    void ratesAreMeasured() {
        EnergyBridgeBlockEntity bridge = bridge();
        EnergyConsumerBlockEntity consumer = consumer(bridge, EnergyTier.HV);
        EnergyProducerBlockEntity producer = producer(bridge, EnergyTier.LV);
        insert(consumer.getEnergyHandler(), 1000);
        extract(producer.getEnergyHandler(), 1000);
        // Over the last second (20 ticks)
        assertEquals(512 / 20d, consumer.getRate(), 1e-9);
        assertEquals(32 / 20d, producer.getRate(), 1e-9);
        assertEquals(512 / 20d, bridge.getInputRate(), 1e-9);
        assertEquals(32 / 20d, bridge.getOutputRate(), 1e-9);
        // An aborted transaction doesn't count
        try (Transaction transaction = Transaction.openRoot()) {
            consumer.getEnergyHandler().insert(1000, transaction);
        }
        assertEquals(512 / 20d, consumer.getRate(), 1e-9);
        assertEquals(512 / 20d, bridge.getInputRate(), 1e-9);
    }

    @Test
    void statsGoOverTheNetwork() {
        BridgeStats stats = new BridgeStats(new BlockPos(1, 2, 3), true, 1500, 10_000, 25.6, 1.6, 0, 1, 15, true, List.of(
            new BridgeStats.Converter(Direction.UP, BridgeStats.Kind.ENERGY_CONSUMER, EnergyTier.HV.ordinal(), 25.6, 512, -1, -1),
            new BridgeStats.Converter(Direction.SOUTH, BridgeStats.Kind.MJ_PRODUCER, -1, 1.5, -1, 2, 3.25)));
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        BridgeStats.STREAM_CODEC.encode(buffer, stats);
        assertEquals(stats, BridgeStats.STREAM_CODEC.decode(buffer));

        ConverterStats converter = new ConverterStats(new BlockPos(4, 5, 6), true, stats.converters().get(1), 66.5, 15, 0, true,
            new ConverterStats.Bridge(new BlockPos(1, 2, 3), 1500, 10_000, 25.6, 1.6), List.of(
            new ConverterStats.Neighbour(Direction.DOWN, "minecraft:air", ConverterStats.Role.AIR, false, 0, 0, false, false, 0, 0),
            new ConverterStats.Neighbour(Direction.UP, "buildcrafttransport:pipe_holder", ConverterStats.Role.OTHER, false, 0, 0, true, true,
                3.25, 1.5),
            new ConverterStats.Neighbour(Direction.EAST, "techreborn:mfe", ConverterStats.Role.OTHER, true, 4000, 4_000_000, false, false,
                0, 0)));
        buffer = new FriendlyByteBuf(Unpooled.buffer());
        ConverterStats.STREAM_CODEC.encode(buffer, converter);
        assertEquals(converter, ConverterStats.STREAM_CODEC.decode(buffer));
        buffer = new FriendlyByteBuf(Unpooled.buffer());
        ConverterStats.STREAM_CODEC.encode(buffer, ConverterStats.absent(BlockPos.ZERO));
        assertEquals(ConverterStats.absent(BlockPos.ZERO), ConverterStats.STREAM_CODEC.decode(buffer));
    }

    @Test
    void abortedTransactionsLeaveTheBridgeAlone() {
        EnergyBridgeBlockEntity bridge = bridge();
        EnergyConsumerBlockEntity consumer = consumer(bridge, EnergyTier.IV);
        try (Transaction transaction = Transaction.openRoot()) {
            assertEquals(5000, consumer.getEnergyHandler().insert(5000, transaction));
            assertEquals(5000, bridge.getStoredEnergy());
        }
        assertEquals(0, bridge.getStoredEnergy());
    }

    @Test
    void producerIsPulledFromAndPushesAtItsTiersRate() {
        EnergyBridgeBlockEntity bridge = bridge();
        bridge.addEnergy(3000, false);
        EnergyProducerBlockEntity producer = producer(bridge, EnergyTier.MV);
        // A cable pulling
        assertEquals(128, extract(producer.getEnergyHandler(), 100_000));
        assertEquals(0, insert(producer.getEnergyHandler(), 100), "A producer takes nothing in");
        // A machine next to it
        SimpleEnergyHandler machine = new SimpleEnergyHandler(100_000, 100_000, 100_000);
        assertEquals(128, producer.pushEnergy(bridge, List.of(machine)));
        assertEquals(128, machine.getAmountAsLong());
        assertEquals(3000 - 256, bridge.getStoredEnergy());
        // Never into another converter
        assertEquals(0, producer.pushEnergy(bridge, List.of(consumer(bridge, EnergyTier.MV).getEnergyHandler())));
    }

    @Test
    void producerGivesNoMoreThanTheBridgeHolds() {
        EnergyBridgeBlockEntity bridge = bridge();
        bridge.addEnergy(100, false);
        EnergyProducerBlockEntity producer = producer(bridge, EnergyTier.IV);
        SimpleEnergyHandler first = new SimpleEnergyHandler(60, 60, 60);
        SimpleEnergyHandler second = new SimpleEnergyHandler(1000, 1000, 1000);
        assertEquals(100, producer.pushEnergy(bridge, List.of(first, second)));
        assertEquals(60, first.getAmountAsLong());
        assertEquals(40, second.getAmountAsLong());
        assertEquals(0, bridge.getStoredEnergy());
    }
}
