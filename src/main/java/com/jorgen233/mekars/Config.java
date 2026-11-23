package com.jorgen233.mekars;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * 模组 COMMON 配置（数值见 PLAN §6.5）。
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

        // 防御（PLAN §6.5）：消耗量不能超过缓存上限，否则机器永远无法启动
        if (sourcePerTick > sourceCapacity) {
            sourcePerTick = sourceCapacity;
        }
        if (energyPerTick > energyCapacity) {
            energyPerTick = energyCapacity;
        }
    }
}