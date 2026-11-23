package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.machine.imbuement.ImbuementMachineBlockEntity;
import com.jorgen233.mekars.machine.source.SourceGeneratorTile;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.registration.impl.TileEntityTypeDeferredRegister;
import mekanism.common.registration.impl.TileEntityTypeRegistryObject;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 方块实体类型注册表。
 *
 * <p>机器走 Mek 的 {@link TileEntityTypeDeferredRegister}：{@code mekBuilder(...)} 会为
 * {@link TileEntityMekanism} 子类自动挂好安全（owner / security）、化学、热、物品、流体、
 * 能量（Mek 的 {@code Capabilities.ENERGY} + NeoForge 能量兼容，由 {@code EnergyCompatUtils} 完成）
 * 以及可选的电脑能力。因此本模组不再手写发电机能量能力注册——重复 provider 会让 NeoForge 抛异常。</p>
 *
 * <p>需要额外能力时用 {@code .withSimple(cap)}（provider 直接把 BE 自身当能力实现，例如配置卡），
 * 或用 {@code .with(cap, provider)} 指定自定义 provider。</p>
 *
 * <p>灌注机仍在旧的 {@link DeferredRegister} 上，随灌注机重写一起迁移。</p>
 */
public final class ModBlockEntities {

    /** Mek 方块实体类型注册器（机器）。 */
    public static final TileEntityTypeDeferredRegister TYPES = new TileEntityTypeDeferredRegister(MekArsMod.MODID);

    /** 魔源发电机的方块实体类型：{@code mekars:source_generator}。 */
    public static final TileEntityTypeRegistryObject<SourceGeneratorTile> SOURCE_GENERATOR = TYPES
            .mekBuilder(ModBlocks.SOURCE_GENERATOR, SourceGeneratorTile::new)
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            // 配置卡复制：TileEntityConfigurableMachine 自身就是能力实现
            .withSimple(Capabilities.CONFIG_CARD)
            .build();

    /** 旧方块实体类型注册器（只剩灌注机）。 */
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MekArsMod.MODID);

    /** 魔源灌注机的方块实体类型：{@code mekars:imbuement_machine}。 */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ImbuementMachineBlockEntity>> IMBUEMENT_MACHINE =
            BLOCK_ENTITIES.register("imbuement_machine", () -> BlockEntityType.Builder
                    .of(ImbuementMachineBlockEntity::new, ModBlocks.IMBUEMENT_MACHINE.get())
                    .build(null));

    private ModBlockEntities() {
    }
}