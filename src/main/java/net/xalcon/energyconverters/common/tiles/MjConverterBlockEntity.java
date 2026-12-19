package net.xalcon.energyconverters.common.tiles;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * An MJ converter's block entity. Its BuildCraft handler is kept here untyped, so this class never touches BuildCraft's classes and loads
 * without BuildCraft (see {@link net.xalcon.energyconverters.common.energy.mj.MjSupport}).
 */
public abstract class MjConverterBlockEntity extends ConverterBlockEntity {
    // One for each side (and one for no side)
    private final @Nullable Object[] mjHandlers = new Object[SIDES + 1];

    protected MjConverterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public @Nullable Object getMjHandler(@Nullable Direction side) {
        return this.mjHandlers[sideIndex(side)];
    }

    public void setMjHandler(@Nullable Direction side, Object mjHandler) {
        this.mjHandlers[sideIndex(side)] = mjHandler;
    }
}
