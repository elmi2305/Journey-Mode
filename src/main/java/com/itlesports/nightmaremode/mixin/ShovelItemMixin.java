package com.itlesports.nightmaremode.mixin;

import api.item.items.ShovelItem;
import api.world.difficulty.DifficultyParam;
import net.minecraft.src.Block;
import net.minecraft.src.Item;
import net.minecraft.src.ItemStack;
import net.minecraft.src.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ShovelItem.class)
public class ShovelItemMixin {
    @Inject(method = "canHarvestBlock", at = @At("HEAD"), cancellable = true)
    private void woodShovelDropsPiles(ItemStack stack, World world, Block block, int x, int y, int z,
                                      CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this == Item.shovelWood && block != Block.blockClay
                && world.getDifficultyParameter(DifficultyParam.DoesStoneShovelDropPiles.class)) {
            cir.setReturnValue(false);
        }
    }
}
