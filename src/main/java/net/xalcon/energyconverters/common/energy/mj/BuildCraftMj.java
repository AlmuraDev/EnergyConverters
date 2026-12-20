package net.xalcon.energyconverters.common.energy.mj;

import buildcraft.api.core.ICapabilityProvider;
import buildcraft.api.mj.IMjConnector;
import buildcraft.api.mj.IMjPassiveProvider;
import buildcraft.api.mj.IMjReceiver;
import buildcraft.api.mj.MjAPI;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.xalcon.energyconverters.common.EnergyConvertersConfig;
import net.xalcon.energyconverters.common.init.ModBlockEntities;
import net.xalcon.energyconverters.common.tiles.EnergyBridgeBlockEntity;
import net.xalcon.energyconverters.common.tiles.MjConverterBlockEntity;
import net.xalcon.energyconverters.common.tiles.MjProducerBlockEntity;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The MJ converters' BuildCraft side (1.12 BuildcraftConsumptionHandler and BuildcraftProductionHandler). Only {@link MjSupport} calls in
 * here, and only with BuildCraft installed.
 * <p>
 * A consumer is an MJ receiver: engines and kinesis pipes give it power. A producer is an MJ connector, so kinesis pipes connect to it, and
 * pushes power into the receivers around it each tick (BuildCraft's wooden kinesis pipe takes power that way); it is also a passive
 * provider for whatever pulls MJ. 1 MJ is {@link EnergyConvertersConfig#mjConversion()} of the bridge's energy.
 */
final class BuildCraftMj {
    private BuildCraftMj() {
    }

    static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(MjAPI.CAP_CONNECTOR, ModBlockEntities.ENERGY_CONSUMER_MJ.get(), BuildCraftMj::receiver);
        event.registerBlockEntity(MjAPI.CAP_RECEIVER, ModBlockEntities.ENERGY_CONSUMER_MJ.get(), BuildCraftMj::receiver);
        event.registerBlockEntity(MjAPI.CAP_CONNECTOR, ModBlockEntities.ENERGY_PRODUCER_MJ.get(), BuildCraftMj::provider);
        event.registerBlockEntity(MjAPI.CAP_PASSIVE_PROVIDER, ModBlockEntities.ENERGY_PRODUCER_MJ.get(), BuildCraftMj::provider);
    }

    static Receiver receiver(MjConverterBlockEntity converter) {
        return receiver(converter, null);
    }

    /**
     * @return an MJ consumer's receiver for a side (null for none)
     */
    static Receiver receiver(MjConverterBlockEntity converter, @Nullable Direction side) {
        if (converter.getMjHandler(side) instanceof Receiver receiver) {
            return receiver;
        }
        Receiver receiver = new Receiver(converter, side);
        converter.setMjHandler(side, receiver);
        return receiver;
    }

    static Provider provider(MjConverterBlockEntity converter) {
        return provider(converter, null);
    }

    /**
     * @return an MJ producer's provider for a side (null for none)
     */
    static Provider provider(MjConverterBlockEntity converter, @Nullable Direction side) {
        if (converter.getMjHandler(side) instanceof Provider provider) {
            return provider;
        }
        Provider provider = new Provider(converter, side);
        converter.setMjHandler(side, provider);
        return provider;
    }

    private static double ratio() {
        return EnergyConvertersConfig.mjConversion();
    }

    /**
     * @return the bridge's energy as micro-MJ
     */
    private static long availableMicroMj(EnergyBridgeBlockEntity bridge) {
        return (long) Math.floor(bridge.getStoredEnergy() / ratio() * MjAPI.MJ);
    }

    /**
     * Takes energy worth so many micro-MJ from the bridge.
     */
    private static void take(EnergyBridgeBlockEntity bridge, long microMj, boolean simulate) {
        if (microMj > 0) {
            bridge.takeEnergy(microMj / (double) MjAPI.MJ * ratio(), simulate);
        }
    }

    /**
     * Gives the bridge's energy to the MJ receivers around a producer.
     */
    static void pushPower(ServerLevel level, MjProducerBlockEntity producer) {
        List<IMjReceiver> receivers = new ArrayList<>(Direction.values().length);
        List<Direction> sides = new ArrayList<>(Direction.values().length);
        long requested = 0;
        for (Direction direction : Direction.values()) {
            BlockPos pos = producer.getBlockPos().relative(direction);
            if (level.isLoaded(pos)) {
                IMjReceiver receiver = findReceiver(level, pos, direction.getOpposite());
                // Never into another converter, so energy doesn't loop around
                if (receiver != null && !(receiver instanceof Receiver)) {
                    receivers.add(receiver);
                    sides.add(direction);
                    if (receiver.canReceive()) {
                        requested += Math.max(0, receiver.getPowerRequested());
                    }
                }
            }
        }
        producer.recordTargets(receivers.size(), requested / (double) MjAPI.MJ);
        EnergyBridgeBlockEntity bridge = producer.getEnergyBridge();
        if (bridge != null && bridge.getStoredEnergy() > 0) {
            pushPower(producer, bridge, receivers, sides);
        }
    }

    /**
     * @return how much MJ an MJ consumer asks BuildCraft for at most (what still fits in its bridge)
     */
    static double requestedBy(MjConverterBlockEntity consumer) {
        return receiver(consumer).getPowerRequested() / (double) MjAPI.MJ;
    }

    /**
     * The MJ receiver of a block, on a side. BuildCraft 26.3's own blocks (kinesis pipes, machines) don't offer their MJ capabilities
     * through NeoForge (only BuildCraft's ICapabilityProvider, which BuildCraft asks itself), so they are asked directly.
     */
    static @Nullable IMjReceiver findReceiver(ServerLevel level, BlockPos pos, Direction side) {
        IMjReceiver receiver = level.getCapability(MjAPI.CAP_RECEIVER, pos, side);
        if (receiver == null && level.getBlockEntity(pos) instanceof ICapabilityProvider provider) {
            receiver = provider.getCapability(MjAPI.CAP_RECEIVER, side);
        }
        return receiver;
    }

    /**
     * @return what a block offers MJ on a side (asked the way {@link #findReceiver} does)
     */
    static MjSupport.MjNeighbour describe(ServerLevel level, BlockPos pos, Direction side) {
        IMjReceiver receiver = findReceiver(level, pos, side);
        IMjConnector connector = level.getCapability(MjAPI.CAP_CONNECTOR, pos, side);
        IMjPassiveProvider provider = level.getCapability(MjAPI.CAP_PASSIVE_PROVIDER, pos, side);
        if (level.getBlockEntity(pos) instanceof ICapabilityProvider capabilities) {
            if (connector == null) {
                connector = capabilities.getCapability(MjAPI.CAP_CONNECTOR, side);
            }
            if (provider == null) {
                provider = capabilities.getCapability(MjAPI.CAP_PASSIVE_PROVIDER, side);
            }
        }
        double requested = receiver != null && receiver.canReceive() ? Math.max(0, receiver.getPowerRequested()) / (double) MjAPI.MJ : 0;
        return new MjSupport.MjNeighbour(receiver != null, connector != null || receiver != null, provider != null, requested);
    }

    /**
     * Gives the bridge's energy to MJ receivers, as much as each asks for.
     *
     * @return how many micro-MJ were given
     */
    static long pushPower(MjConverterBlockEntity producer, EnergyBridgeBlockEntity bridge, List<IMjReceiver> receivers) {
        return pushPower(producer, bridge, receivers, java.util.Collections.nCopies(receivers.size(), null));
    }

    /**
     * Gives the bridge's energy to MJ receivers, each on a side of the producer (null for none), as much as each asks for.
     *
     * @return how many micro-MJ were given
     */
    static long pushPower(MjConverterBlockEntity producer, EnergyBridgeBlockEntity bridge, List<IMjReceiver> receivers,
        List<@Nullable Direction> sides) {
        long given = 0;
        for (int i = 0; i < receivers.size(); i++) {
            IMjReceiver receiver = receivers.get(i);
            // Never into another converter, so energy doesn't loop around
            if (receiver instanceof Receiver || !receiver.canReceive()) {
                continue;
            }
            long requested = receiver.getPowerRequested();
            if (requested <= 0) {
                continue;
            }
            long offered = Math.min(requested, availableMicroMj(bridge));
            if (offered <= 0) {
                break;
            }
            long excess = receiver.receivePower(offered, false);
            long used = Math.max(0, Math.min(offered, offered - excess));
            take(bridge, used, false);
            producer.recordMoved(used / (double) MjAPI.MJ, sides.get(i), null);
            given += used;
        }
        return given;
    }

    /**
     * An MJ consumer's receiver: takes what fits into the bridge.
     */
    record Receiver(MjConverterBlockEntity converter, @Nullable Direction side) implements IMjReceiver {
        @Override
        public long getPowerRequested() {
            EnergyBridgeBlockEntity bridge = this.converter.getEnergyBridge();
            if (bridge == null) {
                return 0;
            }
            // Capped, for a bridge that takes anything (all of it lost on conversion)
            return (long) Math.floor(Math.min(bridge.getInsertableEnergy() / ratio(), 1_000_000_000d) * MjAPI.MJ);
        }

        @Override
        public long receivePower(long microJoules, boolean simulate) {
            EnergyBridgeBlockEntity bridge = this.converter.getEnergyBridge();
            if (bridge == null || microJoules <= 0) {
                return microJoules;
            }
            double ratio = ratio();
            double used = bridge.addEnergy(microJoules / (double) MjAPI.MJ * ratio, simulate);
            long usedMicroMj = Math.max(0, Math.min(microJoules, (long) Math.ceil(used / ratio * MjAPI.MJ - 1e-6)));
            if (!simulate) {
                this.converter.recordMoved(usedMicroMj / (double) MjAPI.MJ, this.side, null);
            }
            return microJoules - usedMicroMj;
        }

        @Override
        public boolean canConnect(IMjConnector other) {
            return true;
        }
    }

    /**
     * An MJ producer's side for BuildCraft: connects to kinesis pipes, and gives the bridge's energy to whatever pulls it.
     */
    record Provider(MjConverterBlockEntity converter, @Nullable Direction side) implements IMjPassiveProvider {
        @Override
        public long extractPower(long min, long max, boolean simulate) {
            EnergyBridgeBlockEntity bridge = this.converter.getEnergyBridge();
            if (bridge == null || max <= 0) {
                return 0;
            }
            long available = availableMicroMj(bridge);
            if (available <= 0 || available < min) {
                return 0;
            }
            long taken = Math.min(max, available);
            take(bridge, taken, simulate);
            if (!simulate) {
                this.converter.recordMoved(taken / (double) MjAPI.MJ, this.side, null);
            }
            return taken;
        }

        @Override
        public boolean canConnect(IMjConnector other) {
            return true;
        }
    }
}
