package com.jorgen233.mekars.client.screen.imbuement;

import com.jorgen233.mekars.network.SyncImbuementRecipesPayload;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * 配方条目提示行的公共拼接：产物 + 主输入。
 */
final class RecipeEntryTooltip {

    static void appendCoreLines(List<Component> lines, SyncImbuementRecipesPayload.RecipeEntry entry) {
        lines.add(Component.translatable("mekars.gui.recipe_output", entry.output().getHoverName()));
        if (!entry.inputGhost().isEmpty()) {
            lines.add(Component.translatable("mekars.gui.recipe_input", entry.inputGhost().getHoverName()));
        }
    }

    private RecipeEntryTooltip() {
    }
}
