package com.jorgen233.mekars.sourcepipe;

import com.jorgen233.mekars.Config;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * 魔源管道不连接的方块黑名单。
 *
 * <p>管道的连接规则是「相邻面返回 {@code ISourceCap} 就连接」，但有些方块只接收、不吐出：
 * Ars 灌注室（{@code ars_nouveau:imbuement_chamber}）的内部魔源缓存虽然容量很大并且确实会保存魔源，
 * 但它的 {@code maxExtract} 为 0、{@code canProvideSource} 恒为 false。若正常连接，网络每 tick
 * 会把共享缓冲里的魔源全部推给它，之后再也抽不回来。因此这类单向方块在管道侧直接排除。</p>
 *
 * <p>黑名单的默认值包含 Ars 灌注室，但实际内容由 COMMON 配置 {@code sourcePipeBlacklist}
 * 决定；整合包作者可以按方块注册名增删。</p>
 */
public final class SourcePipeBlacklist {

    private SourcePipeBlacklist() {
    }

    public static boolean isBlacklisted(@Nullable BlockEntity blockEntity) {
        if (blockEntity == null) {
            return false;
        }
        Block block = blockEntity.getBlockState().getBlock();
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        return id != null && Config.sourcePipeBlacklist.contains(id);
    }
}
