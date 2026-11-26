package com.jorgen233.mekars.menu;

import com.jorgen233.mekars.machine.drygmy.DrygmySimulatorTile;
import com.jorgen233.mekars.registry.ModMenus;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.world.entity.player.Inventory;

/**
 * 德格米模拟仓的容器。
 *
 * <p>槽位由方块实体在自己的 {@code getInitialInventory} 里建（魔源槽 / 生物罐 / 6 个输出 / 能量槽），
 * 这里只声明玩家背包偏移——坐标必须与 {@link DrygmySimulatorTile} 的背包常量、
 * 屏幕面板尺寸三者一致（面板 192×190，背包 3 行在 y=108/126/144，快捷栏 166）。</p>
 */
public class DrygmySimulatorContainer extends MekanismTileContainer<DrygmySimulatorTile> {

    public DrygmySimulatorContainer(int id, Inventory inventory, DrygmySimulatorTile tile) {
        super(ModMenus.DRYGMY_SIMULATOR, id, inventory, tile);
    }

    @Override
    protected int getInventoryXOffset() {
        return DrygmySimulatorTile.INVENTORY_X;
    }

    @Override
    protected int getInventoryYOffset() {
        return DrygmySimulatorTile.INVENTORY_Y;
    }
}