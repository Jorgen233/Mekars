package com.jorgen233.mekars.machine.source;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import mekanism.common.tile.interfaces.ISideConfiguration;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/**
 * 绑定到某个面的魔源能力外壳。
 *
 * <p>NeoForge 按面缓存能力引用，面被改成「无」之后别处可能还拿着旧引用，所以每次会改状态或判定状态的
 * 调用都重新查一次「这个面现在还允不允许接收」，而不是只看构造时的结果。</p>
 *
 * <p>委托的是方块实体自身的 {@link ISourceCap}，面配置从 {@link ISideConfiguration} 读；
 * 单方块灌注机与四档灌注工厂共用本类。</p>
 *
 * <p>本机是纯消耗方：对外供源、抽取一律为 0。</p>
 */
public final class SidedSourceCap implements ISourceCap {

    private final ISourceCap delegate;
    private final ISideConfiguration owner;
    @Nullable
    private final Direction side;

    public SidedSourceCap(ISourceCap delegate, ISideConfiguration owner, @Nullable Direction side) {
        this.delegate = delegate;
        this.owner = owner;
        this.side = side;
    }

    private boolean open() {
        return SourceFaces.allows(owner, side);
    }

    @Override
    public boolean canAcceptSource(int amount) {
        return open() && delegate.canAcceptSource(amount);
    }

    @Override
    public boolean canProvideSource(int amount) {
        return false;
    }

    @Override
    public int getMaxExtract() {
        return 0;
    }

    @Override
    public int getMaxReceive() {
        return open() ? delegate.getMaxReceive() : 0;
    }

    @Override
    public int getSource() {
        return delegate.getSource();
    }

    @Override
    public int getSourceCapacity() {
        return delegate.getSourceCapacity();
    }

    @Override
    public void setSource(int value) {
        if (open()) {
            delegate.setSource(value);
        }
    }

    @Override
    public void setMaxSource(int value) {
        if (open()) {
            delegate.setMaxSource(value);
        }
    }

    @Override
    public int receiveSource(int amount, boolean simulate) {
        return open() ? delegate.receiveSource(amount, simulate) : 0;
    }

    @Override
    public int extractSource(int amount, boolean simulate) {
        return 0;
    }
}