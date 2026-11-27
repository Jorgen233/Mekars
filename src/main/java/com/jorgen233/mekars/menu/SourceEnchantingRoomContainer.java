package com.jorgen233.mekars.menu;

import com.jorgen233.mekars.machine.enchanting.SourceEnchantingRoomTile;
import com.jorgen233.mekars.registry.ModMenus;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.world.entity.player.Inventory;

/**
 * 魔源附魔室的容器。
 *
 * <p>不在这里新建 {@code Slot}：{@code MekanismTileContainer#addSlots()} 会自动加玩家背包、2 个升级虚拟槽，
 * 以及 BE 声明的 8 个红格 / 黄格 / 产物 / 罐槽 / 电力槽。槽位坐标属于 {@link SourceEnchantingRoomTile}。</p>
 *
 * <p>玩家背包偏移与屏幕面板成对维护：偏移 8 / 114（背包 3 行在 114/132/150，快捷栏 172），面板 176×197。</p>
 */
public class SourceEnchantingRoomContainer extends MekanismTileContainer<SourceEnchantingRoomTile> {

    /** 玩家背包 9 列的起始 x。 */
    private static final int INVENTORY_X = 8;
    /** 玩家背包首行的 y（快捷栏由基类放在 +58）。 */
    private static final int INVENTORY_Y = 114;

    public SourceEnchantingRoomContainer(int id, Inventory inventory, SourceEnchantingRoomTile tile) {
        super(ModMenus.SOURCE_ENCHANTING_ROOM, id, inventory, tile);
    }

    @Override
    protected int getInventoryXOffset() {
        return INVENTORY_X;
    }

    @Override
    protected int getInventoryYOffset() {
        return INVENTORY_Y;
    }
}