package net.xalcon.energyconverters;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.xalcon.energyconverters.common.EnergyConvertersConfig;
import net.xalcon.energyconverters.common.energy.EnergyCapabilities;
import net.xalcon.energyconverters.common.init.ModBlockEntities;
import net.xalcon.energyconverters.common.init.ModBlocks;
import net.xalcon.energyconverters.common.init.ModCreativeTabs;
import net.xalcon.energyconverters.common.init.ModItems;
import net.xalcon.energyconverters.common.network.ModNetwork;
import org.slf4j.Logger;

/**
 * Energy Converters: an energy bridge stores energy, consumers next to it take power in from a power system and producers next to it
 * give it out again. On 26.3 the power systems are NeoForge's energy (Tech Reborn's machines and cables, the 1.12 EU and FE blocks) and,
 * when BuildCraft is installed, BuildCraft's MJ.
 */
@Mod(EnergyConverters.MOD_ID)
public final class EnergyConverters {
    public static final String MOD_ID = "energyconverters";
    public static final Logger LOGGER = LogUtils.getLogger();

    public EnergyConverters(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.LOCAL, EnergyConvertersConfig.SPEC, MOD_ID + ".toml");
        ModBlocks.REGISTER.register(modBus);
        ModItems.REGISTER.register(modBus);
        ModBlockEntities.REGISTER.register(modBus);
        ModCreativeTabs.REGISTER.register(modBus);
        modBus.addListener(EnergyCapabilities::register);
        modBus.addListener(ModNetwork::register);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
