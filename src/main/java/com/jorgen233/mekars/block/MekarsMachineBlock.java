package com.jorgen233.mekars.block;

import mekanism.common.block.prefab.BlockTile;
import mekanism.common.content.blocktype.BlockTypeTile;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.function.UnaryOperator;

/**
 * 通用机器方块外壳。
 *
 * <p>行为全部来自 Mek：</p>
 * <ul>
 *   <li>右键开 GUI 与扳手逻辑 → {@code BlockTile}；</li>
 *   <li>破坏掉落（含内容物与随身状态）→ 战利品表的 {@code copy_components}；</li>
 *   <li>朝向、{@code active} 状态、亮度、硬度与抗爆 → {@code Machine} 属性 + {@code BlockTile} 默认值。</li>
 * </ul>
 *
 * <p>机器的魔源只能从界面槽位、支配之杖 / 中继器（Ars 的魔源能力）进入，**没有**手持宝石右键注入这条路。</p>
 */
public class MekarsMachineBlock<TILE extends TileEntityMekanism, TYPE extends BlockTypeTile<TILE>>
        extends BlockTile<TILE, TYPE> {

    public MekarsMachineBlock(TYPE type, UnaryOperator<BlockBehaviour.Properties> properties) {
        super(type, properties);
    }
}