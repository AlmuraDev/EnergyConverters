package net.xalcon.energyconverters.common.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.xalcon.energyconverters.EnergyConverters;
import net.xalcon.energyconverters.common.blocks.EnergyTier;
import net.xalcon.energyconverters.common.energy.mj.MjSupport;

/**
 * The Energy Converters tab (1.12 energy_converters): the bridge, the EU converters in each tier and, with BuildCraft, the MJ converters.
 */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> REGISTER = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, EnergyConverters.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = REGISTER.register("energy_converters", () -> CreativeModeTab.builder()
        .icon(() -> new ItemStack(ModItems.ENERGY_BRIDGE.get()))
        .title(Component.translatable("itemGroup.energy_converters"))
        .displayItems((parameters, output) -> {
            output.accept(ModItems.ENERGY_BRIDGE.get());
            for (EnergyTier tier : EnergyTier.values()) {
                output.accept(ModBlocks.ENERGY_PRODUCER_EU.get().stack(tier));
            }
            for (EnergyTier tier : EnergyTier.values()) {
                output.accept(ModBlocks.ENERGY_CONSUMER_EU.get().stack(tier));
            }
            if (MjSupport.isAvailable()) {
                output.accept(ModItems.ENERGY_PRODUCER_MJ.get());
                output.accept(ModItems.ENERGY_CONSUMER_MJ.get());
            }
        })
        .build());

    private ModCreativeTabs() {
    }
}
