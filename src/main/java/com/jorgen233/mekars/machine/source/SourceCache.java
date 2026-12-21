package com.jorgen233.mekars.machine.source;

import com.jorgen233.mekars.sourcejar.SourceJarTier;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableInt;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

/**
 * 机器魔源缓存的统一实现：容量、魔源余量、创造源罐锁定、源罐喂源、离槽处理与客户端同步。
 *
 * <p>附魔、灌注、德格米三类机器（含各自工厂）各持有一个实例，槽位统一通过 {@link SourceSlot}
 * 访问。之后与魔源缓存、源罐联动相关的规则只改这里，三类机器一起生效。</p>
 *
 * <p>两种容量模式：</p>
 * <ul>
 *   <li><b>含罐容量</b>（附魔类）：普通上限 = 基础容量 + 槽内源罐容量，取出普通源罐时缓存溢出
 *       装回那只罐子。</li>
 *   <li><b>不含罐容量</b>（灌注 / 德格米类）：普通上限只看机器本身；源罐只负责向缓存供源。</li>
 * </ul>
 * <p>两种模式下创造源罐都把上限与余量锁到 {@link Integer#MAX_VALUE}（界面缩写为 {@code 2.1G}）。</p>
 */
public final class SourceCache {

    /** 本机魔源槽。 */
    private final SourceSlot slot;
    /** 普通源罐容量是否计入缓存上限（附魔类为 true）。 */
    private final boolean jarCapacityMode;
    /** 没有源罐加成时的基础缓存上限。 */
    private final LongSupplier baseCapacity;
    /** 当前是否客户端；客户端不能读槽内物品，容量走同步值。 */
    private final BooleanSupplier clientSide;
    /** 状态变化时通知方块实体标脏。 */
    private final Runnable onChanged;

    /** 魔源缓存。 */
    private int source;
    /** 界面同步用的魔源上限（服务端每 tick 刷新，客户端只读）。 */
    private int syncedCapacity = -1;

    public SourceCache(SourceSlot slot, boolean jarCapacityMode, LongSupplier baseCapacity,
                       BooleanSupplier clientSide, Runnable onChanged) {
        this.slot = slot;
        this.jarCapacityMode = jarCapacityMode;
        this.baseCapacity = baseCapacity;
        this.clientSide = clientSide;
        this.onChanged = onChanged;
    }

    /** 当前魔源缓存。 */
    public int getSource() {
        return source;
    }

    /**
     * 写入魔源缓存（服务端越界自动夹紧）。
     *
     * <p>客户端只当镜像：容器同步下来的值不夹紧，避免上限还没到、余量先被压小的时序问题。</p>
     */
    public void setSource(int value) {
        if (clientSide.getAsBoolean()) {
            source = Math.max(0, value);
            return;
        }
        int clamped = Mth.clamp(value, 0, getCapacity());
        if (clamped != source) {
            source = clamped;
            onChanged.run();
        }
    }

    /** 魔源缓存上限：客户端读同步值，服务端按当前槽内源罐现算。 */
    public int getCapacity() {
        if (clientSide.getAsBoolean()) {
            return Math.max(1, syncedCapacity);
        }
        return computeCapacity();
    }

    /** 服务端实际容量：创造源罐锁到 {@link Integer#MAX_VALUE}，否则按容量模式计算。 */
    private int computeCapacity() {
        ItemStack stack = slot.getStack();
        long normal = baseCapacity.getAsLong();
        // 槽里也可能是魔源宝石等折算物品，只有真正的源罐才叠加罐容量
        if (jarCapacityMode && SourceSlot.isEnchantingRoomJar(stack) && !CreativeSourceJar.is(stack)) {
            normal += Math.max(0, SourceJarTier.capacityOf(stack));
        }
        return CreativeSourceJar.lockedCapacity(stack, normal);
    }

    /**
     * 服务端每 tick：刷新容量、把槽里的魔源搬进缓存、夹紧超上限余量并同步容量给客户端。
     */
    public void tick(long gameTime) {
        int capacity = computeCapacity();
        boolean changed = false;
        int fed = slot.feed(source, capacity, gameTime);
        if (fed != SourceSlot.NOTHING_FED) {
            source = fed;
            changed = true;
        }
        if (source > capacity) {
            source = capacity;
            changed = true;
        }
        if (capacity != syncedCapacity) {
            syncedCapacity = capacity;
            changed = true;
        }
        if (changed) {
            onChanged.run();
        }
    }

    /**
     * 源罐被拿走或换成别的物品时调用。
     *
     * <p>拿走创造源罐（换成非创造物品或空槽）时，直接把缓存清零，不论放入创造罐之前缓存里有多少魔源；
     * 创造罐换创造罐不清空。</p>
     *
     * <p>含罐容量模式下，拿走普通源罐且槽里变空时，把缓存超出新上限的部分装回那只罐子，
     * 装不下的丢弃，然后夹紧到新上限。</p>
     *
     * @param removed 原来那只罐子的物品实例（拿走时就是玩家手里那一个）
     */
    public void handleJarRemoved(ItemStack removed) {
        if (removed.isEmpty()) {
            return;
        }
        ItemStack now = slot.getStack();
        if (CreativeSourceJar.is(removed) && !CreativeSourceJar.is(now)) {
            source = 0;
            onChanged.run();
            return;
        }
        if (!jarCapacityMode) {
            return;
        }
        int capacityAfter = computeCapacity();
        if (now.isEmpty() && !CreativeSourceJar.is(removed)) {
            int overflow = source - capacityAfter;
            if (overflow > 0) {
                int stored = SourceJarContents.get(removed);
                int moved = Math.min(overflow, Math.max(0, SourceJarTier.capacityOf(removed) - stored));
                if (moved > 0) {
                    SourceJarContents.set(removed, stored + moved);
                    source -= moved;
                }
            }
        }
        int clamped = Mth.clamp(source, 0, capacityAfter);
        if (clamped != source) {
            source = clamped;
        }
        onChanged.run();
    }

    /** 外部魔源能力向缓存灌源（受单次接收上限与剩余空间限制）。 */
    public int receive(int amount, int maxReceive, boolean simulate) {
        if (amount <= 0) {
            return 0;
        }
        int accepted = Math.min(Math.min(amount, maxReceive), getCapacity() - source);
        if (accepted <= 0) {
            return 0;
        }
        if (!simulate) {
            source += accepted;
            onChanged.run();
        }
        return accepted;
    }

    /** 加工结算时消耗魔源（不会低于 0）。 */
    public void consume(int amount) {
        int next = Math.max(0, source - Math.max(0, amount));
        if (next != source) {
            source = next;
            onChanged.run();
        }
    }

    /** 界面上的 DUMP 按钮：把魔源缓存清零。 */
    public void dump() {
        if (source != 0) {
            source = 0;
            onChanged.run();
        }
    }

    /** 注册容器追踪器：上限在前、余量在后，客户端按顺序镜像。 */
    public void addContainerTrackers(MekanismContainer container) {
        container.track(SyncableInt.create(() -> syncedCapacity, value -> syncedCapacity = value));
        container.track(SyncableInt.create(this::getSource, this::setSource));
    }
}
