package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import mekanism.common.registration.impl.SoundEventDeferredRegister;
import mekanism.common.registration.impl.SoundEventRegistryObject;
import net.minecraft.sounds.SoundEvent;

/**
 * 本模组的声音事件。
 *
 * <p>机器运转声完全复用 Mek 富集仓的音频（{@code mekanism:tile/enrichment_chamber}，见
 * {@code assets/mekars/sounds.json}），这里**每个机族注册一个自己的事件**，唯一目的就是让隐藏字幕能说出是哪台机器：</p>
 *
 * <ul>
 *   <li>字幕文本来自 sounds.json 里每个事件的 {@code subtitle} 键，而不是「用了哪个音频文件」；</li>
 *   <li>因此直接复用 Mek 的 {@code mekanism:tile.machine.enrichment_chamber} 会让字幕显示 Mek 的
 *       「富集仓嗡嗡作响」，必须注册自己的事件才能换成我们的文案。</li>
 * </ul>
 *
 * <p>播放逻辑不需要写一行代码：方块类型挂 {@code AttributeSound}，Mek 的 {@code TileEntityMekanism}
 * 会在机器 {@code getActive()} 为真时于客户端自动循环播放，并跟随 Mek 的机器音效开关、基础音量与消音升级。</p>
 */
public final class ModSoundEvents {

    public static final SoundEventDeferredRegister SOUND_EVENTS = new SoundEventDeferredRegister(MekArsMod.MODID);

    /** 魔源发电机（含后续若有发电机变体）。 */
    public static final SoundEventRegistryObject<SoundEvent> MACHINE_GENERATOR = SOUND_EVENTS.register("machine.generator");
    /** 灌注机与四档灌注工厂。 */
    public static final SoundEventRegistryObject<SoundEvent> MACHINE_IMBUEMENT = SOUND_EVENTS.register("machine.imbuement");
    /** 提炼机与四档提炼工厂。 */
    public static final SoundEventRegistryObject<SoundEvent> MACHINE_CONVERTER = SOUND_EVENTS.register("machine.converter");
    /** 附魔室与四档附魔工厂。 */
    public static final SoundEventRegistryObject<SoundEvent> MACHINE_ENCHANTING = SOUND_EVENTS.register("machine.enchanting");
    /** 德格米模拟仓与四档模拟工厂。 */
    public static final SoundEventRegistryObject<SoundEvent> MACHINE_DRYGMY = SOUND_EVENTS.register("machine.drygmy");

    private ModSoundEvents() {
    }
}