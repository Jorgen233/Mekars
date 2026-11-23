package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.block.ImbuementMachineBlock;
import com.jorgen233.mekars.block.MekarsMachineBlock;
import mekanism.common.registration.impl.BlockDeferredRegister;
import mekanism.common.registration.impl.BlockRegistryObject;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 方块注册表。
 *
 * <p>机器方块走 Mek 的 {@link BlockDeferredRegister}：它同时注册 {@code Block} 与带 Mek 数据组件的
 * {@code BlockItem}，所以机器方块不再手写 BlockItem。</p>
 *
 * <p>灌注机仍在旧的 {@link DeferredRegister.Blocks} 上，随灌注机重写一起迁移。</p>
 */
public final class ModBlocks {

    /** Mek 方块注册器（同时持有 Block 与 Item 两个 DeferredRegister）。 */
    public static final BlockDeferredRegister MACHINES = new BlockDeferredRegister(MekArsMod.MODID);

    /**
     * 魔源发电机方块：{@code mekars:source_generator}（block 与 item 同名同 id）。
     *
     * <p>用 {@code registerDetails} 注册：方块实现 {@code IHasDescription}，因此物品形态是 Mek 的
     * {@code ItemBlockTooltip}，会自动带 {@code mekanism:ejector} / {@code mekanism:side_config} 等数据组件，
     * 破坏后重新放置能保留侧配置与弹出设置。</p>
     *
     * <p>硬度 / 抗爆 / 挖掘等级由 {@code BlockTile} 内置默认值提供，这里只指定材质颜色。</p>
     */
    public static final BlockRegistryObject<?, ?> SOURCE_GENERATOR = MACHINES.registerDetails(
            "source_generator",
            () -> new MekarsMachineBlock<>(ModBlockTypes.SOURCE_GENERATOR_TYPE, props -> props.mapColor(MapColor.METAL)));

    /** 旧方块注册器（只剩灌注机）。 */
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MekArsMod.MODID);

    /** 魔源灌注机方块：{@code mekars:imbuement_machine}（运行发光 6）。 */
    public static final DeferredBlock<Block> IMBUEMENT_MACHINE = BLOCKS.registerBlock(
            "imbuement_machine",
            ImbuementMachineBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5F, 24.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(ImbuementMachineBlock.LIT) ? 6 : 0));

    private ModBlocks() {
    }
}