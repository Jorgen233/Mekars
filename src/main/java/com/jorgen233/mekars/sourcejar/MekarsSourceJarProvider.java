package com.jorgen233.mekars.sourcejar;

import com.hollingsworth.arsnouveau.api.source.ISourceTile;
import com.hollingsworth.arsnouveau.api.source.ISpecialSourceProvider;
import net.minecraft.core.BlockPos;

/**
 * 把四档魔源罐登记为 Ars 的「特殊魔源提供者」。
 *
 * <p>Ars 的附魔装置、收集型 / 存放型中转器、魔源链接等只认两类来源：{@code SourceJarTile}
 * 实例，以及 {@code SourceManager} 里登记的 {@code ISpecialSourceProvider}。本模组的罐子不是
 * {@code SourceJarTile}，所以需要在罐子加载时把自己登记进去，否则附魔装置会「看不见」它，
 * 只能靠 Ars 自己的魔源罐供源。</p>
 *
 * <p>不能直接用 Ars 的 {@code SourceProvider}：那个包装在构造时就把有效性固定成
 * {@code tile != null}，罐子被拆掉后仍会被认为有效，附魔装置可能从已消失的罐子里扣源。
 * 这里的 {@link #isValid()} 每次都重新取世界里的方块实体，失效后由 {@code SourceManager}
 * 每 60 tick 自动清理。也不能让方块实体直接实现 {@code ISpecialSourceProvider}——它的
 * {@code getSource()} 返回 {@code ISourceTile}，与方块实体自己的 {@code getSource()}（返回 int）冲突。</p>
 */
public final class MekarsSourceJarProvider implements ISpecialSourceProvider {

    private final MekarsSourceJarTile tile;

    public MekarsSourceJarProvider(MekarsSourceJarTile tile) {
        this.tile = tile;
    }

    @Override
    public ISourceTile getSource() {
        return tile;
    }

    @Override
    public boolean isValid() {
        return !tile.isRemoved()
                && tile.getLevel() != null
                && tile.getLevel().getBlockEntity(tile.getBlockPos()) == tile;
    }

    @Override
    public BlockPos getCurrentPos() {
        return tile.getBlockPos();
    }
}