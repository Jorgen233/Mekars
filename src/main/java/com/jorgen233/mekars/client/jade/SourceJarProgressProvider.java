package com.jorgen233.mekars.client.jade;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.sourcejar.MekarsSourceJarTile;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/**
 * Jade 面板里的魔源条。
 *
 * <p>排版照 Mek 机器的 FE 条：1 像素纯黑边框、纯白文字、条体 13 高；颜色换成魔源紫，
 * 文本为 {@code 当前量 / 总容量 魔源}，标签由语言文件提供。
 * 数值规则由 {@link SourceJarBarElement#of(int, int)} 统一处理：k / M / G 缩写，
 * 小于 1000 直接显示整数。</p>
 *
 * <p>客户端插件：方块实体上的 {@code source} 已经随方块实体更新包同步，因此不需要服务端数据包，
 * 直接读 {@link MekarsSourceJarTile} 即可。</p>
 */
public enum SourceJarProgressProvider implements IBlockComponentProvider {

    INSTANCE;

    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "source_jar");

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        if (!(accessor.getBlockEntity() instanceof MekarsSourceJarTile tile)) {
            return;
        }
        tooltip.add(SourceJarBarElement.of(tile.getSource(), tile.getMaxSource(), accessor.showDetails()));
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }

    @Override
    public int getDefaultPriority() {
        return 1000;
    }
}
