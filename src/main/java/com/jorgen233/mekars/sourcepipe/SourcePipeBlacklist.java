package com.jorgen233.mekars.sourcepipe;

import com.hollingsworth.arsnouveau.setup.registry.BlockRegistry;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * 魔源管道不连接的方块黑名单。
 *
 * <p>管道的连接规则是「相邻面返回 {@code ISourceCap} 就连接」，但有些方块只接收、不吐出：
 * Ars 灌注室（{@code ars_nouveau:imbuement_chamber}）的内部魔源缓存虽然容量很大并且确实会保存魔源，
 * 但它的 {@code maxExtract} 为 0、{@code canProvideSource} 恒为 false。若正常连接，网络每 tick
 * 会把共享缓冲里的魔源全部推给它，之后再也抽不回来。因此这类单向方块在管道侧直接排除。</p>
 *
 * <p>方块引用延迟到运行时再取，避免在注册阶段初始化 Ars 的方块对象。</p>
 */
public final class SourcePipeBlacklist {

    private static volatile Set<Block> blacklistedBlocks;

    private SourcePipeBlacklist() {
    }

    private static Set<Block> blacklistedBlocks() {
        Set<Block> blocks = blacklistedBlocks;
        if (blocks == null) {
            blocks = Set.of(BlockRegistry.IMBUEMENT_BLOCK.get());
            blacklistedBlocks = blocks;
        }
        return blocks;
    }

    public static boolean isBlacklisted(@Nullable BlockEntity blockEntity) {
        return blockEntity != null && blacklistedBlocks().contains(blockEntity.getBlockState().getBlock());
    }
}
