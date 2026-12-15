package com.jorgen233.mekars.sourcepipe;

import mekanism.common.lib.transmitter.ConnectionType;
import mekanism.common.upgrade.transmitter.TransmitterUpgradeData;

/**
 * 魔源管道的合金升级数据：红石开关、六面连接类型与本管道携带的魔源量。
 */
public class SourcePipeUpgradeData extends TransmitterUpgradeData {

    public final int contents;

    public SourcePipeUpgradeData(boolean redstoneReactive, ConnectionType[] connectionTypes, int contents) {
        super(redstoneReactive, connectionTypes);
        this.contents = contents;
    }
}
