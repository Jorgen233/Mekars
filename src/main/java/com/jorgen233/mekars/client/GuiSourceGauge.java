package com.jorgen233.mekars.client;

import mekanism.client.gui.GuiUtils.TilingDirection;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiGauge;
import mekanism.common.lib.transmitter.TransmissionType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.List;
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

    public GuiSourceGauge(IGuiWrapper gui, int x, int y, IntSupplier sourceSupplier, IntSupplier capacitySupplier) {
        this(gui, GaugeType.WIDE, x, y, sourceSupplier, capacitySupplier);
    }

    /**
     * @param type 表框种类：发电机用 {@link GaugeType#WIDE}（66×50 横表），
     *             魔源转化机用 {@link GaugeType#STANDARD}（竖向表，照化学氧化机的化学品表）
     */
    public GuiSourceGauge(IGuiWrapper gui, GaugeType type, int x, int y,
                          IntSupplier sourceSupplier, IntSupplier capacitySupplier) {
        super(type, gui, x, y);
        this.sourceSupplier = sourceSupplier;
        this.capacitySupplier = capacitySupplier;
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

    @Override
    public Component getLabel() {
        return Component.translatable("mekars.gui.source");
    }

    @Override
    public List<Component> getTooltipText() {
        return List.of(Component.translatable("mekars.status.source_value",
                sourceSupplier.getAsInt(), capacitySupplier.getAsInt()));
    }

    @Nullable
    @Override
    public TransmissionType getTransmission() {
        // 没有侧配置，不需要按传输类型着色
        return null;
    }

    @Override
    public void renderContents(GuiGraphics guiGraphics) {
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