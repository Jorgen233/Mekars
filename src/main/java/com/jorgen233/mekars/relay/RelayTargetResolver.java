package com.jorgen233.mekars.relay;

import com.hollingsworth.arsnouveau.api.source.AbstractSourceMachine;
import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * 折跃型中转器的目标解析：一次查询缓存目标的位置、方块实体与魔源能力 / 机器。
 */
final class RelayTargetResolver {

    record TargetRef(BlockPos pos, @Nullable BlockEntity entity, @Nullable ISourceCap cap,
                     @Nullable AbstractSourceMachine machine) {

        /** 目标是否还能接收（与 Ars 的分流型同样的判定口径）。 */
        boolean canReceive() {
            if (cap != null) {
                return cap.canReceive();
            }
            return machine != null && machine.getSource() < machine.getMaxSource();
        }
    }

    /** 解析指定位置；既没有魔源能力也不是魔源机器时返回 {@code null}。 */
    @Nullable
    static TargetRef resolve(Level level, BlockPos pos) {
        BlockEntity entity = level.getBlockEntity(pos);
        Object capability = level.getCapability(CapabilityRegistry.SOURCE_CAPABILITY, pos, null);
        ISourceCap cap = capability instanceof ISourceCap sourceCap ? sourceCap : null;
        AbstractSourceMachine machine = entity instanceof AbstractSourceMachine sourceMachine ? sourceMachine : null;
        if (cap == null && machine == null) {
            return null;
        }
        return new TargetRef(pos, entity, cap, machine);
    }

    private RelayTargetResolver() {
    }
}
