package com.jorgen233.mekars.machine.enchanting;

import com.jorgen233.mekars.machine.source.SourceItems;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.common.inventory.slot.BasicInventorySlot;
import net.minecraft.world.item.ItemStack;

/**
 * 魔源附魔室的三种槽位。
 *
 * <p>{@link BasicInventorySlot} 的构造器是 protected，所以每类槽位都在这里落一个子类，
 * 由静态工厂方法暴露给机器；谓词统一带 {@link AutomationType}，这样「玩家还能放取、自动化拒收」
 * 可以写在同一个槽位上。</p>
 */
public final class EnchantSlots {

    /** 红格与黄格：每格 1 件，插入不限来源（锁定后由机器另行判定），取出只允许玩家。 */
    public static BasicInventorySlot single(IContentsListener listener, int x, int y) {
        return new SingleSlot(listener, x, y);
    }

    /** 紫框罐槽：只收魔源罐，且只允许玩家手动放取。 */
    public static BasicInventorySlot jar(IContentsListener listener, int x, int y) {
        return new JarSlot(listener, x, y);
    }

    private EnchantSlots() {
    }

    private static class SingleSlot extends BasicInventorySlot {

        private SingleSlot(IContentsListener listener, int x, int y) {
            super(1,
                    (stack, automation) -> !stack.isEmpty(),
                    (stack, automation) -> automation == AutomationType.MANUAL,
                    stack -> !stack.isEmpty(),
                    listener, x, y);
        }
    }

    private static class JarSlot extends BasicInventorySlot {

        private JarSlot(IContentsListener listener, int x, int y) {
            super((stack, automation) -> automation == AutomationType.MANUAL,
                    (stack, automation) -> automation == AutomationType.MANUAL,
                    EnchantSlots::isEnchantingRoomJar,
                    listener, x, y);
        }
    }

    /** 能不能放进罐槽：按 {@code mekars:enchanting_room_jars} 标签判定（含创造源罐）。 */
    public static boolean isEnchantingRoomJar(ItemStack stack) {
        return !stack.isEmpty() && stack.is(SourceItems.ENCHANTING_ROOM_JARS);
    }
}