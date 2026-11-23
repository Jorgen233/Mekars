package com.jorgen233.mekars;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * 模组 COMMON 配置。
 *
 * <p>静态字段先写死默认值，保证 config 尚未加载时业务代码也不会读到 0；
 * 真实数值在 {@link ModConfigEvent.Loading} / {@link ModConfigEvent.Reloading} 时刷新。</p>
 */
@EventBusSubscriber(modid = MekArsMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    private static final ModConfigSpec.IntValue ENERGY_PER_TICK = BUILDER
            .comment("发电速率（FE/t），参考 Mek 热力发电机约 30 FE/t")
            .defineInRange("energyPerTick", 30, 1, 100_000);

    private static final ModConfigSpec.IntValue ENERGY_CAPACITY = BUILDER
            .comment("机器内部能量缓存（FE）")
            .defineInRange("energyCapacity", 40_000, 1_000, 100_000_000);

    private static final ModConfigSpec.IntValue SOURCE_PER_TICK = BUILDER
            .comment("每 tick 消耗的魔源（Source）")
            .defineInRange("sourcePerTick", 2, 1, 10_000);

    private static final ModConfigSpec.IntValue SOURCE_CAPACITY = BUILDER
            .comment("机器内部魔源缓存上限（Source）；需 >= sourcePerGem，否则一次宝石注入会被丢弃")
            .defineInRange("sourceCapacity", 1_000, 100, 1_000_000);

    private static final ModConfigSpec.IntValue SOURCE_PER_GEM = BUILDER
            .comment("右键一枚 ars_nouveau:source_gem 注入的魔源量")
            .defineInRange("sourcePerGem", 500, 0, 100_000);

    private static final ModConfigSpec.IntValue SOURCE_SEARCH_RADIUS = BUILDER
            .comment("拉取附近魔源方块实体时的立方半径（格）")
            .defineInRange("sourceSearchRadius", 4, 1, 16);

    private static final ModConfigSpec.IntValue SOURCE_PULL_INTERVAL = BUILDER
            .comment("拉取扫描的节流间隔（tick）")
            .defineInRange("sourcePullInterval", 10, 1, 200);

    // ------------------------------------------------------------------
    // 魔源灌注机（前缀 imbuement*，与发电机的键互不 clamp）
    // ------------------------------------------------------------------

    private static final ModConfigSpec.IntValue IMBUEMENT_PROCESS_TICKS = BUILDER
            .comment("魔源灌注机单次加工耗时（tick）；默认 60 = 3 秒，Ars 灌注室为 100")
            .defineInRange("imbuementProcessTicks", 60, 1, 72_000);

    private static final ModConfigSpec.IntValue IMBUEMENT_ENERGY_PER_TICK = BUILDER
            .comment("魔源灌注机加工时每 tick 耗电（FE/t）；60 × 200 = 12,000 FE/次")
            .defineInRange("imbuementEnergyPerTick", 200, 1, 100_000);

    private static final ModConfigSpec.IntValue IMBUEMENT_ENERGY_CAPACITY = BUILDER
            .comment("魔源灌注机内部能量缓存（FE）")
            .defineInRange("imbuementEnergyCapacity", 40_000, 1_000, 100_000_000);

    private static final ModConfigSpec.IntValue IMBUEMENT_SOURCE_CAPACITY = BUILDER
            .comment("魔源灌注机魔源缓存上限（Source）；必须 >= 目标配方的 source，否则该配方无法启动")
            .defineInRange("imbuementSourceCapacity", 20_000, 100, 1_000_000);

    private static final ModConfigSpec.IntValue IMBUEMENT_SOURCE_MAX_RECEIVE = BUILDER
            .comment("魔源灌注机单次接收的魔源上限（ISourceCap#getMaxReceive）")
            .defineInRange("imbuementSourceMaxReceive", 1_000, 1, 1_000_000);

    public static final ModConfigSpec SPEC = BUILDER.build();

    /** 发电速率（FE/t）。 */
    public static int energyPerTick = 30;
    /** 内部能量缓存（FE）。 */
    public static int energyCapacity = 40_000;
    /** 每 tick 消耗的魔源。 */
    public static int sourcePerTick = 2;
    /** 魔源缓存上限。 */
    public static int sourceCapacity = 1_000;
    /** 每枚魔源宝石注入的魔源量。 */
    public static int sourcePerGem = 500;
    /** 拉取半径（格）。 */
    public static int sourceSearchRadius = 4;
    /** 拉取扫描间隔（tick）。 */
    public static int sourcePullInterval = 10;

    // ---- 魔源灌注机（静态默认值与 defineInRange 默认值保持一致）----

    /** 灌注机单次加工耗时（tick）。 */
    public static int imbuementProcessTicks = 60;
    /** 灌注机加工时每 tick 耗电（FE/t）。 */
    public static int imbuementEnergyPerTick = 200;
    /** 灌注机内部能量缓存（FE）。 */
    public static int imbuementEnergyCapacity = 40_000;
    /** 灌注机魔源缓存上限（Source）。 */
    public static int imbuementSourceCapacity = 20_000;
    /** 灌注机单次接收魔源上限（Source）。 */
    public static int imbuementSourceMaxReceive = 1_000;

    private Config() {
    }

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event) {
        energyPerTick = ENERGY_PER_TICK.get();
        energyCapacity = ENERGY_CAPACITY.get();
        sourcePerTick = SOURCE_PER_TICK.get();
        sourceCapacity = SOURCE_CAPACITY.get();
        sourcePerGem = SOURCE_PER_GEM.get();
        sourceSearchRadius = SOURCE_SEARCH_RADIUS.get();
        sourcePullInterval = SOURCE_PULL_INTERVAL.get();

        imbuementProcessTicks = IMBUEMENT_PROCESS_TICKS.get();
        imbuementEnergyPerTick = IMBUEMENT_ENERGY_PER_TICK.get();
        imbuementEnergyCapacity = IMBUEMENT_ENERGY_CAPACITY.get();
        imbuementSourceCapacity = IMBUEMENT_SOURCE_CAPACITY.get();
        imbuementSourceMaxReceive = IMBUEMENT_SOURCE_MAX_RECEIVE.get();

        // 防御：消耗量不能超过缓存上限，否则机器永远无法启动
        if (sourcePerTick > sourceCapacity) {
            sourcePerTick = sourceCapacity;
        }
        if (energyPerTick > energyCapacity) {
            energyPerTick = energyCapacity;
        }

        // 防御：只夹紧自己的键，不跨机器 clamp
        if (imbuementProcessTicks < 1) {
            imbuementProcessTicks = 1;
        }
        if (imbuementEnergyPerTick < 1) {
            imbuementEnergyPerTick = 1;
        }
        if (imbuementEnergyCapacity < 1) {
            imbuementEnergyCapacity = 1;
        }
        if (imbuementSourceCapacity < 1) {
            imbuementSourceCapacity = 1;
        }
        if (imbuementSourceMaxReceive < 1) {
            imbuementSourceMaxReceive = 1;
        }
    }
}