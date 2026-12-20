package net.xalcon.energyconverters.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.xalcon.energyconverters.common.tiles.ConverterBlockEntity;

import java.util.function.Supplier;

/**
 * The EU converters (1.12 energy_consumer_eu and energy_producer_eu): NeoForge energy, so Tech Reborn's machines and cables, at the rate
 * of their {@link #TIER} (the 1.12 tier property, the item keeping it in its block state).
 */
public class TieredConverterBlock extends ConverterBlock {
    public static final EnumProperty<EnergyTier> TIER = EnumProperty.create("tier", EnergyTier.class);

    public TieredConverterBlock(Properties properties, Supplier<? extends BlockEntityType<? extends ConverterBlockEntity>> blockEntityType,
        boolean producer) {
        super(properties, blockEntityType, producer);
        this.registerDefaultState(this.stateDefinition.any().setValue(TIER, EnergyTier.LV));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TIER);
    }

    /**
     * @return this block's item in a tier
     */
    public ItemStack stack(EnergyTier tier) {
        ItemStack stack = new ItemStack(this);
        stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(TIER, tier));
        return stack;
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return this.stack(state.getValue(TIER));
    }
}
