package com.jorgen233.mekars.machine.source;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import mekanism.common.tile.interfaces.ISideConfiguration;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/**
 * 绑定到某个面的魔源能力外壳。
 *
 * <p>NeoForge 按面缓存能力引用，面被改成「无」之后别处可能还拿着旧引用，所以每次会改状态或判定状态的
 * 调用都重新查一次「这个面现在还允不允许走魔源」，而不是只看构造时的结果。</p>
 *
 * <p>委托的是方块实体自身的 {@link ISourceCap}，面配置从 {@link ISideConfiguration} 读。
 * 两种角色共用本类：</p>
 * <ul>
 *   <li><b>输入</b>（{@code new SidedSourceCap(...)}）：只收不放，发电机、灌注机、附魔室、德格米模拟仓及各自的工厂用；</li>
 *   <li><b>输出</b>（{@link #output}）：只放不收，魔源提炼机与四档魔源提炼工厂用。</li>
 * </ul>
 */
public final class SidedSourceCap implements ISourceCap {

    private final ISourceCap delegate;
    private final ISideConfiguration owner;
    @Nullable
    private final Direction side;
    /** {@code true} = 输出角色（面配置按「输出 / 无」判定）。 */
    private final boolean output;

    /** 输入角色的面能力外壳：面配置按「接收 / 无」判定。 */
    public SidedSourceCap(ISourceCap delegate, ISideConfiguration owner, @Nullable Direction side) {
        this(delegate, owner, side, false);
    }

    /** 输出角色的面能力外壳：面配置按「输出 / 无」判定。 */
    public static SidedSourceCap output(ISourceCap delegate, ISideConfiguration owner, @Nullable Direction side) {
        return new SidedSourceCap(delegate, owner, side, true);
    }

    private SidedSourceCap(ISourceCap delegate, ISideConfiguration owner, @Nullable Direction side, boolean output) {
        this.delegate = delegate;
        this.owner = owner;
        this.side = side;
        this.output = output;
    }

    /** 这个面现在还允许走魔源吗（按角色选输入侧或输出侧的判定）。 */
    private boolean open() {
        return output ? SourceFaces.allowsOutput(owner, side) : SourceFaces.allows(owner, side);
    }

    @Override
    public boolean canAcceptSource(int amount) {
        return !output && open() && delegate.canAcceptSource(amount);
    }

    @Override
    public boolean canProvideSource(int amount) {
        return output && open() && delegate.canProvideSource(amount);
    }

    @Override
    public int getMaxExtract() {
        return output && open() ? delegate.getMaxExtract() : 0;
    }

    @Override
    public int getMaxReceive() {
        return !output && open() ? delegate.getMaxReceive() : 0;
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
        return !output && open() ? delegate.receiveSource(amount, simulate) : 0;
    }

    @Override
    public int extractSource(int amount, boolean simulate) {
        return output && open() ? delegate.extractSource(amount, simulate) : 0;
    }
}