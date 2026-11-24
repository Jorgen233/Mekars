package com.jorgen233.mekars.menu;

import com.jorgen233.mekars.machine.debug.DebugMachineTile;
import com.jorgen233.mekars.registry.ModMenus;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.world.entity.player.Inventory;

/**
 * 调试机器的容器。
 *
 * <p>机器没有物品槽，本类也不新建 {@code Slot}：玩家背包与 2 个升级虚拟槽由
 * {@link MekanismTileContainer#addSlots()} 自动添加。</p>
 *
 * <p>玩家背包偏移与屏幕面板尺寸成对维护：面板 176×220，背包首行 y=132，快捷栏偏移 58。</p>
 */
public class DebugMachineContainer extends MekanismTileContainer<DebugMachineTile> {

    /** 玩家背包 9 列的起始 x。 */
    private static final int INVENTORY_X = 8;
    /** 玩家背包首行的 y（快捷栏由基类放在 +58）。 */
    private static final int INVENTORY_Y = 132;

    public DebugMachineContainer(int id, Inventory inventory, DebugMachineTile tile) {
        super(ModMenus.DEBUG_MACHINE, id, inventory, tile);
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