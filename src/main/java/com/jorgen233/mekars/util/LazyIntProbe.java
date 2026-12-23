package com.jorgen233.mekars.util;

import com.jorgen233.mekars.MekArsMod;
import org.jetbrains.annotations.Nullable;

import java.util.function.IntFunction;
import java.util.function.IntSupplier;

/**
 * 惰性整数探针：首次读取时探测并缓存，异常时回退到给定常量。
 *
 * <p>使用 {@code volatile} + 双重检查保证多线程只探测、只记录一次；结果至少为 1。</p>
 */
public final class LazyIntProbe {

    private final String label;
    private final int fallback;
    private final IntSupplier probe;
    @Nullable
    private final IntFunction<String> successLog;
    /** 探测结果；0 表示尚未探测。 */
    private volatile int value;

    public LazyIntProbe(String label, int fallback, IntSupplier probe) {
        this(label, fallback, probe, null);
    }

    /**
     * @param successLog 可选的探测成功日志（参数为最终值），用于输出各档派生值
     */
    public LazyIntProbe(String label, int fallback, IntSupplier probe, @Nullable IntFunction<String> successLog) {
        this.label = label;
        this.fallback = fallback;
        this.probe = probe;
        this.successLog = successLog;
    }

    /** 取缓存值；首次调用时执行探针，失败则回退并记录一次日志。 */
    public int get() {
        int cached = value;
        if (cached > 0) {
            return cached;
        }
        synchronized (this) {
            if (value <= 0) {
                int detected;
                try {
                    detected = probe.getAsInt();
                } catch (RuntimeException e) {
                    MekArsMod.LOGGER.warn("无法读取 {}，回退到 {}", label, fallback, e);
                    detected = fallback;
                }
                value = Math.max(1, detected);
                if (successLog != null) {
                    MekArsMod.LOGGER.info(successLog.apply(value));
                } else {
                    MekArsMod.LOGGER.info("{} = {}", label, value);
                }
            }
            return value;
        }
    }
}
