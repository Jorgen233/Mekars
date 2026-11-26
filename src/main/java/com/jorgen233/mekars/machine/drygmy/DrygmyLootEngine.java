package com.jorgen233.mekars.machine.drygmy;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 德格米机器的战利品结算引擎。
 *
 * <p><b>M2 阶段是骨架</b>：只留出接口，不实现任何结算逻辑——放罐、耗电、耗源、滚表、抽样、
 * NBT 过滤、经验宝石与写槽都在后续阶段补。这样先把机器、界面与资源跑通，行为再逐步填进来。</p>
 *
 * <p>约定（实现时必须遵守，见 {@code docs/德格米模拟仓.md} §4）：</p>
 * <ol>
 *   <li>每槽一次结算只滚一次表，再按物资预算抽样（有放回、先取后判）；</li>
 *   <li>NBT 开关关闭时，带非默认组件的产物直接丢弃、不占预算；</li>
 *   <li>经验宝石与 NBT 开关无关，按 {@code exp × drygmyExpRatio} 折算；</li>
 *   <li>写不下的产物直接销毁，并在机器级警告里提示；</li>
 *   <li>不缓存滚表结果（稀有掉落不能被锁成定值）。</li>
 * </ol>
 */
public final class DrygmyLootEngine {

    /**
     * 结算一次，返回本次要写进输出槽的物品（不含经验宝石，宝石由调用方另算）。
     *
     * <p>M2 骨架直接返回空表：机器不会有产物，界面与资源可以先验收。</p>
     */
    public static List<ItemStack> rollLoot(ServerLevel level, ItemStack jar, boolean nbtLoot) {
        return List.of();
    }

    private DrygmyLootEngine() {
    }
}