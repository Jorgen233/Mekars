package com.jorgen233.mekars.sourcepipe;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import net.minecraft.util.Mth;

import java.util.function.IntSupplier;

/**
 * 魔源管道用的整数缓冲。
 *
 * <p>魔源只有数量没有种类，所以这里只保留「量 / 容量」两个值。容量可以由外部动态提供：
 * 单根管道给自身档位容量，网络给「所有成员管道容量之和」，这样网络扩容或缩容后
 * 同一个缓冲实例就能立刻反映新的容量。</p>
 *
 * <p>实现 {@link ISourceCap} 只是为了复用魔源能力语义（模拟 / 执行、按量收放），
 * 管道对外暴露的能力由 {@link SourcePipeCap} 按面做门控。</p>
 */
public final class SourceTank implements ISourceCap {

    private final IntSupplier capacity;
    private final Runnable onChanged;
    private int source;

    public SourceTank(IntSupplier capacity, Runnable onChanged) {
        this.capacity = capacity;
        this.onChanged = onChanged;
    }

    @Override
    public boolean canAcceptSource(int amount) {
        return receiveSource(amount, true) > 0;
    }

    @Override
    public boolean canProvideSource(int amount) {
        return extractSource(amount, true) > 0;
    }

    @Override
    public int getMaxExtract() {
        return getCapacity();
    }

    @Override
    public int getMaxReceive() {
        return getCapacity();
    }

    @Override
    public int getSource() {
        return source;
    }

    @Override
    public int getSourceCapacity() {
        return getCapacity();
    }

    @Override
    public void setSource(int value) {
        int clamped = Mth.clamp(value, 0, getCapacity());
        if (clamped != source) {
            source = clamped;
            onChanged.run();
        }
    }

    /**
     * 管道容量由档位或网络成员决定，不能被能力调用方修改。
     */
    @Override
    public void setMaxSource(int value) {
    }

    @Override
    public int receiveSource(int amount, boolean simulate) {
        if (amount <= 0) {
            return 0;
        }
        int received = Math.min(amount, getNeeded());
        if (received > 0 && !simulate) {
            source += received;
            onChanged.run();
        }
        return received;
    }

    @Override
    public int extractSource(int amount, boolean simulate) {
        if (amount <= 0) {
            return 0;
        }
        int extracted = Math.min(amount, source);
        if (extracted > 0 && !simulate) {
            source -= extracted;
            onChanged.run();
        }
        return extracted;
    }

    public int getCapacity() {
        return Math.max(0, capacity.getAsInt());
    }

    public int getNeeded() {
        return Math.max(0, getCapacity() - source);
    }

    public boolean isEmpty() {
        return source <= 0;
    }

    public void setEmpty() {
        if (source != 0) {
            source = 0;
            onChanged.run();
        }
    }
}
