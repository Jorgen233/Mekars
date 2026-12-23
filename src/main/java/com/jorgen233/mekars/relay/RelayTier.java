package com.jorgen233.mekars.relay;

import com.jorgen233.mekars.util.TierLookup;
import mekanism.api.tier.BaseTier;
import mekanism.api.tier.ITier;
import org.jetbrains.annotations.Nullable;

/**
 * 四档 Mek 魔源中转器的档位定义。
 *
 * <p>每一档在 Ars 同类中转器的基准值上乘以 2 / 4 / 8 / 16：基础档是 Ars 的 2 倍，
 * 之后每档再翻倍。基准值不是写死的常量，而是由 {@link RelayKind#arsBase()} 在运行期
 * 从 Ars 的方块实体里探测（见该类注释），因此整合包改动 Ars 数值时会自动跟随。</p>
 */
public enum RelayTier implements ITier {

    /** 基础档：Ars 基准的 2 倍。 */
    BASIC("basic", BaseTier.BASIC),
    /** 高级档：Ars 基准的 4 倍。 */
    ADVANCED("advanced", BaseTier.ADVANCED),
    /** 精英档：Ars 基准的 8 倍。 */
    ELITE("elite", BaseTier.ELITE),
    /** 终极档：Ars 基准的 16 倍。 */
    ULTIMATE("ultimate", BaseTier.ULTIMATE);

    private final String id;
    private final BaseTier baseTier;

    RelayTier(String id, BaseTier baseTier) {
        this.id = id;
        this.baseTier = baseTier;
    }

    /** 注册名 / 贴图名里的档位前缀，例如 {@code basic}。 */
    public String id() {
        return id;
    }

    /** 相对 Ars 基准值的倍数：2 / 4 / 8 / 16。 */
    public int multiplier() {
        return 1 << (ordinal() + 1);
    }

    @Override
    public BaseTier getBaseTier() {
        return baseTier;
    }

    @Nullable
    public static RelayTier fromBaseTier(@Nullable BaseTier baseTier) {
        return TierLookup.fromBaseTier(RelayTier.class, baseTier);
    }
}
