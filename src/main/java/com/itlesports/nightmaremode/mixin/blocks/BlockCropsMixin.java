package com.itlesports.nightmaremode.mixin.blocks;

import btw.block.blocks.HempCropBlock;
import com.itlesports.nightmaremode.agriculture.ChunkAttributeManager;
import com.itlesports.nightmaremode.block.NMBlocks;
import net.minecraft.src.Block;
import net.minecraft.src.BlockCrops;
import net.minecraft.src.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockCrops.class)
public class BlockCropsMixin {
    @Inject(method = "canGrowOnBlock", at = @At("HEAD"), cancellable = true)
    private void restrictNetherHempSoil(World world, int x, int y, int z, CallbackInfoReturnable<Boolean> cir) {
        if (world.provider.dimensionId == -1 && (Object)this instanceof HempCropBlock) {
            int id = world.getBlockId(x, y, z);
            cir.setReturnValue(id == NMBlocks.netherFarmland.blockID
                    || NMBlocks.netherPlanter != null && id == NMBlocks.netherPlanter.blockID);
        }
    }

    @Inject(method = {"incrementGrowthLevel", "fertilize"}, at = @At("HEAD"), cancellable = true)
    private void requireChunkResources(World world, int x, int y, int z, CallbackInfo ci) {
        if (!ChunkAttributeManager.canPlantGrow(world, x, z, (Block)(Object)this)) {
            ci.cancel();
        }
    }

    @Inject(method = "incrementGrowthLevel", at = @At("TAIL"))
    private void consumeChunkResources(World world, int x, int y, int z, CallbackInfo ci) {
        Block crop = (Block)(Object)this;
        if (ChunkAttributeManager.isSupportedPlant(crop)) {
            ChunkAttributeManager.consumeForGrowth(world, x, z, crop);
        }
    }
}
