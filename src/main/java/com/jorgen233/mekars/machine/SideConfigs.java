package com.jorgen233.mekars.machine;

import com.jorgen233.mekars.machine.source.SourceFaces;
import mekanism.api.RelativeSide;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * 侧配置的常用操作辅助。
 */
public final class SideConfigs {

    private SideConfigs() {
    }

    /** 把某一传输类型的六面全部设为同一模式；未声明该类型时忽略。 */
    public static void setAllSides(ConfigInfo info, DataType type) {
        if (info == null) {
            return;
        }
        for (RelativeSide side : RelativeSide.values()) {
            info.setDataType(type, side);
        }
    }

    /** 魔源面配置变化时让邻居重新查询方块能力。 */
    public static void invalidateCapsOnSourceChange(TileComponentConfig config, BlockEntity owner) {
        config.addConfigChangeListener(SourceFaces.TYPE, side -> {
            if (owner.getLevel() != null) {
                owner.getLevel().invalidateCapabilities(owner.getBlockPos());
            }
        });
    }
}
