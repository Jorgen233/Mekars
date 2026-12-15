package com.jorgen233.mekars.sourcepipe;

import mekanism.common.block.transmitter.BlockLargeTransmitter;
import mekanism.common.content.blocktype.BlockTypeTile;

/**
 * 魔源管道方块。
 *
 * <p>行为完全继承 Mek 的大号管道；单独建类是为了让 Jade 的方块级注册只命中本模组的管道，
 * 不会覆盖到 Mek 自己的大号管道。</p>
 */
public class SourcePipeBlock extends BlockLargeTransmitter<SourcePipeTile> {

    public SourcePipeBlock(BlockTypeTile<SourcePipeTile> type) {
        super(type);
    }
}
