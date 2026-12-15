package com.jorgen233.mekars.machine.source;

import com.hollingsworth.arsnouveau.common.items.data.BlockFillContents;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.jorgen233.mekars.sourcejar.SourceJarTier;
import mekanism.api.IContentsListener;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.inventory.slot.BasicInventorySlot;
import net.minecraft.world.item.ItemStack;

/**
 * 魔源罐输出槽：把机器缓存里的魔源灌进槽里的源罐。
 *
 * <p>与 {@link SourceInputSlot} 相反：那边把罐子里的魔源抽进机器，这边把机器的魔源灌进罐子。
 * 槽里放的是<b>物品本身</b>（不消耗），机器每 tick 就地改它的 {@code ars_nouveau:block_fill_contents}
 * 数据组件，每 tick 最多灌入 {@value SourceJarTransferBudget#PER_TICK} 点，装满后留在槽里等玩家取走。
 * 容量按槽里罐子的等级取（Ars 原版 10,000，本模组四档按 {@link SourceJarTier} 动态计算）。</p>
 *
 * <p>槽底纹按 Mek 的输出槽（蓝框）：语义上这就是本机的「产物」位置。自动化两侧都放开，
 * 管道既能塞空罐进来，也能抽走装满的罐。</p>
 */
public class SourceJarSlot extends BasicInventorySlot {

    /** 本槽与机器之间的每 tick 搬运额度。 */
    private final SourceJarTransferBudget jarTransferBudget = new SourceJarTransferBudget();

    public static SourceJarSlot at(IContentsListener listener, int x, int y) {
        SourceJarSlot slot = new SourceJarSlot(listener, x, y);
        slot.setSlotType(ContainerSlotType.OUTPUT);
        // 与 Mek 机器的「装罐输出槽」一致：蓝框 + 加号叠层，提示玩家这里放容器
        slot.setSlotOverlay(SlotOverlay.PLUS);
        return slot;
    }

    private SourceJarSlot(IContentsListener listener, int x, int y) {
        // 取出（拿装满的罐）与插入（塞空罐）都放开，玩家与自动化一视同仁
        super((stack, automationType) -> true,
                (stack, automationType) -> true,
                SourceJarSlot::isJar,
                listener, x, y);
    }

    /** 物品是不是魔源罐（按标签判定，不看数据组件，空罐与装满的罐都算）。 */
    public static boolean isJar(ItemStack stack) {
        return !stack.isEmpty() && stack.is(SourceItems.JARS);
    }

    /** 罐里现有的魔源量（没有该数据组件就是 0）。 */
    public static int getAmount(ItemStack stack) {
        if (stack.isEmpty() || !stack.has(DataComponentRegistry.BLOCK_FILL_CONTENTS)) {
            return 0;
        }
        return Math.max(0, BlockFillContents.get(stack));
    }

    /**
     * 把机器的魔源灌进槽里的罐子。
     *
     * @param available 机器当前可用的魔源
     * @param gameTime  当前游戏时间，用于重置每 tick 额度
     * @return 灌完之后机器剩余的魔源（没有罐子、罐子已满时原样返回）
     */
    public int fillFrom(int available, long gameTime) {
        if (available <= 0 || isEmpty() || !isJar(current)) {
            return available;
        }
        int amount = getAmount(current);
        int moved = Math.min(available, SourceJarTier.capacityOf(current) - amount);
        moved = jarTransferBudget.take(moved, gameTime);
        if (moved <= 0) {
            return available;
        }
        current.set(DataComponentRegistry.BLOCK_FILL_CONTENTS, new BlockFillContents(amount + moved));
        onContentsChanged();
        return available - moved;
    }
}
