package net.xalcon.energyconverters.common.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.xalcon.energyconverters.EnergyConverters;
import net.xalcon.energyconverters.common.tiles.ConverterBlockEntity;
import net.xalcon.energyconverters.common.tiles.EnergyBridgeBlockEntity;

/**
 * The energy bridge's and converters' screens' messages. The client handles the screens' openings and stats itself (see the client
 * package), so nothing here refers to client classes.
 */
public final class ModNetwork {
    /** How far a player may be from the bridge they watch, squared. */
    private static final double REACH_SQUARED = 16 * 16;

    private ModNetwork() {
    }

    /**
     * Shows the screen of the bridge a player clicked.
     */
    public record OpenBridgeScreen(BlockPos pos) implements CustomPacketPayload {
        public static final Type<OpenBridgeScreen> TYPE = new Type<>(EnergyConverters.id("open_bridge_screen"));
        public static final StreamCodec<ByteBuf, OpenBridgeScreen> STREAM_CODEC = BlockPos.STREAM_CODEC.map(OpenBridgeScreen::new,
            OpenBridgeScreen::pos);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * Asks what a bridge is doing; the server answers with {@link BridgeStats}. The screen asks twice a second while it is open.
     */
    public record RequestBridgeStats(BlockPos pos) implements CustomPacketPayload {
        public static final Type<RequestBridgeStats> TYPE = new Type<>(EnergyConverters.id("request_bridge_stats"));
        public static final StreamCodec<ByteBuf, RequestBridgeStats> STREAM_CODEC = BlockPos.STREAM_CODEC.map(RequestBridgeStats::new,
            RequestBridgeStats::pos);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * Shows the screen of the converter a player clicked.
     */
    public record OpenConverterScreen(BlockPos pos) implements CustomPacketPayload {
        public static final Type<OpenConverterScreen> TYPE = new Type<>(EnergyConverters.id("open_converter_screen"));
        public static final StreamCodec<ByteBuf, OpenConverterScreen> STREAM_CODEC = BlockPos.STREAM_CODEC.map(OpenConverterScreen::new,
            OpenConverterScreen::pos);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * Asks what a converter is doing; the server answers with {@link ConverterStats}. The screen asks twice a second while it is open.
     */
    public record RequestConverterStats(BlockPos pos) implements CustomPacketPayload {
        public static final Type<RequestConverterStats> TYPE = new Type<>(EnergyConverters.id("request_converter_stats"));
        public static final StreamCodec<ByteBuf, RequestConverterStats> STREAM_CODEC = BlockPos.STREAM_CODEC.map(RequestConverterStats::new,
            RequestConverterStats::pos);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(RequestBridgeStats.TYPE, RequestBridgeStats.STREAM_CODEC, ModNetwork::onRequestStats);
        registrar.playToServer(RequestConverterStats.TYPE, RequestConverterStats.STREAM_CODEC, ModNetwork::onRequestConverterStats);
        // Handled by the client (EnergyConvertersClient)
        registrar.playToClient(OpenBridgeScreen.TYPE, OpenBridgeScreen.STREAM_CODEC);
        registrar.playToClient(BridgeStats.TYPE, BridgeStats.STREAM_CODEC);
        registrar.playToClient(OpenConverterScreen.TYPE, OpenConverterScreen.STREAM_CODEC);
        registrar.playToClient(ConverterStats.TYPE, ConverterStats.STREAM_CODEC);
    }

    private static void onRequestConverterStats(RequestConverterStats message, IPayloadContext context) {
        Player player = context.player();
        BlockPos pos = message.pos();
        if (player.level() instanceof ServerLevel level && player.distanceToSqr(Vec3.atCenterOf(pos)) <= REACH_SQUARED && level.isLoaded(pos)
            && level.getBlockEntity(pos) instanceof ConverterBlockEntity converter) {
            context.reply(ConverterStats.of(level, converter));
        } else {
            context.reply(ConverterStats.absent(pos));
        }
    }

    private static void onRequestStats(RequestBridgeStats message, IPayloadContext context) {
        Player player = context.player();
        Level level = player.level();
        BlockPos pos = message.pos();
        if (player.distanceToSqr(Vec3.atCenterOf(pos)) <= REACH_SQUARED && level.isLoaded(pos)
            && level.getBlockEntity(pos) instanceof EnergyBridgeBlockEntity bridge) {
            context.reply(BridgeStats.of(level, bridge));
        } else {
            context.reply(BridgeStats.absent(pos));
        }
    }
}
