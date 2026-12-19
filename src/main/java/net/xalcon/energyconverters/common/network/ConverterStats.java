package net.xalcon.energyconverters.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.xalcon.energyconverters.EnergyConverters;
import net.xalcon.energyconverters.common.EnergyConvertersConfig;
import net.xalcon.energyconverters.common.energy.mj.MjSupport;
import net.xalcon.energyconverters.common.tiles.ConverterBlockEntity;
import net.xalcon.energyconverters.common.tiles.EnergyBridgeBlockEntity;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * What a converter is doing, for its screen: what it moves and at what rate, its bridge, and what is on each of its sides (what that block
 * holds or asks for, and what went through that side). Rates are a tick, over the last second. {@code present} is false when the converter
 * is gone (or the player too far), which closes the screen.
 *
 * @param converter the converter itself, as the bridge's screen shows it (its side is the bridge's side, or null without a bridge)
 * @param room for consumers, how much more the bridge takes (in the converter's units); for producers, how much it holds
 * @param conversion how much bridge energy one of the converter's units is
 */
public record ConverterStats(BlockPos pos, boolean present, BridgeStats.Converter converter, double room, double conversion,
    double conversionLoss, boolean buildcraft, @Nullable Bridge bridge, List<Neighbour> neighbours) implements CustomPacketPayload {

    public static final Type<ConverterStats> TYPE = new Type<>(EnergyConverters.id("converter_stats"));
    public static final StreamCodec<FriendlyByteBuf, ConverterStats> STREAM_CODEC = StreamCodec.ofMember(ConverterStats::write,
        ConverterStats::read);

    /**
     * The converter's bridge.
     */
    public record Bridge(BlockPos pos, double stored, double capacity, double inputRate, double outputRate) {
    }

    /**
     * What is next to the converter.
     */
    public enum Role {
        /** Not loaded, so not known */
        UNLOADED,
        AIR,
        BRIDGE,
        /** Another converter: power never moves between converters */
        CONVERTER,
        OTHER
    }

    /**
     * A block next to the converter.
     *
     * @param block the block's id
     * @param energy whether it has NeoForge's energy on that side, with what it holds
     * @param mjReceiver whether it takes MJ, asking for {@code mjRequested} a tick
     * @param mjConnector whether MJ connects to it (kinesis pipes, engines, machines)
     * @param rate what went through that side a tick, in the converter's units
     */
    public record Neighbour(Direction side, String block, Role role, boolean energy, long energyAmount, long energyCapacity,
        boolean mjReceiver, boolean mjConnector, double mjRequested, double rate) {

        private void write(FriendlyByteBuf buffer) {
            buffer.writeEnum(this.side);
            buffer.writeUtf(this.block);
            buffer.writeEnum(this.role);
            buffer.writeBoolean(this.energy);
            buffer.writeVarLong(this.energyAmount);
            buffer.writeVarLong(this.energyCapacity);
            buffer.writeBoolean(this.mjReceiver);
            buffer.writeBoolean(this.mjConnector);
            buffer.writeDouble(this.mjRequested);
            buffer.writeDouble(this.rate);
        }

        private static Neighbour read(FriendlyByteBuf buffer) {
            return new Neighbour(buffer.readEnum(Direction.class), buffer.readUtf(), buffer.readEnum(Role.class), buffer.readBoolean(),
                buffer.readVarLong(), buffer.readVarLong(), buffer.readBoolean(), buffer.readBoolean(), buffer.readDouble(), buffer.readDouble());
        }
    }

    /**
     * @return what's there for a converter that is gone
     */
    public static ConverterStats absent(BlockPos pos) {
        return new ConverterStats(pos, false, new BridgeStats.Converter(Direction.DOWN, BridgeStats.Kind.ENERGY_CONSUMER, -1, 0, -1, -1, -1),
            0, 0, 0, false, null, List.of());
    }

    /**
     * @return what a converter is doing now
     */
    public static ConverterStats of(ServerLevel level, ConverterBlockEntity converter) {
        EnergyBridgeBlockEntity bridgeEntity = converter.getEnergyBridge();
        Direction bridgeSide = null;
        Bridge bridge = null;
        if (bridgeEntity != null) {
            for (Direction side : Direction.values()) {
                if (converter.getBlockPos().relative(side).equals(bridgeEntity.getBlockPos())) {
                    bridgeSide = side;
                }
            }
            bridge = new Bridge(bridgeEntity.getBlockPos(), bridgeEntity.getStoredEnergy(), bridgeEntity.getStoredEnergyMax(),
                bridgeEntity.getInputRate(), bridgeEntity.getOutputRate());
        }
        BridgeStats.Converter summary = BridgeStats.converter(bridgeSide == null ? Direction.DOWN : bridgeSide.getOpposite(), converter);
        boolean mj = summary.kind().mj();
        double conversion = mj ? EnergyConvertersConfig.mjConversion() : EnergyConvertersConfig.feConversion();
        double room = 0;
        if (bridgeEntity != null) {
            room = summary.kind().producer() ? bridgeEntity.getStoredEnergy() / conversion : bridgeEntity.getInsertableEnergy() / conversion;
        }

        List<Neighbour> neighbours = new ArrayList<>(Direction.values().length);
        for (Direction side : Direction.values()) {
            neighbours.add(neighbour(level, converter, side));
        }
        return new ConverterStats(converter.getBlockPos(), true, summary, Math.min(room, 1e12), conversion,
            100 * (1 - EnergyConvertersConfig.keptOnConversion()), MjSupport.isAvailable(), bridge, neighbours);
    }

    private static Neighbour neighbour(ServerLevel level, ConverterBlockEntity converter, Direction side) {
        BlockPos pos = converter.getBlockPos().relative(side);
        double rate = converter.getRate(side);
        if (!level.isLoaded(pos)) {
            return new Neighbour(side, "", Role.UNLOADED, false, 0, 0, false, false, 0, rate);
        }
        BlockState state = level.getBlockState(pos);
        String block = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        if (state.isAir()) {
            return new Neighbour(side, block, Role.AIR, false, 0, 0, false, false, 0, rate);
        }
        var blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof EnergyBridgeBlockEntity) {
            return new Neighbour(side, block, Role.BRIDGE, false, 0, 0, false, false, 0, rate);
        }
        if (blockEntity instanceof ConverterBlockEntity) {
            return new Neighbour(side, block, Role.CONVERTER, false, 0, 0, false, false, 0, rate);
        }
        EnergyHandler energy = level.getCapability(Capabilities.Energy.BLOCK, pos, side.getOpposite());
        MjSupport.MjNeighbour mj = MjSupport.describe(level, pos, side.getOpposite());
        return new Neighbour(side, block, Role.OTHER, energy != null, energy == null ? 0 : energy.getAmountAsLong(),
            energy == null ? 0 : energy.getCapacityAsLong(), mj != null && mj.receiver(), mj != null && mj.connector(),
            mj == null ? 0 : mj.requested(), rate);
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeBoolean(this.present);
        BridgeStats.writeConverter(buffer, this.converter);
        buffer.writeDouble(this.room);
        buffer.writeDouble(this.conversion);
        buffer.writeDouble(this.conversionLoss);
        buffer.writeBoolean(this.buildcraft);
        buffer.writeBoolean(this.bridge != null);
        if (this.bridge != null) {
            buffer.writeBlockPos(this.bridge.pos());
            buffer.writeDouble(this.bridge.stored());
            buffer.writeDouble(this.bridge.capacity());
            buffer.writeDouble(this.bridge.inputRate());
            buffer.writeDouble(this.bridge.outputRate());
        }
        buffer.writeVarInt(this.neighbours.size());
        for (Neighbour neighbour : this.neighbours) {
            neighbour.write(buffer);
        }
    }

    private static ConverterStats read(FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        boolean present = buffer.readBoolean();
        BridgeStats.Converter converter = BridgeStats.readConverter(buffer);
        double room = buffer.readDouble();
        double conversion = buffer.readDouble();
        double conversionLoss = buffer.readDouble();
        boolean buildcraft = buffer.readBoolean();
        Bridge bridge = buffer.readBoolean()
            ? new Bridge(buffer.readBlockPos(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble())
            : null;
        int count = Math.min(buffer.readVarInt(), Direction.values().length);
        List<Neighbour> neighbours = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            neighbours.add(Neighbour.read(buffer));
        }
        return new ConverterStats(pos, present, converter, room, conversion, conversionLoss, buildcraft, bridge, neighbours);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
