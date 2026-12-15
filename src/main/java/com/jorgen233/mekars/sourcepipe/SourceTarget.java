package com.jorgen233.mekars.sourcepipe;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import mekanism.api.math.MathUtils;
import mekanism.common.lib.distribution.SplitInfo;
import mekanism.common.lib.distribution.Target;
import org.jetbrains.annotations.NotNull;

/**
 * 网络每 tick 推送魔源时的均分目标。
 */
public final class SourceTarget extends Target<ISourceCap, Integer> {

    public SourceTarget(int expectedSize) {
        super(expectedSize);
    }

    @Override
    protected void acceptAmount(ISourceCap handler, SplitInfo splitInfo, @NotNull Integer resource, long amount) {
        splitInfo.send(handler.receiveSource(MathUtils.clampToInt(amount), false));
    }

    @Override
    protected long simulate(ISourceCap handler, @NotNull Integer resource, long amount) {
        return handler.receiveSource(MathUtils.clampToInt(amount), true);
    }
}
