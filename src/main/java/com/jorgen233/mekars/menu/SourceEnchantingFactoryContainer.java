package com.jorgen233.mekars.menu;

import com.jorgen233.mekars.machine.enchanting.SourceEnchantingFactoryTile;
import com.jorgen233.mekars.registry.ModMenus;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.world.entity.player.Inventory;

/**
 * 魔源附魔工厂的容器：四档共用，按方块的等级挑菜单类型。
 *
 * <p>不新建 {@code Slot}：{@code MekanismTileContainer#addSlots()} 会自动加玩家背包、2 个升级虚拟槽，
 * 以及方块实体声明的全部机器槽（每单元 8 红格 + 黄格 + 蓝格，外加罐槽与能量槽）。
 * 槽位坐标属于 {@link SourceEnchantingFactoryTile}。</p>
 */
public class SourceEnchantingFactoryContainer extends MekanismTileContainer<SourceEnchantingFactoryTile> {

    public SourceEnchantingFactoryContainer(int id, Inventory inventory, SourceEnchantingFactoryTile tile) {
        super(ModMenus.getSourceEnchantingFactory(tile.tier()), id, inventory, tile);
    }

    @Override
    protected int getInventoryXOffset() {
        return SourceEnchantingFactoryTile.inventoryX(tile.tier());
    }

    @Override
    protected int getInventoryYOffset() {
        return SourceEnchantingFactoryTile.INVENTORY_Y;
    }
}