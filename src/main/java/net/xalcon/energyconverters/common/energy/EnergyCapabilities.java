package net.xalcon.energyconverters.common.energy;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.xalcon.energyconverters.common.energy.mj.MjSupport;
import net.xalcon.energyconverters.common.init.ModBlockEntities;

/**
 * The converters' capabilities: NeoForge's energy for the EU converters, on every side, and BuildCraft's MJ for the MJ converters when
 * BuildCraft is installed. The bridge itself has none, as in 1.12.
 */
public final class EnergyCapabilities {
    private EnergyCapabilities() {
    }

    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.ENERGY_CONSUMER_EU.get(),
            (converter, side) -> converter.getEnergyHandler(side));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.ENERGY_PRODUCER_EU.get(),
            (converter, side) -> converter.getEnergyHandler(side));
        MjSupport.registerCapabilities(event);
    }
}
