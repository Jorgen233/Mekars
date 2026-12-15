package com.jorgen233.mekars.sourcepipe;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import mekanism.common.lib.transmitter.ConnectionType;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/**
 * 绑定到管道某个面的魔源能力。
 *
 * <p>按面的连接类型决定可收 / 可抽：{@code NORMAL} / {@code PULL} 可收，
 * {@code NORMAL} / {@code PUSH} 可抽，{@code NONE} 都不可；红石激活时全部关闭。
 * 每次调用都重新读取当前状态，因此邻方即使还持有旧引用也不会绕过门控。</p>
 */
public final class SourcePipeCap implements ISourceCap {

    private final SourcePipe pipe;
    @Nullable
    private final Direction side;

    public SourcePipeCap(SourcePipe pipe, @Nullable Direction side) {
        this.pipe = pipe;
        this.side = side;
    }

    /** 这个面当前是否处于打开状态（只用于 setSource 等与方向无关的写入）。 */
    private boolean isOpen() {
        if (pipe.isRedstoneActivated()) {
            return false;
        }
        return side == null || pipe.getConnectionTypeRaw(side) != ConnectionType.NONE;
    }

    private boolean faceCanReceive() {
        if (pipe.isRedstoneActivated()) {
            return false;
        }
        return side == null || pipe.getConnectionTypeRaw(side).canAccept();
    }

    private boolean faceCanExtract() {
        if (pipe.isRedstoneActivated()) {
            return false;
        }
        return side == null || pipe.getConnectionTypeRaw(side).canSendTo();
    }

    @Override
    public boolean canAcceptSource(int amount) {
        return faceCanReceive() && pipe.canAcceptSource(amount);
    }

    @Override
    public boolean canProvideSource(int amount) {
        return faceCanExtract() && pipe.canProvideSource(amount);
    }

    @Override
    public int getMaxExtract() {
        return faceCanExtract() ? pipe.getMaxExtract() : 0;
    }

    @Override
    public int getMaxReceive() {
        return faceCanReceive() ? pipe.getMaxReceive() : 0;
    }

    @Override
    public int getSource() {
        return isOpen() ? pipe.getSource() : 0;
    }

    @Override
    public int getSourceCapacity() {
        return isOpen() ? pipe.getSourceCapacity() : 0;
    }

    @Override
    public void setSource(int value) {
        if (isOpen()) {
            pipe.setSource(value);
        }
    }

    @Override
    public void setMaxSource(int value) {
    }

    @Override
    public int receiveSource(int amount, boolean simulate) {
        return faceCanReceive() ? pipe.receiveSource(amount, simulate) : 0;
    }

    @Override
    public int extractSource(int amount, boolean simulate) {
        return faceCanExtract() ? pipe.extractSource(amount, simulate) : 0;
    }
}
