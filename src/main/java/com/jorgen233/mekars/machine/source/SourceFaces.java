package com.jorgen233.mekars.machine.source;

import mekanism.api.RelativeSide;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.ISlotInfo;
import mekanism.common.tile.interfaces.ISideConfiguration;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/**
 * 机器的「魔源六面配置」。
 *
 * <p>Mek 的 {@code TransmissionType} 是枚举，无法新增「魔源」这一种，所以这里借 {@link #TYPE}
 * 这一个本机用不到的传输类型当承载槽：面数据、存档、配置卡、客户端同步、点击包全部复用 Mek 的
 * {@code ConfigInfo} 与 {@code PacketSideData}，界面侧只需换成自己的页签外观。</p>
 *
 * <p>只注册 {@link DataType#INPUT} 一种模式：面模式在 {@code NONE ↔ INPUT} 之间循环，天然没有输出；
 * 同时关掉自动弹出，界面里那枚按钮会照常显示但呈灰色不可点。</p>
 */
public final class SourceFaces {

    /** 承载「魔源」六面配置的传输类型。 */
    public static final TransmissionType TYPE = TransmissionType.CHEMICAL;

    /** 唯一模式：只接收、不输出、没有实际容器。 */
    private static final ISlotInfo INPUT_ONLY = new ISlotInfo() {
        @Override
        public boolean canInput() {
            return true;
        }

        @Override
        public boolean canOutput() {
            return false;
        }

        @Override
        public boolean isEmpty() {
            return true;
        }
    };

    /**
     * 在机器的侧配置组件上装好魔源六面配置。
     *
     * <p>六面默认「接收」，与引入这项配置之前「各个面都能收魔源」的表现一致，老存档与既有自动化不受影响。</p>
     *
     * @return 该传输类型的 {@link ConfigInfo}；方块类型没有声明这一类型时返回 {@code null}
     */
    @Nullable
    public static ConfigInfo setup(TileComponentConfig config) {
        ConfigInfo info = config.getConfig(TYPE);
        if (info == null) {
            return null;
        }
        info.addSlotInfo(DataType.INPUT, INPUT_ONLY);
        info.setCanEject(false);
        for (RelativeSide side : RelativeSide.values()) {
            info.setDataType(DataType.INPUT, side);
        }
        return info;
    }

    /**
     * 某个全局方向是否允许接收魔源。
     *
     * <p>{@code side == null} 表示调用方不区分面，<b>一律允许</b>：Ars 的中继器与分流器就是这么问的，
     * 它们本来就与面无关，六面全关也照常能灌源。六面配置只约束带方向的查询（按面取能力的自动化、
     * ArsEng 的 ME 源导出等）。</p>
     */
    public static boolean allows(ISideConfiguration tile, @Nullable Direction side) {
        if (side == null) {
            return true;
        }
        ConfigInfo info = tile.getConfig().getConfig(TYPE);
        if (info == null) {
            return true;
        }
        return info.getDataType(RelativeSide.fromDirections(tile.getDirection(), side)) == DataType.INPUT;
    }

    private SourceFaces() {
    }
}