package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.machine.source.SourceGeneratorBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 方块实体类型注册表。
 *
 * <p>注意 {@code BlockEntityType.Builder.of(...)} 的第二个参数要传 {@code Block} 而不是
 * {@code DeferredBlock}，所以这里用 {@code ModBlocks.SOURCE_GENERATOR.get()}（PLAN R9）。</p>
 */
public final class ModBlockEntities {
    /** 方块实体类型注册表。 */
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MekArsMod.MODID);

    /** 魔源发电机的方块实体类型：mekars:source_generator。 */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SourceGeneratorBlockEntity>> SOURCE_GENERATOR =
            BLOCK_ENTITIES.register("source_generator", () -> BlockEntityType.Builder
                    .of(SourceGeneratorBlockEntity::new, ModBlocks.SOURCE_GENERATOR.get())
                    .build(null));

    private ModBlockEntities() {
    }
}