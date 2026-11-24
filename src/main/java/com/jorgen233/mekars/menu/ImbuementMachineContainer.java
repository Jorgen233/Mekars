package com.jorgen233.mekars.menu;

import com.jorgen233.mekars.machine.imbuement.ImbuementMachineTile;
import com.jorgen233.mekars.registry.ModMenus;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.world.entity.player.Inventory;

/**
 * 魔源灌注机的容器。
 *
 * <p>不在这里新建 {@code Slot}：{@code MekanismTileContainer#addSlots()} 会自动加玩家背包、2 个升级虚拟槽，
 * 以及 BE 声明的主输入 / 8 个基座 / 输出槽。槽位坐标属于 {@link ImbuementMachineTile}。</p>
 *
 * <p>玩家背包偏移与屏幕面板尺寸必须成对维护：本类的偏移是 8 / 108，
 * 屏幕面板为 176×190（背包 3 行在 y=108/126/144，快捷栏在 y=166）。</p>
 */
public class ImbuementMachineContainer extends MekanismTileContainer<ImbuementMachineTile> {

    /** 玩家背包 9 列的起始 x。 */
    private static final int INVENTORY_X = 8;
    /** 玩家背包首行的 y（快捷栏由基类放在 +58）。 */
    private static final int INVENTORY_Y = 108;

    public ImbuementMachineContainer(int id, Inventory inventory, ImbuementMachineTile tile) {
        super(ModMenus.IMBUEMENT_MACHINE, id, inventory, tile);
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