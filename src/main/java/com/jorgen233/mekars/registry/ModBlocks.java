package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.block.SourceGeneratorBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 方块注册表。
 *
 * <p>后续机器只要在这里加一行 {@code registerBlock}，不需要改动入口类。</p>
 */
public final class ModBlocks {
    /** 方块注册表（mekars 命名空间）。 */
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MekArsMod.MODID);

    /** 魔源发电机方块：mekars:source_generator（硬度/抗爆参照 Mek 热力发电机 3.5 / 24）。 */
    public static final DeferredBlock<Block> SOURCE_GENERATOR = BLOCKS.registerBlock(
            "source_generator",
            SourceGeneratorBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5F, 24.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    // LIT 时发光 7，运行状态在视觉上可辨（PLAN §6.1）
                    .lightLevel(state -> state.getValue(SourceGeneratorBlock.LIT) ? 7 : 0));

    private ModBlocks() {
    }
}