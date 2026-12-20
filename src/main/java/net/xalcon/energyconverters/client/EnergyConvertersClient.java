package net.xalcon.energyconverters.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.xalcon.energyconverters.EnergyConverters;
import net.xalcon.energyconverters.common.network.BridgeStats;
import net.xalcon.energyconverters.common.network.ConverterStats;
import net.xalcon.energyconverters.common.network.ModNetwork;
import org.inspirenxe.strata.api.Strata;

/**
 * The client side: the energy bridge's and converters' screens, on Strata. Nothing outside this package refers to client classes, so the
 * dedicated server never loads them.
 */
@Mod(value = EnergyConverters.MOD_ID, dist = Dist.CLIENT)
public final class EnergyConvertersClient {
    public EnergyConvertersClient(IEventBus modBus) {
        modBus.addListener(EnergyConvertersClient::registerPayloadHandlers);
    }

    private static void registerPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(ModNetwork.OpenBridgeScreen.TYPE,
            (message, context) -> Strata.screens().open(new BridgeScreen(message.pos()), ScreenTexts.theme()));
        event.register(BridgeStats.TYPE, (message, context) -> BridgeScreen.receive(message));
        event.register(ModNetwork.OpenConverterScreen.TYPE,
            (message, context) -> Strata.screens().open(new ConverterScreen(message.pos()), ScreenTexts.theme()));
        event.register(ConverterStats.TYPE, (message, context) -> ConverterScreen.receive(message));
    }
}
