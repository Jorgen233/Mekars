package com.jorgen233.mekars.machine.source;

import com.hollingsworth.arsnouveau.common.items.data.BlockFillContents;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.jorgen233.mekars.sourcejar.SourceJarTier;
import net.minecraft.world.item.ItemStack;

/**
 * 读取 / 写入物品上的 {@code ars_nouveau:block_fill_contents} 魔源存量。
 *
 * <p>统一处理空栈、缺少组件与负值截断，避免各处重复操作数据组件。</p>
 */
public final class SourceJarContents {

    private SourceJarContents() {
    }

    /** 物品里现存的魔源量；空栈或没有该数据组件时为 0。 */
    public static int get(ItemStack stack) {
        if (stack.isEmpty() || !stack.has(DataComponentRegistry.BLOCK_FILL_CONTENTS)) {
            return 0;
        }
        return Math.max(0, BlockFillContents.get(stack));
    }

    /** 把物品的魔源存量改写成 {@code amount}（就地改数据组件，物品本身保留）。 */
    public static void set(ItemStack stack, int amount) {
        if (stack.isEmpty()) {
            return;
        }
        stack.set(DataComponentRegistry.BLOCK_FILL_CONTENTS, new BlockFillContents(Math.max(0, amount)));
    }

    /**
     * 向普通源罐里加入最多 {@code amount} 点魔源，受罐容量限制。
     *
     * @return 实际写入的量；空栈、创造源罐或已满时为 0
     */
    public static int add(ItemStack jar, int amount) {
        if (jar.isEmpty() || amount <= 0 || CreativeSourceJar.is(jar)) {
            return 0;
        }
        int current = get(jar);
        int moved = Math.min(amount, Math.max(0, SourceJarTier.capacityOf(jar) - current));
        if (moved <= 0) {
            return 0;
        }
        set(jar, current + moved);
        return moved;
    }

    /**
     * 从普通源罐里取出最多 {@code amount} 点魔源。
     *
     * <p>抽空后仍写入 0（保留组件），不调用 {@link #clear}。</p>
     *
     * @return 实际取出的量；空栈、创造源罐或已空时为 0
     */
    public static int take(ItemStack jar, int amount) {
        if (jar.isEmpty() || amount <= 0 || CreativeSourceJar.is(jar)) {
            return 0;
        }
        int current = get(jar);
        int taken = Math.min(current, amount);
        if (taken <= 0) {
            return 0;
        }
        set(jar, current - taken);
        return taken;
    }

    /** 直接移除魔源存量组件（与写入 0 区分）。 */
    public static void clear(ItemStack stack) {
        if (!stack.isEmpty()) {
            stack.remove(DataComponentRegistry.BLOCK_FILL_CONTENTS);
        }
    }
}
