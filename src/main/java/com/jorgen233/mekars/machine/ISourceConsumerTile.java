package com.jorgen233.mekars.machine;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.jorgen233.mekars.machine.source.SourceCache;
import com.jorgen233.mekars.machine.source.SourceCaps;
import mekanism.common.tile.interfaces.IHasDumpButton;
import mekanism.common.tile.interfaces.ISideConfiguration;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/**
 * 本模组「消费魔源」机器的公共魔源能力。
 *
 * <p>魔源缓存统一委托 {@link SourceCache}，六面配置按「接收 / 无」判定；单次接收上限与
 * {@code canAcceptSource} / {@code setMaxSource} 的机器差异由实现类覆写。</p>
 */
public interface ISourceConsumerTile extends ISourceCap, ISourceMachine, IHasDumpButton, ISideConfiguration {

    /** 本机的魔源缓存控制器。 */
    SourceCache sourceCache();

    /** 单次接收的魔源上限（至少为 1）。 */
    int sourceMaxReceive();

    @Override
    default int getSource() {
        return sourceCache().getSource();
    }

    @Override
    default int getSourceCapacity() {
        return sourceCache().getCapacity();
    }

    @Override
    default int getMaxSource() {
        return getSourceCapacity();
    }

    /** 写入魔源缓存（服务端越界自动夹紧，客户端只做镜像）。 */
    @Override
    default void setSource(int value) {
        sourceCache().setSource(value);
    }

    @Override
    default int getMaxReceive() {
        return sourceMaxReceive();
    }

    @Override
    default int receiveSource(int amount, boolean simulate) {
        return sourceCache().receive(amount, sourceMaxReceive(), simulate);
    }

    @Override
    default int getMaxExtract() {
        return 0;
    }

    @Override
    default boolean canProvideSource(int amount) {
        return false;
    }

    @Override
    default boolean canReceive() {
        return true;
    }

    @Override
    default boolean canExtract() {
        return false;
    }

    @Override
    default int extractSource(int amount, boolean simulate) {
        return 0;
    }

    /** 界面上的 DUMP 按钮：把魔源缓存清零。 */
    @Override
    default void dump() {
        sourceCache().dump();
    }

    @Override
    default boolean canAcceptSource(int amount) {
        return SourceCaps.accept(sourceCache().getSource(), sourceCache().getCapacity(), amount);
    }

    @Override
    default void setMaxSource(int value) {
        // 容量由配置与罐槽决定，只夹紧当前值
        sourceCache().setSource(Math.min(sourceCache().getSource(), Math.max(0, value)));
    }

    /**
     * 按面取魔源能力：该面被设为「无」时返回 {@code null}；不区分面的查询（{@code side == null}）一律放行。
     */
    @Nullable
    default ISourceCap getSourceCapForSide(@Nullable Direction side) {
        return SourceCaps.inputCapForSide(this, this, side);
    }
}
