package com.jorgen233.mekars.client.screen.imbuement;

import mekanism.client.gui.IGuiWrapper;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/**
 * 配方图标右下角的主输入缩略图。
 *
 * <p>同一个产物可能对应多条配方（例如青金石 / 紫水晶都能灌成源宝石），只看产物图标分不出是哪条，
 * 所以把主输入缩到 1/4 画在右下角。选择面板的格子与侧栏的「选择配方」页签共用同一套几何，
 * 两边看起来才一致。</p>
 *
 * <p>绘制要点：</p>
 * <ul>
 *   <li>只有一层贴图，不描边、不垫底——角标的存在感靠小尺寸本身，加边框反而会和格子的描边打架；</li>
 *   <li>z 抬 100，画在产物图标之上，否则会被主图标盖住。</li>
 * </ul>
 */
final class RecipeInputBadge {

    /** 相对图标左上角的偏移，让缩略图落在右下角 1/4 的位置。 */
    private static final int INSET = 8;
    /** 缩略图边长：正好是 16×16 图标的 1/4。 */
    private static final int SIZE = 8;
    /** 物品渲染缩放：一半边长。 */
    private static final float SCALE = 0.5F;
    /** 抬高的 z，压过产物图标的 150。 */
    private static final float Z = 100.0F;

    /**
     * 在图标左上角为 {@code (originX, originY)} 的 16×16 图标右下角画主输入缩略图。
     *
     * @param stack 主输入的代表物品；为空时什么都不画
     */
    static void render(IGuiWrapper gui, GuiGraphics graphics, ItemStack stack, int originX, int originY) {
        if (stack.isEmpty()) {
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, Z);
        gui.renderItem(graphics, stack, originX + INSET, originY + INSET, SCALE);
        graphics.pose().popPose();
    }

    private RecipeInputBadge() {
    }
}