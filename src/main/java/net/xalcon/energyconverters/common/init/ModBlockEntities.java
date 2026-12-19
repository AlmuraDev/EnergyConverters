package net.xalcon.energyconverters.common.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.xalcon.energyconverters.EnergyConverters;
import net.xalcon.energyconverters.common.tiles.EnergyBridgeBlockEntity;
import net.xalcon.energyconverters.common.tiles.EnergyConsumerBlockEntity;
import net.xalcon.energyconverters.common.tiles.EnergyProducerBlockEntity;
import net.xalcon.energyconverters.common.tiles.MjConsumerBlockEntity;
import net.xalcon.energyconverters.common.tiles.MjProducerBlockEntity;

import java.util.Set;

/**
 * The block entities, one for each block and named like it (1.12: tileentity_energy_bridge, tileentity_consumer_eu and the like).
 */
public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> REGISTER = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,
        EnergyConverters.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnergyBridgeBlockEntity>> ENERGY_BRIDGE = REGISTER.register(
        "energy_bridge", () -> new BlockEntityType<>(EnergyBridgeBlockEntity::new, Set.of(ModBlocks.ENERGY_BRIDGE.get())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnergyConsumerBlockEntity>> ENERGY_CONSUMER_EU = REGISTER.register(
        "energy_consumer_eu", () -> new BlockEntityType<>(EnergyConsumerBlockEntity::new, Set.of(ModBlocks.ENERGY_CONSUMER_EU.get())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnergyProducerBlockEntity>> ENERGY_PRODUCER_EU = REGISTER.register(
        "energy_producer_eu", () -> new BlockEntityType<>(EnergyProducerBlockEntity::new, Set.of(ModBlocks.ENERGY_PRODUCER_EU.get())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MjConsumerBlockEntity>> ENERGY_CONSUMER_MJ = REGISTER.register(
        "energy_consumer_mj", () -> new BlockEntityType<>(MjConsumerBlockEntity::new, Set.of(ModBlocks.ENERGY_CONSUMER_MJ.get())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MjProducerBlockEntity>> ENERGY_PRODUCER_MJ = REGISTER.register(
        "energy_producer_mj", () -> new BlockEntityType<>(MjProducerBlockEntity::new, Set.of(ModBlocks.ENERGY_PRODUCER_MJ.get())));

    private ModBlockEntities() {
    }
}
