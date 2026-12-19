package net.xalcon.energyconverters.common.energy.mj;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.xalcon.energyconverters.EnergyConverters;
import net.xalcon.energyconverters.common.tiles.MjConsumerBlockEntity;
import net.xalcon.energyconverters.common.tiles.MjProducerBlockEntity;
import org.jspecify.annotations.Nullable;

/**
 * BuildCraft's MJ, when BuildCraft is installed. This class never touches BuildCraft's classes itself: only {@link BuildCraftMj} does, and
 * it is only reached once BuildCraft is known to be there, so the mod loads without BuildCraft. MJ converters then do nothing.
 */
public final class MjSupport {
    private static final String BUILDCRAFT = "buildcraftcore";
    private static volatile Boolean available;

    private MjSupport() {
    }

    /**
     * @return whether BuildCraft is installed and its MJ API usable
     */
    public static boolean isAvailable() {
        Boolean known = available;
        if (known == null) {
            known = ModList.get() != null && ModList.get().isLoaded(BUILDCRAFT);
            available = known;
        }
        return known;
    }

    /**
     * Gives the MJ converters BuildCraft's capabilities.
     */
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        if (!isAvailable()) {
            return;
        }
        try {
            BuildCraftMj.registerCapabilities(event);
            EnergyConverters.LOGGER.info("MJ converters hooked into BuildCraft's MJ");
        } catch (LinkageError e) {
            available = false;
            EnergyConverters.LOGGER.warn("Couldn't hook the MJ converters into BuildCraft's MJ; they won't move power", e);
        }
    }

    /**
     * @return how much MJ an MJ consumer asks BuildCraft for at most, or -1 without BuildCraft
     */
    public static double requestedBy(MjConsumerBlockEntity consumer) {
        return isAvailable() ? BuildCraftMj.requestedBy(consumer) : -1;
    }

    /**
     * What a block offers BuildCraft's MJ on a side: whether it takes MJ (and how much it asks for), connects to MJ, or gives MJ.
     *
     * @param requested what a receiver asks for a tick, in MJ (0 for others)
     */
    public record MjNeighbour(boolean receiver, boolean connector, boolean provider, double requested) {
    }

    /**
     * @return what a block offers MJ on a side, or null without BuildCraft
     */
    public static @Nullable MjNeighbour describe(ServerLevel level, BlockPos pos, Direction side) {
        return isAvailable() ? BuildCraftMj.describe(level, pos, side) : null;
    }

    public static void tickProducer(ServerLevel level, MjProducerBlockEntity producer) {
        if (isAvailable()) {
            BuildCraftMj.pushPower(level, producer);
        }
    }
}
