package com.jorgen233.mekars.client.jade;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.machine.enchanting.SourceEnchantingRoomTile;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;

/**
 * 附魔室 / 附魔工厂的 Jade 服务端数据。
 *
 * <p>魔源余量、单元数与「正在加工」数量都不是随方块实体更新包同步的字段（它们只在打开界面时走容器同步），
 * 所以面板必须由服务端按需打包：Jade 只在准星对着本机时请求一次。</p>
 *
 * <p>只对附魔类机器应答：{@link #shouldRequestData} 判断方块实体类型，其它机器一块字段都不发，
 * 客户端那边自然什么都不画，也不会误伤它们默认的物品列表。</p>
 */
public enum SourceEnchantingServerData implements IServerDataProvider<BlockAccessor> {

    INSTANCE;

    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "source_enchanting");

    static final String SOURCE = "Source";
    static final String CAPACITY = "Capacity";
    static final String UNITS = "Units";
    static final String RECIPES = "Recipes";

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (!(accessor.getBlockEntity() instanceof SourceEnchantingRoomTile tile)) {
            return;
        }
        data.putInt(SOURCE, tile.getSource());
        data.putInt(CAPACITY, tile.getSourceCapacity());
        data.putInt(UNITS, tile.getUnitCount());
        data.putInt(RECIPES, tile.validRecipeUnits());
    }

    @Override
    public boolean shouldRequestData(BlockAccessor accessor) {
        return accessor.getBlockEntity() instanceof SourceEnchantingRoomTile;
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}