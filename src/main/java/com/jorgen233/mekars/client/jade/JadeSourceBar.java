package com.jorgen233.mekars.client.jade;

import net.minecraft.nbt.CompoundTag;
import snownee.jade.api.ITooltip;

/**
 * Jade 服务端数据里的魔源条追加辅助。
 */
final class JadeSourceBar {

    /**
     * 从服务端数据读取魔源当前量与上限并追加一条魔源条。
     *
     * @return 数据里含魔源键时返回 {@code true}；服务端还没回包时返回 {@code false}
     */
    static boolean addBar(ITooltip tooltip, CompoundTag data, String sourceKey, String capacityKey, boolean detailed) {
        if (!data.contains(sourceKey)) {
            return false;
        }
        tooltip.add(SourceJarBarElement.of(data.getInt(sourceKey), data.getInt(capacityKey), detailed));
        return true;
    }

    private JadeSourceBar() {
    }
}
