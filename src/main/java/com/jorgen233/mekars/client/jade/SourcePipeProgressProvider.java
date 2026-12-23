package com.jorgen233.mekars.client.jade;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/**
 * 魔源管道的 Jade 面板：与魔源罐同款的魔源条，显示整网当前魔源量与总容量。
 *
 * <p>数值来源是服务端数据包（见 {@link SourcePipeServerData}），客户端不直接读网络缓冲；
 * 条体复用 {@link SourceJarBarElement}，文本为 {@code 当前 / 总容量 魔源}，保持
 * 100×15、黑边、纯白数值和 k / M / G 缩写。</p>
 */
public enum SourcePipeProgressProvider implements IBlockComponentProvider {

    INSTANCE;

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        if (!SourcePipeServerData.supports(accessor.getBlockEntity())) {
            return;
        }
        CompoundTag data = accessor.getServerData();
        JadeSourceBar.addBar(tooltip, data, SourcePipeServerData.SOURCE, SourcePipeServerData.CAPACITY,
                accessor.showDetails());
    }

    @Override
    public ResourceLocation getUid() {
        return SourcePipeServerData.UID;
    }

    @Override
    public int getDefaultPriority() {
        return 1000;
    }
}
