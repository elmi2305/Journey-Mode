package com.itlesports.nightmaremode.mixin.blocks;

import api.block.blocks.CropsBlock;
import btw.block.blocks.HempCropBlockRoots;
import com.itlesports.nightmaremode.agriculture.ChunkAttributeManager;
import com.itlesports.nightmaremode.agriculture.ChunkPollutionManager;
import com.itlesports.nightmaremode.block.NMBlocks;
import net.minecraft.src.Block;
import net.minecraft.src.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CropsBlock.class)
public class CropsBlockMixin {
    @Inject(method = "canGrowOnBlock", at = @At("HEAD"), cancellable = true)
    private void restrictNetherHempRootsSoil(World world, int x, int y, int z, CallbackInfoReturnable<Boolean> cir) {
        if (world.provider.dimensionId == -1 && (Object)this instanceof HempCropBlockRoots) {
            int id = world.getBlockId(x, y, z);
            cir.setReturnValue(id == NMBlocks.netherFarmland.blockID
                    || NMBlocks.netherPlanter != null && id == NMBlocks.netherPlanter.blockID);
        }
    }

    @Inject(method = "incrementGrowthLevel", at = @At("HEAD"), cancellable = true)
    private void requireChunkResources(World world, int x, int y, int z, CallbackInfo ci) {
        if (ChunkPollutionManager.isAtLeast(world, x, z, ChunkPollutionManager.BIOLOGICAL_DAMAGE)) {
            world.setBlockToAir(x, y, z);
            ci.cancel();
            return;
        }
        if (!ChunkAttributeManager.canPlantGrow(world, x, z, (Block)(Object)this)) {
            ci.cancel();
        }
    }

    @Inject(method = "incrementGrowthLevel", at = @At("TAIL"))
    private void consumeChunkResources(World world, int x, int y, int z, CallbackInfo ci) {
        ChunkAttributeManager.consumeForGrowth(world, x, z, (Block)(Object)this);
    }
}
