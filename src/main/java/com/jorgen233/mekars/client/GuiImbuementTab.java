package com.jorgen233.mekars.client;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.machine.imbuement.ImbuementMachineTile;
import com.jorgen233.mekars.network.SyncImbuementRecipesPayload;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.tab.window.GuiWindowCreatorTab;
import mekanism.client.gui.element.window.GuiWindow;
import mekanism.client.gui.tooltip.TooltipUtils;
import mekanism.client.render.MekanismRenderer;
import mekanism.common.inventory.container.SelectedWindowData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * 灌注机侧栏的「选择配方」页签。
 *
 * <p>走 Mek 的 {@link GuiWindowCreatorTab}：点击 = 新建配方选择悬浮窗压进窗口栈、把自己置灰；
 * 窗口关闭时由 {@link GuiWindowCreatorTab} 通过 {@code elementSupplier} 把页签复活。
 * 因此屏幕必须把页签存进字段，{@code elementSupplier} 直接返回该字段，不能每次新建实例。</p>
 *
 * <p>页签内圈（18×18）显示当前选中配方的产物图标；没有选中配方（或配方代际对不上）时才画页签自己的掩膜，
 * 这样"当前选了哪个配方"在面板外也一眼可见。</p>
 *
 * <p>几何值全部写死：左侧栏固定 {@code x = -26}（完全伸出面板外），y=62 是本机左侧栏的空位
 * （侧配置 6、物流 34 已被占用）。图标为 18×18 单色掩膜，颜色由 {@link #colorTab} 决定。</p>
 */
public class GuiImbuementTab extends GuiWindowCreatorTab<ImbuementMachineTile, GuiImbuementTab> {

    /** 页签图标：18×18 单色掩膜（{@code assets/mekars/gui/tabs/imbuement.png}），仅在无产物时显示。 */
    private static final ResourceLocation ICON =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "gui/tabs/imbuement.png");

    /** 页签着色：与界面的魔源条同一个紫色。 */
    private static final int TAB_COLOR = 0xFF8A4FD0;

    /** 左侧栏 x：26 宽完全伸出面板外。 */
    private static final int TAB_X = -26;
    /** 左侧栏空位 y（侧配置 6 / 物流 34 之外）。 */
    private static final int TAB_Y = 62;
    /** 侧栏本体高度（宽固定 26，高度 26 是 Mek 单行页签的标准值）。 */
    private static final int TAB_HEIGHT = 26;
    /** 图标边长（内嵌 18×18，边框由基类按 (26-18)/2 算出）。 */
    private static final int ICON_SIZE = 18;

    public GuiImbuementTab(IGuiWrapper gui, ImbuementMachineTile tile, Supplier<GuiImbuementTab> elementSupplier) {
        super(ICON, gui, tile, TAB_X, TAB_Y, TAB_HEIGHT, ICON_SIZE, true, elementSupplier);
        setTooltip(TooltipUtils.create(Component.translatable("mekars.gui.select_recipe")));
    }

    @Override
    protected void colorTab(GuiGraphics guiGraphics) {
        MekanismRenderer.color(guiGraphics, TAB_COLOR);
    }

    /**
     * 内圈内容：有选中配方就画产物（16×16，居中进 18×18），否则退回掩膜。
     *
     * <p>基类已画完页签本体与按钮底纹，此时着色也已复位，物品图标不会被染成紫色。</p>
     */
    @Override
    protected void drawBackgroundOverlay(GuiGraphics guiGraphics) {
        SyncImbuementRecipesPayload.RecipeEntry entry = selectedEntry();
        if (entry == null || entry.output().isEmpty()) {
            super.drawBackgroundOverlay(guiGraphics);
            return;
        }
        gui().renderItem(guiGraphics, entry.output(), getButtonX() + 1, getButtonY() + 1);
    }

    /** 当前选中的配方条目；未选中或代际对不上返回 null。 */
    @Nullable
    private SyncImbuementRecipesPayload.RecipeEntry selectedEntry() {
        return ClientImbuementData.entry(dataSource.getCatalogGeneration(), dataSource.getSelectedIndex());
    }

    @Override
    protected GuiWindow createWindow(SelectedWindowData windowData) {
        return GuiImbuementPickerWindow.open(gui(), dataSource, windowData);
    }

    @Override
    protected SelectedWindowData getNextWindowData() {
        // 配方窗口不记忆位置、不可图钉：UNSPECIFIED 的 saveName 为 null，Mek 会跳过配置读写
        return SelectedWindowData.UNSPECIFIED;
    }
}