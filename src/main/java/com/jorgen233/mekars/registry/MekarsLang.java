package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import mekanism.api.text.ILangEntry;

/**
 * 本模组的 {@link ILangEntry} 枚举。
 *
 * <p>Mek 的 {@code BlockType} 构造需要 {@code ILangEntry} 作为机器描述，物品提示与网络描述也使用它。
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
    /** 魔源提炼机的方块描述（物品 tooltip）。 */
    DESCRIPTION_SOURCE_CONVERTER("description.source_converter"),
    /** 德格米模拟仓的方块描述（物品 tooltip）。 */
    DESCRIPTION_DRYGMY_SIMULATOR("description.drygmy_simulator"),
    /** 魔源附魔室的方块描述（物品 tooltip）。 */
    DESCRIPTION_SOURCE_ENCHANTING_ROOM("description.source_enchanting_room"),
    /** 魔源管道的方块描述（物品 tooltip）。 */
    DESCRIPTION_SOURCE_PIPE("description.source_pipe"),
    /** 魔源管道物品的容量提示。 */
    TOOLTIP_SOURCE_PIPE_CAPACITY("tooltip.source_pipe.capacity"),
    /** 魔源管道物品的抽取速率提示。 */
    TOOLTIP_SOURCE_PIPE_PULL("tooltip.source_pipe.pull"),
    /** 魔源管道网络的网络读取器描述。 */
    NETWORK_SOURCE("network.source"),
    /** 四族工厂共用的方块描述：沿用 Mek 工厂那一句，四档同文（物品 tooltip）。 */
    DESCRIPTION_FACTORY("description.factory");

    private final String translationKey;

    MekarsLang(String path) {
        this.translationKey = MekArsMod.MODID + "." + path;
    }

    @Override
    public String getTranslationKey() {
        return translationKey;
    }
}
