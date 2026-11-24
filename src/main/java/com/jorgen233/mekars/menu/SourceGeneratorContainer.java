package com.jorgen233.mekars.menu;

import com.jorgen233.mekars.machine.source.SourceGeneratorTile;
import com.jorgen233.mekars.registry.ModMenus;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

/**
 * 魔源发电机的容器。
 *
 * <p>机器自己的物品槽不要在这里新建：{@code MekanismTileContainer#addSlots()} 会自动加玩家背包 36 格、
 * 2 个升级虚拟槽，以及 BE 声明的全部物品槽（魔源输入、充电槽），槽位坐标属于 BE。</p>
 *
 * <p>这里额外挂的是「护甲栏」：直接引用玩家自己的 4 个护甲槽与副手槽，坐标落在左侧栏的 holder 里，
 * 所以界面里看到的就是身上正穿着的东西。把装备从这一栏拖到充电槽等于脱下装备再放进机器，
 * 只是省掉了走背包的步骤；这也意味着装备拖出去之后身上就真的没穿了。</p>
 */
public class SourceGeneratorContainer extends MekanismTileContainer<SourceGeneratorTile> {

    private static final int INVENTORY_X = 8;
    private static final int INVENTORY_Y = 84;

    /** 护甲栏槽位坐标：左侧栏 holder 内，4 件护甲 y=11/29/47/65，副手 y=83。 */
    private static final int ARMOR_SLOTS_X = -20;
    private static final int ARMOR_SLOTS_Y = 11;
    private static final int OFFHAND_OFFSET = 0;

    public SourceGeneratorContainer(int id, Inventory inventory, SourceGeneratorTile tile) {
        super(ModMenus.SOURCE_GENERATOR, id, inventory, tile);
    }

    @Override
    protected int getInventoryXOffset() {
        return INVENTORY_X;
    }

    @Override
    protected int getInventoryYOffset() {
        return INVENTORY_Y;
    }

    @Override
    protected void addInventorySlots(@NotNull Inventory inv) {
        super.addInventorySlots(inv);
        addArmorSlots(inv, ARMOR_SLOTS_X, ARMOR_SLOTS_Y, OFFHAND_OFFSET);
    }
}