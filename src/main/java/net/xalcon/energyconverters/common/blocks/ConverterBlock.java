package net.xalcon.energyconverters.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.PacketDistributor;
import net.xalcon.energyconverters.common.network.ModNetwork;
import net.xalcon.energyconverters.common.tiles.ConverterBlockEntity;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;

/**
 * A converter next to an energy bridge: a consumer takes power in from a power system and puts it in the bridge, a producer takes it
 * from the bridge and gives it out (each tick, to the blocks around it that take power).
 */
public class ConverterBlock extends Block implements EntityBlock {
    private final Supplier<? extends BlockEntityType<? extends ConverterBlockEntity>> blockEntityType;
    private final boolean producer;

    public ConverterBlock(Properties properties, Supplier<? extends BlockEntityType<? extends ConverterBlockEntity>> blockEntityType,
        boolean producer) {
        super(properties);
        this.blockEntityType = blockEntityType;
        this.producer = producer;
    }

    public boolean isProducer() {
        return this.producer;
    }

    /**
     * Shows the converter's screen: what it moves, its bridge, and what is on each of its sides.
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof ConverterBlockEntity) {
            PacketDistributor.sendToPlayer(serverPlayer, new ModNetwork.OpenConverterScreen(pos));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.blockEntityType.get().create(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        // Only producers do something each tick, and only on the server
        if (!this.producer || level.isClientSide() || type != this.blockEntityType.get()) {
            return null;
        }
        return (tickLevel, pos, tickState, blockEntity) -> ((ConverterBlockEntity) blockEntity).serverTick((ServerLevel) tickLevel);
    }
}
