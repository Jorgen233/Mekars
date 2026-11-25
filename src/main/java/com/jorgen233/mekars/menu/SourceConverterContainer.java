package com.jorgen233.mekars.menu;

import com.jorgen233.mekars.machine.converter.SourceConverterTile;
import com.jorgen233.mekars.registry.ModMenus;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.world.entity.player.Inventory;

/**
 * 魔源转化机的容器。
 *
 * <p>不在这里新建 {@code Slot}：{@code MekanismTileContainer#addSlots()} 会自动加玩家背包、2 个升级虚拟槽，
 * 以及 BE 声明的输入 / 电力槽。槽位坐标属于 {@link SourceConverterTile}。</p>
 *
 * <p>玩家背包偏移与屏幕面板成对维护：偏移 8 / 84，面板 176×166（背包 3 行在 84/102/120，快捷栏 142）。</p>
 */
public class SourceConverterContainer extends MekanismTileContainer<SourceConverterTile> {

    /** 玩家背包 9 列的起始 x。 */
    private static final int INVENTORY_X = 8;
    /** 玩家背包首行的 y（快捷栏由基类放在 +58）。 */
    private static final int INVENTORY_Y = 84;

    public SourceConverterContainer(int id, Inventory inventory, SourceConverterTile tile) {
        super(ModMenus.SOURCE_CONVERTER, id, inventory, tile);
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