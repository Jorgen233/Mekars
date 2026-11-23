package com.jorgen233.mekars.menu;

import com.jorgen233.mekars.machine.source.SourceGeneratorTile;
import com.jorgen233.mekars.registry.ModMenus;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.world.entity.player.Inventory;

/**
 * 魔源发电机的容器。
 *
 * <p>不要在这里新建 {@code Slot}：{@code MekanismTileContainer#addSlots()} 会自动加玩家背包 36 格、
 * 2 个升级虚拟槽，以及 BE 声明的全部物品槽（发电机没有物品槽）。槽位坐标属于 BE。</p>
 */
public class SourceGeneratorContainer extends MekanismTileContainer<SourceGeneratorTile> {

    public SourceGeneratorContainer(int id, Inventory inventory, SourceGeneratorTile tile) {
        super(ModMenus.SOURCE_GENERATOR, id, inventory, tile);
    }
}