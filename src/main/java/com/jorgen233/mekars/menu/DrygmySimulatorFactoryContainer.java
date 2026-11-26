package com.jorgen233.mekars.menu;

import com.jorgen233.mekars.machine.drygmy.DrygmySimulatorFactoryTile;
import com.jorgen233.mekars.registry.ModMenus;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.world.entity.player.Inventory;

/**
 * 德格米模拟工厂的容器（四档共用）。
 *
 * <p>槽位全在方块实体里建（输入罐 / 共享产物格 / 魔源槽 / 能量槽），这里只声明玩家背包偏移——
 * 坐标必须与 {@link DrygmySimulatorFactoryTile} 的背包常量、屏幕面板尺寸三者一致。</p>
 */
public class DrygmySimulatorFactoryContainer extends MekanismTileContainer<DrygmySimulatorFactoryTile> {

    public DrygmySimulatorFactoryContainer(int id, Inventory inventory, DrygmySimulatorFactoryTile tile) {
        super(ModMenus.getDrygmyFactory(tile.getTier()), id, inventory, tile);
    }

    @Override
    protected int getInventoryXOffset() {
        return DrygmySimulatorFactoryTile.inventoryX(tile.getTier());
    }

    @Override
    protected int getInventoryYOffset() {
        return DrygmySimulatorFactoryTile.INVENTORY_Y;
    }
}