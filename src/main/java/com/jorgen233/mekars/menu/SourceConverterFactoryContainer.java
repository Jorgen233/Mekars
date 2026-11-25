package com.jorgen233.mekars.menu;

import com.jorgen233.mekars.machine.converter.SourceConverterFactoryTile;
import com.jorgen233.mekars.registry.ModMenus;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.world.entity.player.Inventory;

/**
 * 魔源转化工厂的容器。
 *
 * <p>不在这里新建 {@code Slot}：{@code MekanismTileContainer#addSlots()} 会自动加玩家背包、2 个升级虚拟槽，
 * 以及 BE 声明的并行输入 / 魔源罐 / 电力槽。槽位坐标属于 {@link SourceConverterFactoryTile}。</p>
 *
 * <p>背包偏移与屏幕面板成对维护：面板 176×210（终极档 210×210），背包首行 y=128，
 * 终极档面板更宽、背包跟着右移。</p>
 */
public class SourceConverterFactoryContainer extends MekanismTileContainer<SourceConverterFactoryTile> {

    public SourceConverterFactoryContainer(int id, Inventory inventory, SourceConverterFactoryTile tile) {
        // 容器类型按档位分（标题与菜单 id 都跟着档位走）
        super(ModMenus.getSourceConverterFactory(tile.tier), id, inventory, tile);
    }

    @Override
    protected int getInventoryXOffset() {
        return SourceConverterFactoryTile.inventoryX(tile.tier);
    }

    @Override
    protected int getInventoryYOffset() {
        return SourceConverterFactoryTile.INVENTORY_Y;
    }
}