package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import mekanism.api.text.ILangEntry;

/**
 * 本模组的 {@link ILangEntry} 枚举。
 *
 * <p>Mek 的 {@code BlockType} 构造需要 {@code ILangEntry} 作为机器描述，容器打开界面时也用它当标题来源。
 * 键的统一形状是 {@code mekars.<path>}，例如 {@code DESCRIPTION_SOURCE_GENERATOR} →
 * {@code mekars.description.source_generator}。</p>
 *
 * <p>实现 {@link #getTranslationKey()} 即可：{@code translate(...)} 等默认方法由接口提供。</p>
 */
public enum MekarsLang implements ILangEntry {
    /** 魔源发电机的方块描述（物品 tooltip）。 */
    DESCRIPTION_SOURCE_GENERATOR("description.source_generator"),
    /** 魔源灌注机的方块描述（物品 tooltip）。 */
    DESCRIPTION_IMBUEMENT_MACHINE("description.imbuement_machine"),
    /** 魔源灌注工厂的方块描述（四档共用，物品 tooltip）。 */
    DESCRIPTION_IMBUEMENT_FACTORY("description.imbuement_factory"),
    /** 魔源转化机的方块描述（物品 tooltip）。 */
    DESCRIPTION_SOURCE_CONVERTER("description.source_converter"),
    /** 魔源转化工厂的方块描述（各档共用，物品 tooltip）。 */
    DESCRIPTION_SOURCE_CONVERTER_FACTORY("description.source_converter_factory"),
    /** 调试机器的方块描述（物品 tooltip）。 */
    /** 德格米模拟仓的方块描述（物品 tooltip）。 */
    DESCRIPTION_DRYGMY_SIMULATOR("description.drygmy_simulator"),
    DESCRIPTION_DRYGMY_FACTORY("description.drygmy_factory"),
    /** 魔源附魔室的方块描述（物品 tooltip）。 */
    DESCRIPTION_SOURCE_ENCHANTING_ROOM("description.source_enchanting_room"),
    /** 魔源附魔工厂（四档共用一条描述）。 */
    DESCRIPTION_SOURCE_ENCHANTING_FACTORY("description.source_enchanting_factory"),
    /** 魔源发电机界面的容器标题。 */
    CONTAINER_SOURCE_GENERATOR("container.source_generator"),
    /** 魔源灌注机界面的容器标题。 */
    CONTAINER_IMBUEMENT_MACHINE("container.imbuement_machine"),
    /** 魔源转化机界面的容器标题。 */
    CONTAINER_SOURCE_CONVERTER("container.source_converter"),
    /** 德格米模拟仓界面的容器标题。 */
    CONTAINER_DRYGMY_SIMULATOR("container.drygmy_simulator"),
    /** 魔源附魔室界面的容器标题。 */
    CONTAINER_SOURCE_ENCHANTING_ROOM("container.source_enchanting_room"),
    /** 魔源附魔工厂的容器标题（四档共用）。 */
    CONTAINER_SOURCE_ENCHANTING_FACTORY("container.source_enchanting_factory");

    private final String translationKey;

    MekarsLang(String path) {
        this.translationKey = MekArsMod.MODID + "." + path;
    }

    @Override
    public String getTranslationKey() {
        return translationKey;
    }
}