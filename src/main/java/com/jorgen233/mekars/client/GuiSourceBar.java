package com.jorgen233.mekars.client;

import mekanism.client.gui.GuiUtils;
import mekanism.client.gui.GuiUtils.TilingDirection;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.bar.GuiBar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.function.IntSupplier;

/**
 * 魔源条。竖向用于单方块灌注机（4×52，与冶金灌注机的化学品条同位置同尺寸），
 * 横向用于灌注工厂（底部 138×4，与 Mek 工厂的横向化学品条同位同尺寸）。
 *
 * <p>外框、警告闪烁与 tooltip 排版都由 Mek 的 {@link GuiBar} 负责；填充部分平铺新生魔艺的魔源贴图
 * （{@code ars_nouveau:block/mana_still}），与发电机里的魔源表是同一张图，观感统一。</p>
 *
 * <p>平铺方向：{@code GuiUtils.drawTiledSprite} 的 y 起点**永远是被填区域的底边**（内部按
 * {@code yStart - (tile+1) * textureHeight} 向上算每块位置），方向参数只决定贴图正放还是倒放；
 * 竖向条按当前魔源高度铺，横向条按宽度铺、高度取内腔高。</p>
 */
public class GuiSourceBar extends GuiBar<GuiBar.IBarInfoHandler> {

    /** 魔源紫色（贴图取不到时的兜底填充色）。 */
    private static final int COLOR_SOURCE = 0xFF8A4FD0;
    private static final ResourceLocation MANA_STILL =
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "block/mana_still");
    /** 魔源贴图边长。 */
    private static final int SPRITE_SIZE = 16;

    @Nullable
    private TextureAtlasSprite manaSprite;
    private boolean manaSpriteResolved;

    public GuiSourceBar(IGuiWrapper gui, int x, int y, int width, int height,
                        IntSupplier sourceSupplier, IntSupplier capacitySupplier) {
        this(gui, x, y, width, height, sourceSupplier, capacitySupplier, false);
    }

    /**
     * @param horizontal {@code true} = 横向条（从左往右填充，元素尺寸 width+2 × height+2）：
     *                   工厂里当底部魔源条用；{@code false} = 竖向条（从下往上填充）。
     */
    public GuiSourceBar(IGuiWrapper gui, int x, int y, int width, int height,
                        IntSupplier sourceSupplier, IntSupplier capacitySupplier, boolean horizontal) {
        super(GuiBar.BAR, gui, new IBarInfoHandler() {
            @Nullable
            @Override
            public Component getTooltip() {
                int source = sourceSupplier.getAsInt();
                int capacity = capacitySupplier.getAsInt();
                // 普通状态按千进位缩写；按住 SHIFT 时给出完整整数
                if (Screen.hasShiftDown()) {
                    return Component.translatable("mekars.status.source_value",
                            Integer.toString(source), Integer.toString(capacity));
                }
                return Component.translatable("mekars.status.source_value",
                        SourceFormat.of(source), SourceFormat.of(capacity));
            }

            @Override
            public double getLevel() {
                int capacity = Math.max(1, capacitySupplier.getAsInt());
                return Mth.clamp(sourceSupplier.getAsInt() / (double) capacity, 0.0D, 1.0D);
            }
        }, x, y, width, height, horizontal);
    }

    @Override
    protected void renderBarOverlay(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks, double handlerLevel) {
        int innerWidth = width - 2;
        int innerHeight = height - 2;
        if (horizontal) {
            int filled = calculateScaled(handlerLevel, innerWidth);
            if (filled <= 0) {
                return;
            }
            TextureAtlasSprite sprite = manaSprite();
            if (sprite == null) {
                guiGraphics.fill(relativeX + 1, relativeY + 1, relativeX + 1 + filled, relativeY + 1 + innerHeight, COLOR_SOURCE);
                return;
            }
            // 平铺的 y 起点始终是"被填区域的底边"，横条也一样
            GuiUtils.drawTiledSprite(guiGraphics, relativeX + 1, relativeY + 1 + innerHeight, 0, filled, innerHeight,
                    sprite, SPRITE_SIZE, SPRITE_SIZE, 0, TilingDirection.DOWN_RIGHT);
            return;
        }
        int filled = calculateScaled(handlerLevel, innerHeight);
        if (filled <= 0) {
            return;
        }
        TextureAtlasSprite sprite = manaSprite();
        if (sprite == null) {
            int bottom = relativeY + 1 + innerHeight;
            guiGraphics.fill(relativeX + 1, bottom - filled, relativeX + 1 + innerWidth, bottom, COLOR_SOURCE);
            return;
        }
        // 竖条从底边往上铺
        GuiUtils.drawTiledSprite(guiGraphics, relativeX + 1, relativeY + 1 + innerHeight, 0, innerWidth, filled,
                sprite, SPRITE_SIZE, SPRITE_SIZE, 0, TilingDirection.UP_RIGHT);
    }

    /** 魔源贴图；取不到（例如客户端贴图集还没加载）时返回 null，调用方退回纯色填充。 */
    @Nullable
    private TextureAtlasSprite manaSprite() {
        if (!manaSpriteResolved) {
            manaSpriteResolved = true;
            manaSprite = Minecraft.getInstance()
                    .getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
                    .apply(MANA_STILL);
        }
        return manaSprite;
    }
}