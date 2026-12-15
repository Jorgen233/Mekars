package com.jorgen233.mekars.sourcepipe;

import mekanism.api.math.MathUtils;
import mekanism.common.lib.distribution.SplitInfo;
import mekanism.common.lib.distribution.Target;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;

/**
 * 网络拆开 / 卸载 / 升级前把共享魔源按各管道容量上限分摊到每根管道的 {@code saveShare}。
 */
public final class SourcePipeSaveTarget extends Target<SourcePipeSaveTarget.SaveHandler, Integer> {

    public SourcePipeSaveTarget(Collection<SourcePipe> transmitters) {
        super(transmitters.size());
        for (SourcePipe transmitter : transmitters) {
            addHandler(new SaveHandler(transmitter));
        }
    }

    @Override
    protected void acceptAmount(SaveHandler handler, SplitInfo splitInfo, @NotNull Integer resource, long amount) {
        handler.acceptAmount(splitInfo, MathUtils.clampToInt(amount));
    }

    @Override
    protected long simulate(SaveHandler handler, @NotNull Integer resource, long amount) {
        return handler.simulate(MathUtils.clampToInt(amount));
    }

    public void saveShare() {
        for (SaveHandler handler : handlers) {
            handler.saveShare();
        }
    }

    public static final class SaveHandler {

        private int currentStored;
        private final SourcePipe transmitter;

        public SaveHandler(SourcePipe transmitter) {
            this.transmitter = transmitter;
        }

        protected void acceptAmount(SplitInfo splitInfo, int amount) {
            int accepted = Math.min(amount, MathUtils.clampToInt(transmitter.getCapacity() - (long) currentStored));
            currentStored += accepted;
            splitInfo.send(accepted);
        }

        protected int simulate(int amount) {
            return Math.min(amount, MathUtils.clampToInt(transmitter.getCapacity() - (long) currentStored));
        }

        protected void saveShare() {
            if (currentStored != transmitter.saveShare) {
                transmitter.saveShare = currentStored;
                transmitter.getTransmitterTile().markForSave();
            }
        }
    }
}
