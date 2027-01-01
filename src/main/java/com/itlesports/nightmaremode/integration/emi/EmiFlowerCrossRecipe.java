package com.itlesports.nightmaremode.integration.emi;

import com.itlesports.nightmaremode.agriculture.FlowerCross;
import com.itlesports.nightmaremode.block.blocks.BlockJourneyTerrain;
import emi.dev.emi.emi.EmiPort;
import emi.dev.emi.emi.api.recipe.EmiRecipe;
import emi.dev.emi.emi.api.recipe.EmiRecipeCategory;
import emi.dev.emi.emi.api.render.EmiTexture;
import emi.dev.emi.emi.api.stack.EmiIngredient;
import emi.dev.emi.emi.api.stack.EmiStack;
import emi.dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.src.ItemStack;
import net.minecraft.src.ResourceLocation;

import java.util.List;
import java.util.Locale;

public final class EmiFlowerCrossRecipe implements EmiRecipe {
    private final FlowerCross cross;
    private final ResourceLocation id;
    private final List<EmiIngredient> inputs;
    private final EmiStack output;

    public EmiFlowerCrossRecipe(FlowerCross cross) {
        this.cross = cross;
        this.id = new ResourceLocation("nightmare", "flower_crossbreeding/"
                + (supportsRecipeTree() ? "hybrid/" : "spread/") + cross.offspring().name().toLowerCase(Locale.ROOT));
        EmiStack first = retained(EmiStack.of(cross.first().flower));
        EmiStack second = retained(EmiStack.of(cross.second().flower));
        if (cross.terrain() == null) {
            this.inputs = List.of(first, second);
        } else {
            BlockJourneyTerrain block = cross.terrain().terrainBlock();
            EmiStack solid = retained(EmiStack.of(block));
            EmiIngredient terrain = block.supportsCobbled() ? EmiIngredient.of(List.of(solid,
                    retained(EmiStack.of(new ItemStack(block, 1, BlockJourneyTerrain.COBBLED))))) : solid;
            this.inputs = List.of(first, second, terrain);
        }
        this.output = EmiStack.of(cross.offspring().flower);
    }

    private static EmiStack retained(EmiStack stack) {
        return stack.setRemainder(stack.copy());
    }

    @Override public EmiRecipeCategory getCategory() { return NightmareEmiRegistry.FLOWER_CROSSBREEDING; }
    @Override public ResourceLocation getId() { return id; }
    @Override public List<EmiIngredient> getInputs() { return inputs; }
    @Override public List<EmiStack> getOutputs() { return List.of(output); }
    @Override public int getDisplayWidth() { return 132; }
    @Override public int getDisplayHeight() { return 54; }

    @Override
    public boolean supportsRecipeTree() {
        // A propagation recipe already requires the flower the tree is looking for.
        return cross.offspring() != cross.first() && cross.offspring() != cross.second();
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                if (row == 1 && col != 1) {
                    widgets.addSlot(inputs.get(col / 2), col * 18, row * 18)
                            .appendTooltip(EmiPort.translatable("emi.nightmare.mature_parent"));
                } else if (row == 1 && col == 1 && cross.terrain() != null) {
                    widgets.addSlot(inputs.get(2), 18, 18)
                            .appendTooltip(EmiPort.translatable("emi.nightmare.flower_terrain"));
                } else {
                    widgets.addSlot(col * 18, row * 18);
                    if (row == 1 && col == 1) {
                        String soil = cross.offspring().dimension == -1 ? "nether_farmland" : "empty_farmland";
                        widgets.addTooltipText(List.of(EmiPort.translatable("emi.nightmare." + soil)), 18, 18, 18, 18);
                    }
                }
            }
        }
        widgets.addTexture(EmiTexture.EMPTY_ARROW, 60, 19);
        widgets.addSlot(output, 98, 12).recipeContext(this);

        // EMI has one fixed output probability. Show the soil-dependent roll on the
        // card (also used by the tree preview) instead of costing plants per attempt.
        boolean fertilizableCenter = cross.terrain() == null;
        int low = cross.basePercent();
        int high = cross.chancePercent(FlowerCross.SOIL_THRESHOLD, fertilizableCenter);
        String odds = low == high ? high + "%" : low + "-" + high + "%";
        widgets.addText(EmiPort.literal(odds), low == high ? 95 : 84, 36, 0x404040, false);
        var spread = EmiPort.translatable("emi.nightmare.flower_spread", low);
        var soilLine = EmiPort.translatable("emi.nightmare.flower_soil", cross.offspring().likes.getDisplayName(),
                FlowerCross.SOIL_THRESHOLD, FlowerCross.SOIL_BONUS);
        widgets.addTooltipText(low == high
                ? List.of(spread)
                : fertilizableCenter
                ? List.of(spread, soilLine, EmiPort.translatable("emi.nightmare.flower_fertilizer", FlowerCross.FERTILIZER_BONUS))
                : List.of(spread, soilLine),
                84, 34, 48, 13);
    }
}
