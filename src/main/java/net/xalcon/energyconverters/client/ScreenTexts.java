package net.xalcon.energyconverters.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.neoforged.fml.ModList;
import net.xalcon.energyconverters.common.blocks.EnergyTier;
import net.xalcon.energyconverters.common.network.BridgeStats;
import org.inspirenxe.strata.api.component.Component;
import org.inspirenxe.strata.api.control.attribute.popup.Closable;
import org.inspirenxe.strata.api.control.window.Window;
import org.inspirenxe.strata.api.layout.HorizontalAlignment;
import org.inspirenxe.strata.api.layout.VerticalAlignment;
import org.inspirenxe.strata.api.theme.ThemeId;
import org.inspirenxe.strata.api.theme.ThemeRef;

import java.util.Locale;

/**
 * What the bridge's and converters' screens share: their theme, colors, numbers and the words for what a converter is doing.
 */
final class ScreenTexts {
    static final int WHITE = 0xFFFFFFFF, GRAY = 0xFFAAAAAA, GREEN = 0xFF55FF55, YELLOW = 0xFFFFFF55, RED = 0xFFFF5555, AQUA = 0xFF55FFFF;
    static final long UPDATE_MILLIS = 500L;

    private static final ThemeRef ALMURA = ThemeRef.of(ThemeId.of("almura", "in_game"));

    private ScreenTexts() {
    }

    /**
     * @return Almura's in-game windows' theme when Almura is installed, so the screens look like the rest of the modpack; Strata's otherwise
     */
    static ThemeRef theme() {
        return ModList.get().isLoaded("almura") ? ALMURA : ThemeRef.platform();
    }

    static String tr(String key, Object... args) {
        return I18n.get("gui.energyconverters." + key, args);
    }

    static String number(double value) {
        return String.format(Locale.ROOT, value >= 100 || value == Math.rint(value) ? "%,.0f" : "%,.1f", value);
    }

    static <T extends Component<T>> T stretched(T component) {
        return component.setAlignment(HorizontalAlignment.STRETCH, VerticalAlignment.TOP);
    }

    static void closeScreen() {
        Minecraft.getInstance().gui.screen().onClose();
    }

    /**
     * Makes a window's close button close the screen, not only the window.
     */
    static Window closesScreen(Window window) {
        window.onEvent(Closable.CLOSE, event -> {
            if (event.target() != window) {
                return;
            }
            event.cancel();
            closeScreen();
        });
        return window;
    }

    static String side(net.minecraft.core.Direction side) {
        return tr("side." + side.getSerializedName());
    }

    /**
     * @return a block's name from its id, or the id when it isn't known here
     */
    static String blockName(String id) {
        Identifier identifier = Identifier.tryParse(id);
        if (identifier == null) {
            return id;
        }
        return BuiltInRegistries.BLOCK.getOptional(identifier).map(block -> block.getName().getString()).orElse(id);
    }

    /**
     * @return a converter's name, with its tier
     */
    static String name(BridgeStats.Converter converter) {
        return switch (converter.kind()) {
            case ENERGY_CONSUMER -> I18n.get("block.energyconverters.energy_consumer_eu." + tier(converter));
            case ENERGY_PRODUCER -> I18n.get("block.energyconverters.energy_producer_eu." + tier(converter));
            case MJ_CONSUMER -> I18n.get("block.energyconverters.energy_consumer_mj");
            case MJ_PRODUCER -> I18n.get("block.energyconverters.energy_producer_mj");
        };
    }

    private static String tier(BridgeStats.Converter converter) {
        int tier = converter.tier();
        return EnergyTier.values()[tier < 0 || tier >= EnergyTier.values().length ? 0 : tier].getSerializedName();
    }

    record Status(String text, int color) {
    }

    /**
     * What a converter does, or why it does nothing.
     *
     * @param bridge whether it has a bridge next to it
     */
    static Status status(BridgeStats.Converter converter, boolean bridge, double stored, double capacity, boolean buildcraft) {
        String unit = converter.kind().unit();
        if (converter.kind().mj() && !buildcraft) {
            return new Status(tr("bridge.no_buildcraft"), RED);
        }
        if (!bridge) {
            return new Status(tr("converter.no_bridge"), RED);
        }
        boolean full = stored >= capacity - 1e-6;
        boolean empty = stored < 1e-6;
        String rate = number(converter.rate());
        String max = converter.maxRate() < 0 ? "" : tr("bridge.at_most", number(converter.maxRate()), unit);
        if (!converter.kind().producer()) {
            if (converter.rate() > 0) {
                return new Status(tr("bridge.taking", rate, unit) + max, GREEN);
            }
            if (full) {
                return new Status(tr("bridge.idle_full"), YELLOW);
            }
            return new Status(converter.kind().mj() ? tr("bridge.idle_no_mj_source") : tr("bridge.idle_no_source"), YELLOW);
        }
        int targets = converter.targets();
        String requested = converter.requested() < 0 ? "" : tr("bridge.requested", number(converter.requested()), unit);
        if (converter.rate() > 0) {
            return new Status(tr("bridge.giving", rate, unit, Math.max(targets, 0)) + max + requested, GREEN);
        }
        if (empty) {
            return new Status(tr("bridge.idle_empty"), YELLOW);
        }
        if (targets == 0) {
            return new Status(converter.kind().mj() ? tr("bridge.idle_no_mj_receiver") : tr("bridge.idle_no_receiver"), RED);
        }
        if (converter.kind().mj() && converter.requested() <= 0) {
            return new Status(tr("bridge.idle_mj_nothing_requested", targets), YELLOW);
        }
        return new Status(tr("bridge.idle_not_taken", Math.max(targets, 0)), YELLOW);
    }
}
