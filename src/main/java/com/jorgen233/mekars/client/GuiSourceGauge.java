package com.jorgen233.mekars.client;

import mekanism.client.gui.GuiUtils.TilingDirection;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiElement;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiGauge;
import mekanism.common.lib.transmitter.TransmissionType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * 中央的魔源表：外框与刻度沿用 Mek 的 WIDE 表（{@code GaugeType.WIDE}，66×50），
 * 内容物换成新生魔艺魔源罐里那层流动的魔源贴图。
 *
 * <p>魔源是整数资源、不是流体，所以不接 {@code GuiFluidGauge}：这里让 {@link #getIcon()} 返回
 * {@code null}，改为覆写 {@link #renderContents}，自己取方块图集里的
 * {@code ars_nouveau:block/mana_still}（16×320 的 20 帧竖排动画）平铺。走方块图集的好处是
 * 动画由图集自己推进，不用手算帧号；贴图缺失时退回纯紫色填充。</p>
 */
public class GuiSourceGauge extends GuiGauge<Void> {

    /** 源罐模型内部那层流动贴图。 */
    private static final ResourceLocation SOURCE_FLOW =
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "block/mana_still");

    /** 贴图缺失时的兜底颜色（与页签着色同色）。 */
    private static final int FALLBACK_COLOR = 0xFF8A4FD0;

    private final IntSupplier sourceSupplier;
    private final IntSupplier capacitySupplier;
    /** 满仓判定；为 {@code null} 表示本表不叠警告。 */
    @Nullable
    private final BooleanSupplier warningSupplier;
    /** 普通状态 tooltip 数值是否按 k / M / G 缩写；为 {@code false}（发电机）时始终显示精确值。 */
    private final boolean abbreviated;

    public GuiSourceGauge(IGuiWrapper gui, int x, int y, IntSupplier sourceSupplier, IntSupplier capacitySupplier) {
        this(gui, x, y, sourceSupplier, capacitySupplier, true);
    }

    /**
     * @param abbreviated {@code true} = 普通状态 tooltip 数值按 k / M / G 缩写，按住 SHIFT 显示精确值；
     *                    {@code false} = 始终显示精确整数（发电机用）
     */
    public GuiSourceGauge(IGuiWrapper gui, int x, int y,
                          IntSupplier sourceSupplier, IntSupplier capacitySupplier, boolean abbreviated) {
        this(gui, GaugeType.WIDE, x, y, sourceSupplier, capacitySupplier, null, abbreviated);
    }

    /**
     * @param type 表框种类：发电机用 {@link GaugeType#WIDE}（66×50 横表），
     *             魔源提炼机用 {@link GaugeType#STANDARD}（竖向表，照化学氧化机的化学品表），
     *             提炼工厂用 {@link GaugeType#SMALL_MED}（每列一支，与输入槽同宽）
     */
    public GuiSourceGauge(IGuiWrapper gui, GaugeType type, int x, int y,
                          IntSupplier sourceSupplier, IntSupplier capacitySupplier) {
        this(gui, type, x, y, sourceSupplier, capacitySupplier, null, true);
    }

    /**
     * @param warningSupplier 满仓时返回 {@code true}：整表铺警告底纹，液面接近满时右半幅叠黄黑斜纹
     *                        （与 Mek 的 {@code GuiGauge} 同一套做法）
     */
    public GuiSourceGauge(IGuiWrapper gui, GaugeType type, int x, int y,
                          IntSupplier sourceSupplier, IntSupplier capacitySupplier,
                          @Nullable BooleanSupplier warningSupplier) {
        this(gui, type, x, y, sourceSupplier, capacitySupplier, warningSupplier, true);
    }

    private GuiSourceGauge(IGuiWrapper gui, GaugeType type, int x, int y,
                           IntSupplier sourceSupplier, IntSupplier capacitySupplier,
                           @Nullable BooleanSupplier warningSupplier, boolean abbreviated) {
        super(type, gui, x, y);
        this.sourceSupplier = sourceSupplier;
        this.capacitySupplier = capacitySupplier;
        this.warningSupplier = warningSupplier;
        this.abbreviated = abbreviated;
    }

    @Override
    public int getScaledLevel() {
        int inner = height - 2;
        int capacity = Math.max(1, capacitySupplier.getAsInt());
        int filled = (int) Math.round(inner * Mth.clamp(sourceSupplier.getAsInt() / (double) capacity, 0.0D, 1.0D));
        return Mth.clamp(filled, 0, inner);
    }

    @Nullable
    @Override
    public TextureAtlasSprite getIcon() {
        return null;
    }

    /**
     * 不在 tooltip 里另起一行标题。
     *
     * <p>Mek 的 {@code GuiGauge.updateTooltip()} 会把非 null 的 label 用 {@code addFirst} 塞进第一行；
     * 而 {@link #getTooltipText()} 已经写了「魔源：当前 / 上限」，保留 label 就会变成
     * 「魔源」+「魔源：…」两行。这里返回 null，只留下带数值的那一行。</p>
     */
    @Nullable
    @Override
    public Component getLabel() {
        return null;
    }

    @Override
    public List<Component> getTooltipText() {
        int source = sourceSupplier.getAsInt();
        int capacity = capacitySupplier.getAsInt();
        boolean exact = !abbreviated || Screen.hasShiftDown();
        return List.of(Component.translatable("mekars.status.source_value",
                exact ? Integer.toString(source) : SourceFormat.of(source),
                exact ? Integer.toString(capacity) : SourceFormat.of(capacity)));
    }

    @Nullable
    @Override
    public TransmissionType getTransmission() {
        // 没有侧配置，不需要按传输类型着色
        return null;
    }

    @Override
    public void renderContents(GuiGraphics guiGraphics) {
        boolean warning = warningSupplier != null && warningSupplier.getAsBoolean();
        if (warning) {
            // 满仓：整表先铺一层警告底纹（Mek 的「空」部分看起来发花的原因就在这里）
            guiGraphics.blit(GuiElement.WARNING_BACKGROUND_TEXTURE, relativeX + 1, relativeY + 1,
                    0.0F, 0.0F, width - 2, height - 2, 256, 256);
        }
        int filled = getScaledLevel();
        if (filled > 0) {
            TextureAtlasSprite sprite = sourceSprite();
            if (sprite != null) {
                // 从底部往上铺：yOffset 留出未填充的高度，内容高度 = filled
                drawTiledSprite(guiGraphics, relativeX + 1, relativeY + 1, height - 2, width - 2, filled, sprite,
                        TilingDirection.UP_RIGHT);
            } else {
                int bottom = relativeY + height - 1;
                guiGraphics.fill(relativeX + 1, bottom - filled, relativeX + width - 1, bottom, FALLBACK_COLOR);
            }
            if (warning && (double) filled / (double) (height - 2) > 0.98) {
                // 液面接近满：右半幅叠黄黑斜纹
                int half = (width - 2) / 2;
                guiGraphics.blit(GuiElement.WARNING_TEXTURE, relativeX + 1 + half, relativeY + 1,
                        (float) half, 0.0F, half, height - 2, 256, 256);
            }
        }
        // 表盘外框压在内容物之上
        drawBarOverlay(guiGraphics);
    }

    /** 取方块图集里的魔源贴图；图集里没有（被别的资源包改过）就返回 null 走纯色兜底。 */
    @Nullable
    private static TextureAtlasSprite sourceSprite() {
        TextureAtlasSprite sprite = minecraft.getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(SOURCE_FLOW);
        // 图集缺图时返回的是 missingno 占位图，靠名字判断
        return SOURCE_FLOW.equals(sprite.contents().name()) ? sprite : null;
    }
}