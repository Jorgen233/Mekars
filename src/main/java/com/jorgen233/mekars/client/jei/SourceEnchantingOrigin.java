package com.jorgen233.mekars.client.jei;

import net.minecraft.network.chat.Component;

/**
 * 魔源附魔室 JEI 页右下角「来源」的三种出身。
 *
 * <p>本页把新生魔艺原本的三个 JEI 类别（附魔装置 / 附魔 / 魔法盔甲升级）整合进同一页，
 * 每条配方另标注它原本属于哪一类。名字直接复用新生魔艺自己的类别标题键，既与 Ars 原版 JEI 页一致，
 * 也自动跟随 Ars 的语言文件，本模组不必再维护一份译名。</p>
 */
public enum SourceEnchantingOrigin {

    /** 普通装置配方：{@code ars_nouveau:enchanting_apparatus} 及其同类（含附属注册的装置配方）。 */
    APPARATUS("ars_nouveau.enchanting_apparatus"),

    /** 附魔书配方：{@code ars_nouveau:enchantment}。 */
    ENCHANTMENT("ars_nouveau.enchanting"),

    /** 魔法盔甲升级配方：{@code ars_nouveau:armor_upgrade}。 */
    ARMOR_UPGRADE("ars_nouveau.armor_upgrade");

    private final String titleKey;

    SourceEnchantingOrigin(String titleKey) {
        this.titleKey = titleKey;
    }

    /** 展示用类别名：渲染时按当前语言解析，切换语言即时生效。 */
    public Component title() {
        return Component.translatable(titleKey);
    }
}
