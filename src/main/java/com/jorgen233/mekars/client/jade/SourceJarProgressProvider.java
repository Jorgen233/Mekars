package com.jorgen233.mekars.client.jade;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.sourcejar.MekarsSourceJarTile;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

import java.util.Locale;

/**
 * Jade 面板里的魔源条。
 *
 * <p>排版照 Mek 机器的 FE 条：1 像素纯黑边框、纯白文字、条体 13 高；颜色换成魔源紫，
 * 文本只显示 {@code 当前量 / 总容量}，不写「魔源」（罐内液面本身已经能说明）。
 * 数值规则：小于 1000 直接显示整数，否则按 k 显示并保留一位小数（如 {@code 1.5k / 40.0k}）。</p>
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
        int capacity = Math.max(1, tile.getMaxSource());
        int amount = Math.min(Math.max(0, tile.getSource()), capacity);
        Component text = Component.literal(formatAmount(amount) + " / " + formatAmount(capacity));
        tooltip.add(new SourceJarBarElement(text, (float) amount / capacity));
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }

    @Override
    public int getDefaultPriority() {
        return 1000;
    }

    /** 小于 1000 显示整数；否则按 k 显示，固定一位小数。 */
    private static String formatAmount(int value) {
        if (value < 1000) {
            return Integer.toString(value);
        }
        return String.format(Locale.ROOT, "%.1fk", value / 1000.0D);
    }
}