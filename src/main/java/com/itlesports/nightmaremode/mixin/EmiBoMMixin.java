package com.itlesports.nightmaremode.mixin;

import com.itlesports.nightmaremode.integration.emi.EmiCisternRecipe;
import com.itlesports.nightmaremode.integration.emi.EmiCompoundRecipe;
import com.itlesports.nightmaremode.integration.emi.EmiCompoundStack;
import com.itlesports.nightmaremode.integration.emi.EmiFlowerCrossRecipe;
import emi.dev.emi.emi.api.EmiApi;
import emi.dev.emi.emi.api.recipe.EmiRecipe;
import emi.dev.emi.emi.api.recipe.EmiRecipeManager;
import emi.dev.emi.emi.api.stack.EmiStack;
import emi.dev.emi.emi.bom.BoM;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BoM.class, remap = false)
public abstract class EmiBoMMixin {
    @Inject(method = "reload", at = @At("TAIL"), remap = false)
    private static void addJourneyRecipeDefaults(CallbackInfo ci) {
        EmiRecipeManager manager = EmiApi.getRecipeManager();
        for (EmiRecipe recipe : manager.getRecipes()) {
            if (!(recipe instanceof EmiCisternRecipe || recipe instanceof EmiCompoundRecipe
                    || recipe instanceof EmiFlowerCrossRecipe)
                    || !recipe.supportsRecipeTree()) continue;
            for (EmiStack output : recipe.getOutputs()) {
                // Prefer the breeding recipe even when a flower has a separate habitat info entry.
                if (recipe instanceof EmiFlowerCrossRecipe || output instanceof EmiCompoundStack
                        || output.getChance() == 1.0F && manager.getRecipesByOutput(output).size() == 1) {
                    BoM.defaultRecipes.putIfAbsent(output, recipe);
                }
            }
        }
    }
}
