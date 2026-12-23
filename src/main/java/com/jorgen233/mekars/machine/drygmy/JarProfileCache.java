package com.jorgen233.mekars.machine.drygmy;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;

/**
 * 德格米机器按输入槽里的生物罐缓存 {@link DrygmyLootEngine.Profile}。
 *
 * <p>内容判定用「物品 + 组件」：槽里的罐子不变就一直复用上一份档案，换成另一只生物、
 * 空罐或其他物品会立刻重建。需要时调用 {@link #invalidateAll()} 强制整批失效。</p>
 */
public final class JarProfileCache {

    private final ItemStack[] keys;
    private final DrygmyLootEngine.Profile[] profiles;
    private final Vec3 center;

    public JarProfileCache(int slots, Vec3 center) {
        int count = Math.max(1, slots);
        keys = new ItemStack[count];
        Arrays.fill(keys, ItemStack.EMPTY);
        profiles = new DrygmyLootEngine.Profile[count];
        this.center = center;
    }

    /** 取第 {@code index} 槽的档案；槽内容不变时复用缓存，否则按机器中心重新解析。 */
    public DrygmyLootEngine.Profile get(int index, ServerLevel level, ItemStack jar) {
        DrygmyLootEngine.Profile cached = profiles[index];
        if (cached != null && ItemStack.isSameItemSameComponents(keys[index], jar)) {
            return cached;
        }
        keys[index] = jar.isEmpty() ? ItemStack.EMPTY : jar.copy();
        profiles[index] = DrygmyLootEngine.profileOf(level, center, jar);
        return profiles[index];
    }

    /** 让所有槽的档案缓存失效，下一次读取时重新解析。 */
    public void invalidateAll() {
        Arrays.fill(profiles, null);
    }
}
