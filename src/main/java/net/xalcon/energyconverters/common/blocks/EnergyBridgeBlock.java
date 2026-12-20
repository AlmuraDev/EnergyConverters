package net.xalcon.energyconverters.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.PacketDistributor;
import net.xalcon.energyconverters.common.network.ModNetwork;
import net.xalcon.energyconverters.common.tiles.EnergyBridgeBlockEntity;
import org.jspecify.annotations.Nullable;

/**
 * The energy bridge: stores the energy the converters next to it move. Right-clicking it shows its screen: what it holds, and what
 * each converter next to it moves.
 */
public class EnergyBridgeBlock extends Block implements EntityBlock {
    public static final String INTERNAL_NAME = "energy_bridge";

    public EnergyBridgeBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EnergyBridgeBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof EnergyBridgeBlockEntity) {
            PacketDistributor.sendToPlayer(serverPlayer, new ModNetwork.OpenBridgeScreen(pos));
        }
        return InteractionResult.SUCCESS;
    }
}
