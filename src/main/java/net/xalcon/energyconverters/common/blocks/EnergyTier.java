package net.xalcon.energyconverters.common.blocks;

import net.minecraft.util.StringRepresentable;

/**
 * The EU converters' tiers, with the 1.12 names (1.12 EnumTypeVoltage; metadata 0 to 4). On 26.3 a tier is how much energy a converter
 * moves at a time, at Tech Reborn's voltages (the same as IC2's were): 32, 128, 512, 2048 and 8192 a tick.
 */
public enum EnergyTier implements StringRepresentable {
    LV("lv", 32),
    MV("mv", 128),
    HV("hv", 512),
    EV("ev", 2048),
    IV("iv", 8192);

    private final String name;
    private final int transferRate;

    EnergyTier(String name, int transferRate) {
        this.name = name;
        this.transferRate = transferRate;
    }

    /**
     * @return the most energy (FE) the converter takes in or gives out at a time
     */
    public int transferRate() {
        return this.transferRate;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
