package com.jorgen233.mekars.machine;

import mekanism.api.RelativeSide;
import mekanism.common.attachments.component.AttachedSideConfig;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.interfaces.ISideConfiguration;
import org.jetbrains.annotations.Nullable;

/**
 * 侧配置在「方块实体 ↔ 物品」之间的搬运辅助。
 *
 * <p>Mek 的物品组件 {@code AttachedSideConfig} 只保存**不是 {@code NONE} 的面**
 * （{@code AttachedSideConfig.create} 会跳过「无」），它假定机器的各面默认就是「无」——
 * Mek 自家机器确实是这么建出来的。本模组的机器为了开箱即用，在构造里把物品六面设成「输入」、
 * 魔源六面设成「接收」、能量六面设成「输入」，于是玩家在界面里把某面调成「无」时，
 * 这个「无」既进不了组件，装回时又会被构造默认值悄悄改回来；六面全调「无」就是「侧配置整个丢失」。</p>
 *
 * <p>所以装回物品组件之前，先把组件里出现过的每一种传输类型的六个面统统清成「无」，
 * 再由 Mek 的 {@code TileComponentConfig#applyImplicitComponents} 把存下来的面写回去。
 * 清空的代价为零：紧接着就会被组件覆盖，组件里没有的面本来就该是「无」。</p>
 */
public final class SideConfigPersistence {

    /**
     * 按「默认全无」的前提重置侧配置，供 {@code applyImplicitComponents} 在调 {@code super} 之前使用。
     *
     * @param attached 物品上的侧配置组件；{@code null} 表示物品没带侧配置，保持构造默认值不动
     * @param tile     目标方块实体
     */
    public static void resetToNoneBeforeApply(@Nullable AttachedSideConfig attached, ISideConfiguration tile) {
        if (attached == null) {
            return;
        }
        for (TransmissionType type : TransmissionType.values()) {
            ConfigInfo info = tile.getConfig().getConfig(type);
            if (info != null && attached.getConfig(type) != null) {
                for (RelativeSide side : RelativeSide.values()) {
                    info.setDataType(DataType.NONE, side);
                }
            }
        }
    }

    /** 从组件的放装入口直接取组件并重置（省掉调用方自己取组件）。 */

    private SideConfigPersistence() {
    }
}