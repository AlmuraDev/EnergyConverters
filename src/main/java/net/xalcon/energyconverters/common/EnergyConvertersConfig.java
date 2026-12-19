package net.xalcon.energyconverters.common;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The mod's settings, in config/energyconverters.toml (read on each side, not synced), with the 1.12 names and defaults where they still
 * apply. 1.12's EU, RF and Tesla factors are gone: Tech Reborn's EU is NeoForge's energy on 26.3, so the EU converters use
 * {@link #feConversion()}.
 */
public final class EnergyConvertersConfig {
    public static final ModConfigSpec SPEC;

    private static final double DEFAULT_BRIDGE_BUFFER = 10000;
    private static final double DEFAULT_FE_CONVERSION = 1.0;
    private static final double DEFAULT_MJ_CONVERSION = 15.0;
    private static final double DEFAULT_CONVERSION_LOSS = 0;
    private static final boolean DEFAULT_SHOW_INFO_TOOLTIPS = true;

    private static final ModConfigSpec.DoubleValue BRIDGE_ENERGY_BUFFER;
    private static final ModConfigSpec.DoubleValue FE_CONVERSION;
    private static final ModConfigSpec.DoubleValue MJ_CONVERSION;
    private static final ModConfigSpec.DoubleValue CONVERSION_LOSS;
    private static final ModConfigSpec.BooleanValue SHOW_INFO_TOOLTIPS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        BRIDGE_ENERGY_BUFFER = builder
            .comment("Maximum amount of energy the bridge can buffer. This needs to be >0 otherwise, the bridge is not able to convert energy")
            .defineInRange("energyBridgeBuffer", DEFAULT_BRIDGE_BUFFER, 0, Double.MAX_VALUE);
        FE_CONVERSION = builder
            .comment("NeoForge energy (FE, Tech Reborn's EU) to Energy Converters internal energy conversion factor. 1 FE is converted into",
                "this amount of Energy Converters Energy. Used by the EU (tiered) converters.")
            .defineInRange("feConversionFactor", DEFAULT_FE_CONVERSION, 0.001, Double.MAX_VALUE);
        MJ_CONVERSION = builder
            .comment("MJ (BuildCraft) to Energy Converters internal energy conversion factor. 1 MJ is converted into this amount of Energy",
                "Converters Energy")
            .defineInRange("mjConversionFactor", DEFAULT_MJ_CONVERSION, 0.001, Double.MAX_VALUE);
        CONVERSION_LOSS = builder
            .comment("Percentage of energy lost on conversion.")
            .defineInRange("conversionLoss", DEFAULT_CONVERSION_LOSS, 0, 100);
        SHOW_INFO_TOOLTIPS = builder
            .comment("Controls if hints should be shown in the tooltip for certain converter blocks. To modpack makers: Do not disable this",
                "without providing alternative hints.")
            .define("showInfoTooltips", DEFAULT_SHOW_INFO_TOOLTIPS);
        SPEC = builder.build();
    }

    private EnergyConvertersConfig() {
    }

    public static double bridgeEnergyBuffer() {
        return SPEC.isLoaded() ? BRIDGE_ENERGY_BUFFER.get() : DEFAULT_BRIDGE_BUFFER;
    }

    public static double feConversion() {
        return SPEC.isLoaded() ? FE_CONVERSION.get() : DEFAULT_FE_CONVERSION;
    }

    public static double mjConversion() {
        return SPEC.isLoaded() ? MJ_CONVERSION.get() : DEFAULT_MJ_CONVERSION;
    }

    /**
     * @return the share of energy kept on conversion, 0 to 1
     */
    public static double keptOnConversion() {
        return 1.0 - (SPEC.isLoaded() ? CONVERSION_LOSS.get() : DEFAULT_CONVERSION_LOSS) / 100d;
    }

    public static boolean showInfoTooltips() {
        return SPEC.isLoaded() ? SHOW_INFO_TOOLTIPS.get() : DEFAULT_SHOW_INFO_TOOLTIPS;
    }
}
