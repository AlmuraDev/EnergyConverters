package net.xalcon.energyconverters.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.Level;
import net.xalcon.energyconverters.EnergyConverters;
import net.xalcon.energyconverters.common.EnergyConvertersConfig;
import net.xalcon.energyconverters.common.energy.ConverterEnergyHandler;
import net.xalcon.energyconverters.common.energy.mj.MjSupport;
import net.xalcon.energyconverters.common.tiles.ConverterBlockEntity;
import net.xalcon.energyconverters.common.tiles.EnergyBridgeBlockEntity;
import net.xalcon.energyconverters.common.tiles.EnergyConsumerBlockEntity;
import net.xalcon.energyconverters.common.tiles.EnergyProducerBlockEntity;
import net.xalcon.energyconverters.common.tiles.MjConsumerBlockEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * What an energy bridge is doing, for its screen: what it holds, what comes in and goes out, and what each converter next to it moves.
 * Rates are a tick, over the last second. {@code present} is false when the bridge is gone (or the player too far), which closes the screen.
 */
public record BridgeStats(BlockPos pos, boolean present, double stored, double capacity, double inputRate, double outputRate,
    double conversionLoss, double feConversion, double mjConversion, boolean buildcraft, List<Converter> converters)
    implements CustomPacketPayload {

    public static final Type<BridgeStats> TYPE = new Type<>(EnergyConverters.id("bridge_stats"));
    public static final StreamCodec<FriendlyByteBuf, BridgeStats> STREAM_CODEC = StreamCodec.ofMember(BridgeStats::write, BridgeStats::read);

    /**
     * A converter's kind: what it takes or gives, and in which units.
     */
    public enum Kind {
        ENERGY_CONSUMER(false, "FE"),
        ENERGY_PRODUCER(true, "FE"),
        MJ_CONSUMER(false, "MJ"),
        MJ_PRODUCER(true, "MJ");

        private final boolean producer;
        private final String unit;

        Kind(boolean producer, String unit) {
            this.producer = producer;
            this.unit = unit;
        }

        public boolean producer() {
            return this.producer;
        }

        public String unit() {
            return this.unit;
        }

        public boolean mj() {
            return this == MJ_CONSUMER || this == MJ_PRODUCER;
        }
    }

    /**
     * A converter next to the bridge.
     *
     * @param side which side of the bridge it is on
     * @param tier the EU converters' tier (EnergyTier's ordinal), -1 for others
     * @param rate what it moved a tick, in its units
     * @param maxRate the most it moves a tick (its tier's rate), -1 when there's no limit
     * @param targets for producers, how many blocks next to it take its power; -1 when not known
     * @param requested how much is asked for a tick, in its units (an MJ producer's receivers, an MJ consumer's room); -1 when not known
     */
    public record Converter(Direction side, Kind kind, int tier, double rate, double maxRate, int targets, double requested) {
        private void write(FriendlyByteBuf buffer) {
            buffer.writeEnum(this.side);
            buffer.writeEnum(this.kind);
            buffer.writeVarInt(this.tier + 1);
            buffer.writeDouble(this.rate);
            buffer.writeDouble(this.maxRate);
            buffer.writeVarInt(this.targets + 1);
            buffer.writeDouble(this.requested);
        }

        private static Converter read(FriendlyByteBuf buffer) {
            return new Converter(buffer.readEnum(Direction.class), buffer.readEnum(Kind.class), buffer.readVarInt() - 1, buffer.readDouble(),
                buffer.readDouble(), buffer.readVarInt() - 1, buffer.readDouble());
        }
    }

    /**
     * @return what's there for a bridge that is gone
     */
    public static BridgeStats absent(BlockPos pos) {
        return new BridgeStats(pos, false, 0, 0, 0, 0, 0, 0, 0, false, List.of());
    }

    /**
     * @return what a bridge is doing now
     */
    public static BridgeStats of(Level level, EnergyBridgeBlockEntity bridge) {
        List<Converter> converters = new ArrayList<>();
        for (Direction side : Direction.values()) {
            BlockPos pos = bridge.getBlockPos().relative(side);
            if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof ConverterBlockEntity converter)
                || converter.getEnergyBridge() != bridge) {
                continue;
            }
            converters.add(converter(side, converter));
        }
        return new BridgeStats(bridge.getBlockPos(), true, bridge.getStoredEnergy(), bridge.getStoredEnergyMax(), bridge.getInputRate(),
            bridge.getOutputRate(), 100 * (1 - EnergyConvertersConfig.keptOnConversion()), EnergyConvertersConfig.feConversion(),
            EnergyConvertersConfig.mjConversion(), MjSupport.isAvailable(), converters);
    }

    /**
     * @return a converter as the screens show it, on a side of its bridge
     */
    public static Converter converter(Direction side, ConverterBlockEntity converter) {
        if (converter instanceof EnergyConsumerBlockEntity || converter instanceof EnergyProducerBlockEntity) {
            var tier = ConverterEnergyHandler.tier(converter.getBlockState());
            boolean producer = converter instanceof EnergyProducerBlockEntity;
            return new Converter(side, producer ? Kind.ENERGY_PRODUCER : Kind.ENERGY_CONSUMER, tier.ordinal(), converter.getRate(),
                tier.transferRate(), producer ? converter.getTargets() : -1, -1);
        }
        if (converter instanceof MjConsumerBlockEntity consumer) {
            return new Converter(side, Kind.MJ_CONSUMER, -1, converter.getRate(), -1, -1, MjSupport.requestedBy(consumer));
        }
        return new Converter(side, Kind.MJ_PRODUCER, -1, converter.getRate(), -1, converter.getTargets(), converter.getRequested());
    }

    public static void writeConverter(FriendlyByteBuf buffer, Converter converter) {
        converter.write(buffer);
    }

    public static Converter readConverter(FriendlyByteBuf buffer) {
        return Converter.read(buffer);
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeBoolean(this.present);
        buffer.writeDouble(this.stored);
        buffer.writeDouble(this.capacity);
        buffer.writeDouble(this.inputRate);
        buffer.writeDouble(this.outputRate);
        buffer.writeDouble(this.conversionLoss);
        buffer.writeDouble(this.feConversion);
        buffer.writeDouble(this.mjConversion);
        buffer.writeBoolean(this.buildcraft);
        buffer.writeVarInt(this.converters.size());
        for (Converter converter : this.converters) {
            converter.write(buffer);
        }
    }

    private static BridgeStats read(FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        boolean present = buffer.readBoolean();
        double stored = buffer.readDouble();
        double capacity = buffer.readDouble();
        double inputRate = buffer.readDouble();
        double outputRate = buffer.readDouble();
        double conversionLoss = buffer.readDouble();
        double feConversion = buffer.readDouble();
        double mjConversion = buffer.readDouble();
        boolean buildcraft = buffer.readBoolean();
        int count = Math.min(buffer.readVarInt(), Direction.values().length);
        List<Converter> converters = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            converters.add(Converter.read(buffer));
        }
        return new BridgeStats(pos, present, stored, capacity, inputRate, outputRate, conversionLoss, feConversion, mjConversion, buildcraft,
            converters);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
