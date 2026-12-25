package com.jorgen233.mekars.client.recipeviewer;

import com.jorgen233.mekars.machine.converter.ConverterSourceValues.Channel;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * 魔源提炼配方页的来源渠道文案：复用 Ars 的方块译名。
 */
public final class SourceConversionText {

    @Nullable
    public static Component channelTitle(Channel channel) {
        return switch (channel) {
            case VOLCANIC -> Component.translatable("block.ars_nouveau.volcanic_sourcelink");
            case MYCELIAL -> Component.translatable("block.ars_nouveau.mycelial_sourcelink");
            case FIXED -> null;
        };
    }

    private SourceConversionText() {
    }
}
