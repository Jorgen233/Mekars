package com.jorgen233.mekars.machine.slot;

import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 机器物品组件（{@code mekanism:items}）按槽位角色搬运内容的公共工具。
 *
 * <p>同一角色的槽位按顺序一一对应：源角色多出来的内容丢弃，目标角色多出来的槽位留空；
 * 源或目标下标越界、空栈都跳过。</p>
 */
public final class SlotRoleMapper {

    private SlotRoleMapper() {
    }

    /** 一组按顺序一一对应的目标槽位与源槽位下标。 */
    public record Role(List<Integer> target, List<Integer> source) {
    }

    /** 生成从 {@code start} 开始、共 {@code count} 个的连续下标。 */
    public static List<Integer> range(int start, int count) {
        List<Integer> list = new ArrayList<>(Math.max(0, count));
        for (int i = 0; i < count; i++) {
            list.add(start + i);
        }
        return list;
    }

    /** 所有角色里出现过的最大槽位下标；没有任何下标时返回 {@code -1}。 */
    @SafeVarargs
    public static int maxIndex(List<Integer>... roles) {
        int max = -1;
        for (List<Integer> role : roles) {
            for (int index : role) {
                max = Math.max(max, index);
            }
        }
        return max;
    }

    /** 按角色搬运槽位内容，不校验源列表长度。 */
    public static List<ItemStack> remap(int targetTotal, List<Role> roles, List<ItemStack> contents) {
        List<ItemStack> mapped = empty(targetTotal);
        copyRoles(mapped, roles, contents);
        return mapped;
    }

    /**
     * 按角色搬运槽位内容，但要求源列表长度严格等于 {@code expectedSourceTotal}。
     *
     * <p>长度不符时视为源内容不可用，返回与目标槽位数等长的全空列表。</p>
     */
    public static List<ItemStack> remapExact(int targetTotal, int expectedSourceTotal, List<Role> roles,
                                             List<ItemStack> contents) {
        List<ItemStack> mapped = empty(targetTotal);
        if (contents.size() == expectedSourceTotal) {
            copyRoles(mapped, roles, contents);
        }
        return mapped;
    }

    /** 把一组角色里的非空物品复制到目标列表。 */
    public static void copyRole(List<ItemStack> target, List<Integer> targetRole, List<ItemStack> source,
                                List<Integer> sourceRole) {
        int count = Math.min(targetRole.size(), sourceRole.size());
        for (int i = 0; i < count; i++) {
            int fromIndex = sourceRole.get(i);
            if (fromIndex < 0 || fromIndex >= source.size()) {
                continue;
            }
            ItemStack stack = source.get(fromIndex);
            if (stack.isEmpty()) {
                continue;
            }
            int toIndex = targetRole.get(i);
            if (toIndex >= 0 && toIndex < target.size()) {
                target.set(toIndex, stack.copy());
            }
        }
    }

    private static void copyRoles(List<ItemStack> mapped, List<Role> roles, List<ItemStack> contents) {
        for (Role role : roles) {
            copyRole(mapped, role.target(), contents, role.source());
        }
    }

    private static List<ItemStack> empty(int total) {
        return new ArrayList<>(Collections.nCopies(Math.max(0, total), ItemStack.EMPTY));
    }
}
