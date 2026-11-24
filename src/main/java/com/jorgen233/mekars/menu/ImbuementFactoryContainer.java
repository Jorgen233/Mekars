package com.jorgen233.mekars.menu;

import com.jorgen233.mekars.machine.imbuement.ImbuementFactoryTile;
import com.jorgen233.mekars.registry.ModMenus;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.tier.FactoryTier;
import net.minecraft.world.entity.player.Inventory;

/**
 * 魔源灌注工厂的容器。
 *
 * <p>不新建 {@code Slot}：{@code MekanismTileContainer#addSlots()} 会自动加玩家背包、2 个升级虚拟槽，
 * 以及 BE 声明的并行输入 / 输出 / 魔源 / 电力 / 8 个基座槽。槽位坐标属于
 * {@link ImbuementFactoryTile}。</p>
 *
 * <p>背包偏移与屏幕面板成对维护：面板 176×204（终极档 210×204），背包首行 y=122，
 * 终极档面板更宽、背包跟着右移。</p>
 */
public class ImbuementFactoryContainer extends MekanismTileContainer<ImbuementFactoryTile> {

    public ImbuementFactoryContainer(int id, Inventory inventory, ImbuementFactoryTile tile) {
        // 容器类型有四份（每档一个），按方块实体的等级挑：标题与菜单 id 都跟着档位走
        super(ModMenus.getImbuementFactory(tile.tier), id, inventory, tile);
    }

    @Override
    protected int getInventoryXOffset() {
        return ImbuementFactoryTile.inventoryX(tile.tier);
    }

    @Override
    protected int getInventoryYOffset() {
        return ImbuementFactoryTile.INVENTORY_Y;
    }

    /** 终极档面板更宽；其余三档同宽。 */
    public boolean isWidePanel() {
        return tile.tier == FactoryTier.ULTIMATE;
    }
}