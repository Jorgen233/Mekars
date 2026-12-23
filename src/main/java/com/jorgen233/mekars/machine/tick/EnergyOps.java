package com.jorgen233.mekars.machine.tick;

import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.common.capabilities.energy.MachineEnergyContainer;

/**
 * 机器能量操作的公共原语。
 */
public final class EnergyOps {

    private EnergyOps() {
    }

    /**
     * 尝试支付一整步能耗。
     *
     * <p>缓存足够时返回实际扣除量；不足时把已抽出的部分回滚并返回 {@code -1}。</p>
     */
    public static long tryConsumeStep(MachineEnergyContainer<?> container, long perTick) {
        long drained = container.extract(perTick, Action.EXECUTE, AutomationType.INTERNAL);
        if (drained < perTick) {
            container.insert(drained, Action.EXECUTE, AutomationType.INTERNAL);
            return -1L;
        }
        return drained;
    }
}
