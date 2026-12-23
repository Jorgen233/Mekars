package com.jorgen233.mekars.client.source;

import net.minecraft.resources.ResourceLocation;

/**
 * 魔源显示资源与主题色。
 */
public final class SourceVisuals {

    /** 新生魔艺魔源流动贴图（方块图集 sprite id）。 */
    public static final ResourceLocation MANA_STILL =
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "block/mana_still");

    /** 魔源紫色：页签着色与贴图缺失时的兜底填充色。 */
    public static final int SOURCE_COLOR = 0xFF8A4FD0;

    private SourceVisuals() {
    }
}
