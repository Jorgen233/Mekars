package com.jorgen233.mekars.machine.drygmy;

import mekanism.api.IContentsListener;
import mekanism.common.inventory.slot.BasicInventorySlot;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * 德格米机器的「生物罐」输入槽。
 *
 * <p>只接受 Ars Nouveau 的 {@code ars_nouveau:mob_jar}（空罐也算，空罐只是不产出），
 * 每格最多 1 个，作为**催化剂**不被消耗。按注册键判断而不是硬引用物品类，
 * 这样整合包里替换 / 扩展罐子的模组也能兼容。</p>
 */
public final class DrygmyJarSlot {

    /** Ars 生物罐的注册键。 */
    private static final ResourceLocation MOB_JAR = ResourceLocation.fromNamespaceAndPath("ars_nouveau", "mob_jar");

    /** 该物品是不是 Ars 生物罐（不限是否有生物）。 */
    public static boolean isMobJar(ItemStack stack) {
        return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(MOB_JAR);
    }

    /** 建一个只收生物罐、上限 1 个的槽。 */
    public static BasicInventorySlot create(IContentsListener listener, int x, int y) {
        return BasicInventorySlot.at(DrygmyJarSlot::isMobJar, listener, x, y, 1);
    }

    private DrygmyJarSlot() {
    }
}