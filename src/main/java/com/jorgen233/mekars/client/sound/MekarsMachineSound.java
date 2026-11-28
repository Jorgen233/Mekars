package com.jorgen233.mekars.client.sound;

import mekanism.api.Upgrade;
import mekanism.client.sound.SoundHandler;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.block.attribute.AttributeSound;
import mekanism.common.config.MekanismConfig;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * 机器运转声的客户端调度：每台机器最多一个实例，机器停止工作就立刻停声。
 *
 * <p>规则很朴素，就是为了不重蹈 Mek 那边的覆辙：</p>
 * <ul>
 *   <li>机器在跑、且还没有实例在放 → 建一个；</li>
 *   <li><b>已经有实例在放 → 直接丢弃这次请求</b>，绝不叠加；</li>
 *   <li>机器不跑了（红石关闭、没料、没电、被拆）→ 立刻停掉并移除；</li>
 *   <li>机器被拆 / 区块卸载 → 实例自己在 {@link MekarsTileSound#tick()} 里收尾。</li>
 * </ul>
 *
 * <p>声音的一切可感知属性与 Mek 富集仓一致：音频文件、音量基准、`SoundSource.BLOCKS`、
 * 衰减距离都来自 {@code assets/mekars/sounds.json} 与方块上的 {@link AttributeSound}；
 * 音量同样受 Mek 客户端的机器音效开关与基础音量控制，消音升级满级同样静音。</p>
 *
 * <p>不直接用 {@link SoundHandler#startTileSound} 的原因见 {@link MekarsTileSound} 的类注释：
 * 它返回的是从一张永远为空的表里读出来的 {@code null}，导致调用方既不保存实例也不会去停止。</p>
 */
public final class MekarsMachineSound {

    /** 正在播放的实例，按方块坐标索引：同一坐标永远只有一个。 */
    private static final Map<BlockPos, MekarsTileSound> PLAYING = new HashMap<>();

    /**
     * 每客户端 tick 调一次（由各机器方块的 {@code onUpdateClient} 驱动）。
     */
    public static void tick(TileEntityMekanism tile) {
        Minecraft minecraft = Minecraft.getInstance();
        BlockPos pos = tile.getBlockPos();
        MekarsTileSound playing = PLAYING.get(pos);

        if (!shouldPlay(tile)) {
            if (playing != null) {
                minecraft.getSoundManager().stop(playing);
                PLAYING.remove(pos);
            }
            return;
        }
        // 还在放就直接丢弃新请求：不叠加、不重启
        if (playing != null) {
            if (!playing.isStopped() && minecraft.getSoundManager().isActive(playing)) {
                return;
            }
            PLAYING.remove(pos);
        }
        SoundEvent event = soundEvent(tile);
        if (event == null) {
            return;
        }
        float volume = tile.getInitialVolume() * MekanismConfig.client.baseSoundVolume.get();
        MekarsTileSound sound = new MekarsTileSound(event, pos, volume);
        PLAYING.put(pos, sound);
        minecraft.getSoundManager().play(sound);
    }

    private static boolean shouldPlay(TileEntityMekanism tile) {
        if (tile.isRemoved() || !tile.getActive()) {
            return false;
        }
        if (!MekanismConfig.client.enableMachineSounds.get()) {
            return false;
        }
        // 消音升级满级 = 完全静音，与 Mek 机器一致
        return !(tile.supportsUpgrade(Upgrade.MUFFLING)
                && tile.getComponent().getUpgrades(Upgrade.MUFFLING) >= Upgrade.MUFFLING.getMax());
    }

    private static SoundEvent soundEvent(TileEntityMekanism tile) {
        AttributeSound attribute = Attribute.get(tile.getBlockState(), AttributeSound.class);
        return attribute == null ? null : attribute.getSound().get();
    }

    private MekarsMachineSound() {
    }
}