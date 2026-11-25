package com.jorgen233.mekars.machine.source;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import mekanism.api.RelativeSide;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.interfaces.ISideConfiguration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * 魔源主动推送：把机器缓存里的魔源按「输出面 + 自动弹出」推到相邻方块。
 *
 * <p>Mek 的弹出组件只管物品 / 化学 / 流体 / 能量这些它自己认识的传输类型，魔源是 Ars 的整数资源，
 * 所以自己写一份。判定复用侧配置里的承载类型 {@link SourceFaces#TYPE}：</p>
 * <ul>
 *   <li>面设成「输出」才推，其它面一律跳过；</li>
 *   <li>{@code ConfigInfo#isEjecting()} 为 {@code false}（界面里的自动弹出关着）时整体不动；</li>
 *   <li>目标方块通过 Ars 的 {@code SOURCE_CAPABILITY} 取能力，取不到就跳过。</li>
 * </ul>
 *
 * <p>每个面每 tick 最多推 {@code rate}，返回值是「推完之后本机还剩多少」，
 * 调用方据此决定要不要标脏。</p>
 */
public final class SourceEjector {

    /**
     * 尝试把本机的 {@code amount} 点魔源推给输出面相邻的方块。
     *
     * @param level 所在世界（客户端直接返回原值，不做任何事）
     * @param pos   机器位置
     * @param owner 机器自身（读朝向与侧配置）
     * @param amount 本机当前魔源
     * @param rate   每个面每 tick 的推送上限
     * @return 推送之后本机剩余的魔源
     */
    public static int push(Level level, BlockPos pos, ISideConfiguration owner, int amount, int rate) {
        if (amount <= 0 || level == null || level.isClientSide) {
            return amount;
        }
        ConfigInfo info = owner.getConfig().getConfig(SourceFaces.TYPE);
        if (info == null || !info.canEject() || !info.isEjecting()) {
            return amount;
        }
        int remaining = amount;
        int perFace = Math.max(1, rate);
        for (RelativeSide side : RelativeSide.values()) {
            if (remaining <= 0) {
                break;
            }
            if (info.getDataType(side) != DataType.OUTPUT) {
                continue;
            }
            Direction direction = side.getDirection(owner.getDirection());
            // 目标方块是从「朝向我们的那一面」被访问的，所以能力上下文要取反方向
            ISourceCap target = level.getCapability(CapabilityRegistry.SOURCE_CAPABILITY,
                    pos.relative(direction), direction.getOpposite());
            if (target == null) {
                continue;
            }
            int moved = target.receiveSource(Math.min(remaining, perFace), false);
            if (moved > 0) {
                remaining -= moved;
            }
        }
        return remaining;
    }

    private SourceEjector() {
    }
}