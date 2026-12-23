package com.jorgen233.mekars.machine.source;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import mekanism.common.tile.interfaces.ISideConfiguration;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * 魔源能力实现中的公共小工具：按面能力外壳、接收判断与写入夹紧。
 */
public final class SourceCaps {

    private SourceCaps() {
    }

    /** 输入角色的按面能力；面配置不是「接收」时返回 {@code null}，{@code side == null} 始终放行。 */
    @Nullable
    public static ISourceCap inputCapForSide(ISideConfiguration owner, ISourceCap delegate, @Nullable Direction side) {
        return SourceFaces.allows(owner, side) ? new SidedSourceCap(delegate, owner, side) : null;
    }

    /** 输出角色的按面能力；面配置不是「输出」时返回 {@code null}，{@code side == null} 始终放行。 */
    @Nullable
    public static ISourceCap outputCapForSide(ISideConfiguration owner, ISourceCap delegate, @Nullable Direction side) {
        return SourceFaces.allowsOutput(owner, side) ? SidedSourceCap.output(delegate, owner, side) : null;
    }

    /** 消费方的接收判断：单次量必须为正且有剩余空间。 */
    public static boolean accept(int current, int capacity, int amount) {
        return amount > 0 && current < capacity;
    }

    /**
     * 把写入值夹紧到 {@code [0, capacity]}；与当前值不同时写入并返回 {@code true}。
     */
    public static boolean clampSet(IntSupplier current, IntConsumer setter, int value, int capacity) {
        int clamped = Mth.clamp(value, 0, capacity);
        if (clamped != current.getAsInt()) {
            setter.accept(clamped);
            return true;
        }
        return false;
    }
}
