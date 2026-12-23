package com.jorgen233.mekars.machine.source;

import com.jorgen233.mekars.machine.SideConfigs;
import mekanism.api.RelativeSide;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.ISlotInfo;
import mekanism.common.tile.interfaces.ISideConfiguration;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * 机器的「魔源六面配置」。
 *
 * <p>Mek 的 {@code TransmissionType} 是枚举，无法新增「魔源」这一种，所以这里借 {@link #TYPE}
 * 这一个本机用不到的传输类型当承载槽：面数据、存档、配置卡、客户端同步、点击包全部复用 Mek 的
 * {@code ConfigInfo} 与 {@code PacketSideData}，界面侧只需换成自己的页签外观。</p>
 *
 * <p>两种角色，各自只注册一个模式，面因此只在「该模式 / 无」之间循环：</p>
 * <ul>
 *   <li>{@link #setup} —— 吃魔源的机器：只注册 {@link DataType#INPUT}，没有输出，自动弹出置灰；</li>
 *   <li>{@link #setupOutput} —— 产魔源的机器：只注册 {@link DataType#OUTPUT}，自动弹出可用
 *       （开关状态就是 {@code ConfigInfo#isEjecting}，随侧配置一起存档与同步）。</li>
 * </ul>
 */
public final class SourceFaces {

    /** 承载「魔源」六面配置的传输类型。 */
    public static final TransmissionType TYPE = TransmissionType.CHEMICAL;

    /** 输入角色唯一模式：只接收、不输出、没有实际容器。 */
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

    /** 输出角色唯一模式：只输出、不接收、没有实际容器。 */
    private static final ISlotInfo OUTPUT_ONLY = new ISlotInfo() {
        @Override
        public boolean canInput() {
            return false;
        }

        @Override
        public boolean canOutput() {
            return true;
        }

        @Override
        public boolean isEmpty() {
            return true;
        }
    };

    /**
     * 给「吃魔源」的机器装好六面配置：只注册接收模式、关掉自动弹出、六面默认「接收」。
     *
     * <p>默认全接收与引入这项配置之前的表现一致，老存档与既有自动化不受影响。</p>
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
        SideConfigs.setAllSides(info, DataType.INPUT);
        return info;
    }

    /** 装好输入六面配置，并在面变更时让邻居重新查询能力。 */
    @Nullable
    public static ConfigInfo setup(TileComponentConfig config, BlockEntity owner) {
        ConfigInfo info = setup(config);
        SideConfigs.invalidateCapsOnSourceChange(config, owner);
        return info;
    }

    /**
     * 给「产魔源」的机器装好六面配置：只注册输出模式、打开自动弹出、六面默认「输出」。
     *
     * <p>自动弹出默认关（{@code ConfigInfo#ejecting} 的默认值），玩家在魔源页里自己打开；
     * 面默认「输出」意味着六面都允许被按方向抽取，打开自动弹出后会向六个输出面推源。</p>
     */
    @Nullable
    public static ConfigInfo setupOutput(TileComponentConfig config) {
        ConfigInfo info = config.getConfig(TYPE);
        if (info == null) {
            return null;
        }
        info.addSlotInfo(DataType.OUTPUT, OUTPUT_ONLY);
        info.setCanEject(true);
        SideConfigs.setAllSides(info, DataType.OUTPUT);
        return info;
    }

    /** 装好输出六面配置，并在面变更时让邻居重新查询能力。 */
    @Nullable
    public static ConfigInfo setupOutput(TileComponentConfig config, BlockEntity owner) {
        ConfigInfo info = setupOutput(config);
        SideConfigs.invalidateCapsOnSourceChange(config, owner);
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
        return allowsRole(tile, side, DataType.INPUT);
    }

    /**
     * 某个全局方向是否允许输出魔源，规则与 {@link #allows} 对称：
     * 不带方向一律允许（中继器仍然抽得走），带方向时按面配置判定。
     */
    public static boolean allowsOutput(ISideConfiguration tile, @Nullable Direction side) {
        return allowsRole(tile, side, DataType.OUTPUT);
    }

    private static boolean allowsRole(ISideConfiguration tile, @Nullable Direction side, DataType role) {
        if (side == null) {
            return true;
        }
        ConfigInfo info = tile.getConfig().getConfig(TYPE);
        if (info == null) {
            return true;
        }
        return info.getDataType(RelativeSide.fromDirections(tile.getDirection(), side)) == role;
    }

    /** 这台机器的魔源页是「输出」角色吗（界面据此选标题文案）。 */
    public static boolean isOutputTile(ISideConfiguration tile) {
        ConfigInfo info = tile.getConfig().getConfig(TYPE);
        return info != null && info.getSlotInfo(DataType.OUTPUT) != null;
    }

    private SourceFaces() {
    }
}