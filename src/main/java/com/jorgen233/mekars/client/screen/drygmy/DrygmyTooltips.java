package com.jorgen233.mekars.client.screen.drygmy;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * 德格米界面悬停提示的公共片段。
 */
final class DrygmyTooltips {

    /** 在空生物罐槽位的悬停提示末尾追加红色提示。 */
    static void appendEmptyJarHint(List<Component> tooltip) {
        tooltip.add(Component.translatable("mekars.status.drygmy.empty_jar").withStyle(ChatFormatting.RED));
    }

    private DrygmyTooltips() {
    }
}
