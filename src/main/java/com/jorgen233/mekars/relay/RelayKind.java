package com.jorgen233.mekars.relay;

import com.hollingsworth.arsnouveau.common.block.tile.RelayCollectorTile;
import com.hollingsworth.arsnouveau.common.block.tile.RelayDepositTile;
import com.hollingsworth.arsnouveau.common.block.tile.RelaySplitterTile;
import com.hollingsworth.arsnouveau.common.block.tile.RelayTile;
import com.hollingsworth.arsnouveau.common.block.tile.RelayWarpTile;
import com.hollingsworth.arsnouveau.setup.registry.BlockRegistry;
import com.jorgen233.mekars.MekArsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 五类魔源中转器的元信息与工厂。
 *
 * <p>「中转器」在 Ars 里有五种：普通、分流型、折跃型、收集型、存放型。它们的方块类
 * 只有 {@code newBlockEntity} 不同，行为都在方块实体里，所以本模组用<b>一个</b>方块类
 * {@link MekarsRelayBlock} 配 20 个实例（5 类 × 4 档），由本枚举决定每档创建哪种方块实体。</p>
 *
 * <p>基准值（Ars 5.13.5 的缓存容量，同时也是每秒单次传输上限）是运行期探测的：
 * 构造一次 Ars 对应方块实体并读 {@code getMaxSource()}，结果按类缓存。探测失败时回退到
 * 常量表（普通 / 收集 / 存放 1,000，分流 / 折跃 2,500）。调用时机必须在注册完成之后
 * （方块实体创建、Jade 面板、配方组装），静态初始化阶段不得调用。</p>
 */
public enum RelayKind {

    /** 普通中转器，对应 {@code ars_nouveau:relay}。 */
    RELAY("relay", 1_000, true) {
        @Override
        public RelayTile createTile(RelayTier tier, BlockPos pos, BlockState state) {
            return new MekarsRelayTile(this, tier, pos, state);
        }

        @Override
        protected int probeArsBase() {
            return new RelayTile(BlockPos.ZERO, BlockRegistry.RELAY.defaultBlockState()).getMaxSource();
        }
    },

    /** 分流型中转器，对应 {@code ars_nouveau:relay_splitter}。 */
    SPLITTER("splitter", 2_500, false) {
        @Override
        public RelayTile createTile(RelayTier tier, BlockPos pos, BlockState state) {
            return new MekarsSplitterTile(this, tier, pos, state);
        }

        @Override
        protected int probeArsBase() {
            return new RelaySplitterTile(BlockPos.ZERO, BlockRegistry.RELAY_SPLITTER.defaultBlockState()).getMaxSource();
        }
    },

    /** 存放型中转器，对应 {@code ars_nouveau:relay_deposit}。 */
    DEPOSIT("deposit", 1_000, true) {
        @Override
        public RelayTile createTile(RelayTier tier, BlockPos pos, BlockState state) {
            return new MekarsDepositTile(this, tier, pos, state);
        }

        @Override
        protected int probeArsBase() {
            return new RelayDepositTile(BlockPos.ZERO, BlockRegistry.RELAY_DEPOSIT.defaultBlockState()).getMaxSource();
        }
    },

    /** 收集型中转器，对应 {@code ars_nouveau:relay_collector}。 */
    COLLECTOR("collector", 1_000, true) {
        @Override
        public RelayTile createTile(RelayTier tier, BlockPos pos, BlockState state) {
            return new MekarsCollectorTile(this, tier, pos, state);
        }

        @Override
        protected int probeArsBase() {
            return new RelayCollectorTile(BlockPos.ZERO, BlockRegistry.RELAY_COLLECTOR.defaultBlockState()).getMaxSource();
        }
    },

