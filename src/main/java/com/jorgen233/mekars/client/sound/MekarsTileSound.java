package com.jorgen233.mekars.client.sound;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * 机器运转声实例：一台机器**只会有一个**，由 {@link MekarsMachineSound} 创建与停止。
 *
 * <p>声音本身与 Mek 富集仓完全一致（同一个音频文件、同一套 sounds.json 参数、同一个字幕键），
 * 这里只负责生命周期：方块还在就一直循环，方块没了就自己收尾——绝不留下停不掉的实例。</p>
 *
 * <p>为什么要自己写：Mek 10.7.19.85 的 {@code SoundHandler.startTileSound} 把实例播出去之后，
 * 回头去 {@code soundMap} 里取，而那个 map 只有 {@code onTilePlaySound} 会写 → 取回来的是 {@code null}，
 * 于是 {@code TileEntityMekanism.activeSound} 永远是 {@code null}：既不会去停，也会在 20 tick 后
 * 再建一个新的，声音层层叠加且永不停止。</p>
 */
public class MekarsTileSound extends AbstractTickableSoundInstance {

    private final BlockPos pos;

    public MekarsTileSound(SoundEvent event, BlockPos pos, float volume) {
        super(event, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.pos = pos;
        this.looping = true;
        this.relative = false;
        this.attenuation = SoundInstance.Attenuation.LINEAR;
        this.x = pos.getX() + 0.5D;
        this.y = pos.getY() + 0.5D;
        this.z = pos.getZ() + 0.5D;
        this.volume = volume;
    }

    @Override
    public void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        // 方块被拆 / 区块卸载 / 退回主菜单：实例自己收尾，不依赖机器那边有没有人记得停
        if (minecraft.level == null || minecraft.level.getBlockEntity(pos) == null) {
            stop();
        }
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    public BlockPos pos() {
        return pos;
    }
}