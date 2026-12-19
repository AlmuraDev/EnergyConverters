package net.xalcon.energyconverters.common.blocks;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;
import net.xalcon.energyconverters.EnergyConverters;
import net.xalcon.energyconverters.common.EnergyConvertersConfig;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * A converter's item. The tiered converters are named by the tier in their block state (1.12 ItemBlockEnumMeta) and tell how much they
 * move at a time; others can show a hint (1.12's info tooltips).
 */
public class ConverterBlockItem extends BlockItem {
    private final @Nullable String hint;

    public ConverterBlockItem(Block block, Properties properties, @Nullable String hint) {
        super(block, properties);
        this.hint = hint;
    }

    private @Nullable EnergyTier tier(ItemStack stack) {
        if (!(this.getBlock() instanceof TieredConverterBlock)) {
            return null;
        }
        EnergyTier tier = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(TieredConverterBlock.TIER);
        return tier == null ? EnergyTier.LV : tier;
    }

    @Override
    public Component getName(ItemStack stack) {
        EnergyTier tier = this.tier(stack);
        return tier == null ? super.getName(stack) : Component.translatable(this.getDescriptionId() + "." + tier.getSerializedName());
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, builder, flag);
        EnergyTier tier = this.tier(stack);
        if (tier != null) {
            builder.accept(Component.translatable(EnergyConverters.MOD_ID + ".transfer_rate", tier.transferRate()).withStyle(ChatFormatting.GRAY));
        }
        if (this.hint != null && EnergyConvertersConfig.showInfoTooltips()) {
            builder.accept(Component.translatable(this.hint).withStyle(ChatFormatting.GREEN));
        }
    }
}