    /** 折跃型中转器，对应 {@code ars_nouveau:relay_warp}。 */
    WARP("warp", 2_500, false) {
        @Override
        public RelayTile createTile(RelayTier tier, BlockPos pos, BlockState state) {
            return new MekarsWarpTile(this, tier, pos, state);
        }

        @Override
        protected int probeArsBase() {
            return new RelayWarpTile(BlockPos.ZERO, BlockRegistry.RELAY_WARP.defaultBlockState()).getMaxSource();
        }
    };

    private final String id;
    private final int fallbackBase;
    private final boolean showsBufferBar;

    /** Ars 基准值的探测结果；0 表示尚未探测。 */
    private volatile int base;

    RelayKind(String id, int fallbackBase, boolean showsBufferBar) {
        this.id = id;
        this.fallbackBase = fallbackBase;
        this.showsBufferBar = showsBufferBar;
    }

    /** 类名：{@code relay} / {@code splitter} / {@code warp} / {@code collector} / {@code deposit}。 */
    public String id() {
        return id;
    }

    /**
     * 资源目录名，同时对应 Ars 的 geo / animation 文件名：
     * {@code source_relay}、{@code source_splitter} 等。
     */
    public String geoName() {
        return "source_" + id;
    }

    /** 某一档的注册名（资源路径），例如 {@code basic_source_relay}。 */
    public String blockId(RelayTier tier) {
        return tier.id() + "_" + geoName();
    }

    /**
     * Jade 面板是否给本类画魔源条（展示策略）。
     *
     * <p>Ars 的分流型 / 折跃型是「同一个 tick 内先按缺口抽取、再按现有存量全部推送」的直通结构，
     * 只要下游能收，缓存当拍就被清空，画条只会显示 0，因此这两类不画条、只保留传输速率行；
     * 普通型（以及后续的收集 / 存放型）画条，下游拒收时能看出攒下来的存量。</p>
     */
    public boolean showsBufferBar() {
        return showsBufferBar;
    }

    /** 按档位创建本类的方块实体。 */
    public abstract RelayTile createTile(RelayTier tier, BlockPos pos, BlockState state);

    /** 读 Ars 同类方块实体的基准值（缓存容量 = 每秒单次传输上限）。 */
    protected abstract int probeArsBase();

    /**
     * Ars 基准值，惰性探测并缓存。
     *
     * <p>探针只用 Ars 自己的方块默认状态；方块实体构造不访问 level，因此这里是纯读取。
     * 缓存是 {@code volatile}：客户端与服务端线程都可能最先触发。</p>
     */
    public int arsBase() {
        int cached = base;
        if (cached > 0) {
            return cached;
        }
        synchronized (this) {
            if (base <= 0) {
                int detected;
                try {
                    detected = probeArsBase();
                } catch (RuntimeException e) {
                    MekArsMod.LOGGER.warn("无法读取 Ars {} 的基准传输量，回退到 {}", geoName(), fallbackBase, e);
                    detected = fallbackBase;
                }
                base = Math.max(1, detected);
                MekArsMod.LOGGER.info("Ars {} 基准单次传输 = {}，四档 = {}/{}/{}/{}",
                        geoName(), base,
                        value(RelayTier.BASIC), value(RelayTier.ADVANCED),
                        value(RelayTier.ELITE), value(RelayTier.ULTIMATE));
            }
            return base;
        }
    }

    /** 本类某一档的缓存容量 / 单次传输上限（int 饱和）。 */
    public int value(RelayTier tier) {
        long value = (long) arsBase() * tier.multiplier();
        return value > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) value;
    }

    /**
     * 物品的容量。
     *
     * <p>本模组的中转器按等级与类别返回；其余物品（Ars 原版中转器、其他模组复用
     * {@code ars_nouveau:block_fill_contents} 的物品）回退到普通中转器的 Ars 基准值——
     * 这也是「升级配方」对未知容器搬运魔源时的保守上限。</p>
     */
    public static int capacityOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        return stack.getItem() instanceof MekarsRelayItem item
                ? item.kind().value(item.tier())
                : RELAY.arsBase();
    }
}