package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import mekanism.api.text.ILangEntry;

/**
 * 本模组的 {@link ILangEntry} 枚举。
 *
 * <p>Mek 的 {@code BlockType} 构造需要 {@code ILangEntry} 作为机器描述，容器打开 GUI 时也用它当标题来源。
 * 键的统一形状是 {@code mekars.<path>}，例如 {@code DESCRIPTION_SOURCE_GENERATOR} →
 * {@code mekars.description.source_generator}。</p>
 *
 * <p>实现 {@link #getTranslationKey()} 即可：{@code translate(...)} 等默认方法由接口提供。</p>
 */
public enum MekarsLang implements ILangEntry {
    /** 魔源发电机的方块描述（物品 tooltip）。 */
    DESCRIPTION_SOURCE_GENERATOR("description.source_generator"),
    /** 魔源灌注机的方块描述（灌注机迁移时使用）。 */
    DESCRIPTION_IMBUEMENT_MACHINE("description.imbuement_machine"),
    /** 魔源发电机 GUI 的容器标题。 */
    CONTAINER_SOURCE_GENERATOR("container.source_generator");

    private final String translationKey;

    MekarsLang(String path) {
        this.translationKey = MekArsMod.MODID + "." + path;
    }

    @Override
    public String getTranslationKey() {
        return translationKey;
    }
}