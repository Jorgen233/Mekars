package com.jorgen233.mekars.machine.source;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * 创造源罐对机器魔源缓存的锁定规则。
 *
 * <p>创造源罐身上没有 {@code ars_nouveau:block_fill_contents} 组件，无限魔源在方块实体里，
 * 因此只能按物品注册名单独识别。槽里是创造源罐时，机器的魔源缓存上限与余量都锁到
 * {@link Integer#MAX_VALUE}（界面缩写为 {@code 2.1G}）；取出后回落到机器的普通上限。</p>
 */
public final class CreativeSourceJar {

    /** 创造源罐的注册键（按注册名比较，不硬引用 Ars 的物品类）。 */
    private static final ResourceLocation CREATIVE_SOURCE_JAR =
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "creative_source_jar");

    /** 物品在首次用到时才查注册表，避免静态初始化时注册表还没就绪。 */
    @Nullable
    private static Item cachedItem;

    private CreativeSourceJar() {
    }

    /** 物品栈是不是创造源罐。 */
    public static boolean is(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = item();
        return item != null && stack.is(item);
    }

    /**
     * 槽里有创造源罐时把魔源上限锁到 {@code Integer.MAX_VALUE}，
     * 否则返回按 {@code [1, Integer.MAX_VALUE]} 夹紧后的普通上限。
     *
     * @param jar            槽里的物品栈（用于判断是否为创造源罐）
     * @param normalCapacity 没有创造源罐时的普通容量
     */
    public static int lockedCapacity(ItemStack jar, long normalCapacity) {
        if (is(jar)) {
            return Integer.MAX_VALUE;
        }
        return (int) Math.min(Integer.MAX_VALUE, Math.max(1L, normalCapacity));
    }

    @Nullable
    private static Item item() {
        Item cached = cachedItem;
        if (cached == null) {
            cachedItem = cached = BuiltInRegistries.ITEM.get(CREATIVE_SOURCE_JAR);
        }
        return cached;
    }
}
