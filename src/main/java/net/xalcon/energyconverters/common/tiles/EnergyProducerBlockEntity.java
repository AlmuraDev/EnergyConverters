package net.xalcon.energyconverters.common.tiles;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.xalcon.energyconverters.common.EnergyConvertersConfig;
import net.xalcon.energyconverters.common.energy.ConverterEnergyHandler;
import net.xalcon.energyconverters.common.init.ModBlockEntities;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * An EU producer (1.12 TileEntityProducerEu and TileEntityProducerFe): gives the bridge's energy out as NeoForge's energy. Each tick it
 * pushes up to its tier's rate into the blocks around it that take energy (machines, Tech Reborn's cables), and cables can also pull from
 * it. It doesn't feed other converters, so a producer next to a consumer doesn't loop energy around.
 */
public class EnergyProducerBlockEntity extends ConverterBlockEntity {
    // One for each side (and one for no side), so what goes through each side can be told apart
    private final ConverterEnergyHandler[] energyHandlers = new ConverterEnergyHandler[SIDES + 1];
    private @Nullable List<BlockCapabilityCache<EnergyHandler, @Nullable Direction>> targets;

    public EnergyProducerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENERGY_PRODUCER_EU.get(), pos, state);
    }

    public EnergyHandler getEnergyHandler() {
        return this.getEnergyHandler(null);
    }

    /**
     * @return the energy handler for a side (null for none)
     */
    public EnergyHandler getEnergyHandler(@Nullable Direction side) {
        int index = sideIndex(side);
        ConverterEnergyHandler handler = this.energyHandlers[index];
        if (handler == null) {
            handler = new ConverterEnergyHandler(this, true, side);
            this.energyHandlers[index] = handler;
        }
        return handler;
    }

    @Override
    public void serverTick(ServerLevel level) {
        if (this.targets == null) {
            List<BlockCapabilityCache<EnergyHandler, @Nullable Direction>> targets = new ArrayList<>(Direction.values().length);
            for (Direction direction : Direction.values()) {
                targets.add(BlockCapabilityCache.create(Capabilities.Energy.BLOCK, level, this.worldPosition.relative(direction),
                    direction.getOpposite()));
            }
            this.targets = targets;
        }
        List<Target> handlers = new ArrayList<>(this.targets.size());
        for (int i = 0; i < this.targets.size(); i++) {
            EnergyHandler handler = this.targets.get(i).getCapability();
            // Not into other converters, so energy doesn't loop around
            if (handler != null && !(handler instanceof ConverterEnergyHandler)) {
                handlers.add(new Target(Direction.values()[i], handler));
            }
        }
        // NeoForge's energy doesn't say how much a block wants
        this.recordTargets(handlers.size(), -1);
        EnergyBridgeBlockEntity bridge = this.getEnergyBridge();
        if (bridge != null && bridge.getStoredEnergy() > 0) {
            this.push(bridge, handlers);
        }
    }

    /**
     * A block next to the producer that takes energy, and the side of the producer it is on.
     */
    record Target(@Nullable Direction side, EnergyHandler handler) {
    }

    /**
     * Gives the bridge's energy to the handlers, up to this producer's rate in all.
     *
     * @return how much energy (FE) was given
     */
    int pushEnergy(EnergyBridgeBlockEntity bridge, Iterable<EnergyHandler> handlers) {
        List<Target> targets = new ArrayList<>();
        handlers.forEach(handler -> targets.add(new Target(null, handler)));
        return this.push(bridge, targets);
    }

    private int push(EnergyBridgeBlockEntity bridge, List<Target> targets) {
        double ratio = EnergyConvertersConfig.feConversion();
        int rate = ConverterEnergyHandler.tier(this.getBlockState()).transferRate();
        int budget = rate;
        for (Target target : targets) {
            EnergyHandler handler = target.handler();
            if (handler instanceof ConverterEnergyHandler) {
                continue;
            }
            int offered = (int) Math.min(budget, Math.floor(bridge.getStoredEnergy() / ratio));
            if (offered <= 0) {
                break;
            }
            try (Transaction transaction = Transaction.openRoot()) {
                int given = handler.insert(offered, transaction);
                if (given > 0) {
                    bridge.takeEnergy(given * ratio, transaction);
                    this.recordMoved(given, target.side(), transaction);
                    transaction.commit();
                    budget -= given;
                }
            }
        }
        return rate - budget;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        this.targets = null;
    }
}
