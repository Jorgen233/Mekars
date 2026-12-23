package com.jorgen233.mekars.machine.enchanting;

import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.registry.ModBlocks;
import com.jorgen233.mekars.registry.ModBlockTypes;
import mekanism.api.math.MathUtils;
import mekanism.common.tier.FactoryTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * 魔源附魔工厂的方块实体：四档共用本类，等级由所在方块决定（{@link #tier()}）。
 *
 * <p>与单方块魔源附魔室相比，只有「单元排布」不同：单机是 2 行 × 4 列横铺的一格，
 * 工厂是**每个单元一整列**——4 行 × 2 列红格 → 黄格 → 竖向箭头 → 蓝格，列距 48。
 * 配方匹配、锁定、魔源缓存、能量与警告全部沿用 {@link SourceEnchantingRoomTile}，
 * 这里只覆写几何与容量。</p>
 *
 * <p>版面坐标与 {@code art/source-enchanting-factory/基础工厂设计.png} 逐像素对齐，
 * 唯一的调整是面板高度 +14（见 {@link #PANEL_HEIGHT}）。</p>
 */
public class SourceEnchantingFactoryTile extends SourceEnchantingRoomTile {

    /** 面板高度：定稿图 262 + 14，给每列的「已锁定」红字让出位置，避免压到底部横向魔源条。 */
    public static final int PANEL_HEIGHT = 276;
    /** 各列第一列的 x。 */
    public static final int FIRST_COL_X = 42;
    /** 列距（列宽 36 + 列间 12）。 */
    public static final int COL_PITCH = 48;
    /** 列宽：2 个槽位。 */
    public static final int COL_WIDTH = 36;
    /** 每个单元红格区的首行 y。 */
    public static final int GRID_Y = 18;
    /** 黄格 y（红格区底部 89 + 2px 间隔…实际按定稿图为 94）。 */
    public static final int REAGENT_Y = 94;
    /** 竖向进度箭头 y（Mek {@code progress/down.png}，8×20）。 */
    public static final int ARROW_Y = 114;
    /** 蓝格 y。 */
    public static final int OUTPUT_Y = 137;
    /**
     * 倒角框：贴着槽位**视觉边界**留 3px。
     *
     * <p>槽底贴图是画在「槽位坐标左上各 1px」处的，所以视觉内容比槽位坐标再往外 1px；
     * 框按槽位坐标取 4px 会让左侧只剩 3px、右侧剩 5px（肉眼就是右边宽 2px）。
     * 这里改成从视觉边界 (列 x - 1, 行 y - 1) 起算，四边各留 3px，宽高因此比按槽位坐标算的小 2。</p>
     */
    public static final int FRAME_PAD = 3;
    /** 槽底贴图相对槽位坐标的偏移（左上各 1px）。 */
    public static final int SLOT_INSET = 1;
    public static final int FRAME_Y = GRID_Y - SLOT_INSET - FRAME_PAD;
    /** 倒角框宽度：视觉宽度 36 + 两侧各 3。 */
    public static final int FRAME_WIDTH = COL_WIDTH + FRAME_PAD * 2;
    /** 倒角框高度：视觉高度 137（17..153） + 上下各 3。 */
    public static final int FRAME_HEIGHT = (OUTPUT_Y + 18 - SLOT_INSET) - (GRID_Y - SLOT_INSET)
            + FRAME_PAD * 2;
    /**
     * 「已锁定」红字的绘制点（游戏内字形占 y..y+7）。
     *
     * <p>框底在 159、底部横向魔源条从 170 起，字形要整段落在 160..167 才不会压线：
     * 绘制点 160 → 字形 160..167，框线下方 1px、魔源条上方 2px。</p>
     */
    public static final int LOCK_LABEL_Y = 160;
    /** 罐槽（左下）。 */
    public static final int SLOT_JAR_X_FACTORY = 7;
    public static final int SLOT_JAR_Y_FACTORY = 150;
    /** 能量槽（左上）。 */
    public static final int SLOT_ENERGY_X_FACTORY = 7;
    public static final int SLOT_ENERGY_Y_FACTORY = 17;
    /** 底部横向魔源条与 DUMP。 */
    public static final int SOURCE_BAR_X = 7;
    public static final int SOURCE_BAR_Y = 170;
    public static final int SOURCE_BAR_HEIGHT = 4;
    public static final int DUMP_Y = 170;
    /** 右边缘竖直能量条。 */
    public static final int POWER_BAR_Y = 18;
    public static final int POWER_BAR_HEIGHT = 52;
    public static final int POWER_BAR_INSET = 12;
    /**
     * 玩家背包（横向居中）与它上面那行标题。
     *
     * <p>背包首行 193 → 三行 193..250、快捷栏 251..268，距面板底（275）留 7px，
     * 与 Mek 机器一致；早期版本放在 198 时快捷栏底只剩 2px，视觉上贴着边框。</p>
     */
    public static final int PLAYER_INVENTORY_WIDTH = 9 * 18;
    public static final int INVENTORY_Y = 193;
    public static final int INVENTORY_LABEL_Y = 178;

    /** 等级缓存：槽位在 {@code super(...)} 期间就要用到它，所以只能查方块，不能依赖构造参数。 */
    @Nullable
    private FactoryTier tierCache;

    public SourceEnchantingFactoryTile(Holder<Block> block, BlockPos pos, BlockState state) {
        super(block, pos, state);
    }

    /** 本机等级：按所在方块的注册名反查（构造期间就要用，所以不能依赖构造参数）。 */
    public FactoryTier tier() {
        FactoryTier cached = tierCache;
        if (cached != null) {
            return cached;
        }
        String path = BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).getPath();
        for (FactoryTier tier : ModBlockTypes.SOURCE_ENCHANTING_FACTORY_TIERS) {
            if (path.equals(tier.getBaseTier().getLowerName() + "_source_enchanting_factory")) {
                tierCache = tier;
                return tier;
            }
        }
        tierCache = FactoryTier.BASIC;
        return tierCache;
    }

    /**
     * 四档魔源附魔工厂属于同一类配置卡来源，允许跨档复制设置。
     *
     * <p>本类不继承 Mek 的工厂方块实体，也没有 {@code AttributeFactoryType}，不能直接复用
     * {@code MekanismUtils.isSameTypeFactory}；这里改用本模组已注册的四档工厂方块做同族判断。
     * 单方块附魔室不在这个集合里，因此附魔室与工厂仍不互通。</p>
     */
    @Override
    public boolean isConfigurationDataCompatible(Block sourceBlock) {
        return ModBlocks.getSourceEnchantingFactories().stream()
                .anyMatch(factory -> factory.get() == sourceBlock);
    }

    // ------------------------------------------------------------------
    // 面板几何（屏幕与容器都读这几支）
    // ------------------------------------------------------------------

    /** 最后一列的右边界。 */
    public static int contentRight(FactoryTier tier) {
        return FIRST_COL_X + (tier.processes - 1) * COL_PITCH + COL_WIDTH;
    }

    /** 面板宽度：基础 192，每多两个单元加 2 × 48。 */
    public static int panelWidth(FactoryTier tier) {
        return contentRight(tier) + 18;
    }

    /** 第 {@code unit} 列的 x。 */
    public static int columnX(int unit) {
        return FIRST_COL_X + unit * COL_PITCH;
    }

    /** 底部魔源条宽度：面板右侧要让出 DUMP。 */
    public static int sourceBarWidth(FactoryTier tier) {
        return panelWidth(tier) - 37;
    }

    /** DUMP 按钮 x：紧贴魔源条右端。 */
    public static int dumpX(FactoryTier tier) {
        return SOURCE_BAR_X + sourceBarWidth(tier) + 3;
    }

    /** 右边缘能量条的 x。 */
    public static int powerBarX(FactoryTier tier) {
        return panelWidth(tier) - POWER_BAR_INSET;
    }

    /** 玩家背包首格 x：按面板宽度居中（宽面板左对齐会明显偏）。 */
    public static int inventoryX(FactoryTier tier) {
        return (panelWidth(tier) - PLAYER_INVENTORY_WIDTH) / 2;
    }

    /** 工厂的能量缓存按单元数放大（每单元一份 {@code Config.enchantEnergyCapacity}）。 */
    public static long getBaseEnergyCapacity(FactoryTier tier) {
        return Math.max(1L, (long) Config.enchantEnergyCapacity * tier.processes);
    }

    // ------------------------------------------------------------------
    // 覆写几何：每个单元一整列
    // ------------------------------------------------------------------

    @Override
    protected int unitCount() {
        return tier().processes;
    }

    @Override
    protected int redSlotX(int unit, int slot) {
        // 4 行 × 2 列，行优先：slot 0/1 → 第 1 行左右，2/3 → 第 2 行…
        return columnX(unit) + (slot % 2) * 18;
    }

    @Override
    protected int redSlotY(int unit, int slot) {
        return GRID_Y + (slot / 2) * 18;
    }

    @Override
    protected int reagentSlotX(int unit) {
        return columnX(unit) + 9;
    }

    @Override
    protected int reagentSlotY(int unit) {
        return REAGENT_Y;
    }

    @Override
    protected int outputSlotX(int unit) {
        return columnX(unit) + 9;
    }

    @Override
    protected int outputSlotY(int unit) {
        return OUTPUT_Y;
    }

    @Override
    protected int jarSlotX() {
        return SLOT_JAR_X_FACTORY;
    }

    @Override
    protected int jarSlotY() {
        return SLOT_JAR_Y_FACTORY;
    }

    @Override
    protected int energySlotX() {
        return SLOT_ENERGY_X_FACTORY;
    }

    @Override
    protected int energySlotY() {
        return SLOT_ENERGY_Y_FACTORY;
    }

    @Override
    public int unitFrameX(int unit) {
        return columnX(unit) - SLOT_INSET - FRAME_PAD;
    }

    @Override
    public int unitFrameY(int unit) {
        return FRAME_Y;
    }

    @Override
    public int unitFrameWidth(int unit) {
        return FRAME_WIDTH;
    }

    @Override
    public int unitFrameHeight(int unit) {
        return FRAME_HEIGHT;
    }

    /** 面板宽度（屏幕据此设置 imageWidth）。 */
    public int panelWidth() {
        return panelWidth(tier());
    }

    /** 底部魔源条宽度。 */
    public int sourceBarWidth() {
        return sourceBarWidth(tier());
    }

    /** DUMP 的 x。 */
    public int dumpX() {
        return dumpX(tier());
    }

    /** 右边缘能量条 x。 */
    public int powerBarX() {
        return powerBarX(tier());
    }

    /** 玩家背包首格 x（面板内居中）。 */
    public int inventoryX() {
        return inventoryX(tier());
    }

    /** 单元数（界面按它遍历，与 {@link #unitCount()} 同义）。 */
    @Override
    public int getUnitCount() {
        return MathUtils.clampToInt(unitCount());
    }
}
