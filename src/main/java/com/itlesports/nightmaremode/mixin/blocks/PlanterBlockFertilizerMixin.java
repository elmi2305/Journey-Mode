package com.itlesports.nightmaremode.mixin.blocks;

import btw.block.blocks.PlanterBlock;
import btw.block.blocks.PlanterBlockSoil;
import com.itlesports.nightmaremode.agriculture.ChunkAttributeManager;
import net.minecraft.src.Block;
import net.minecraft.src.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;

@Mixin({PlanterBlockSoil.class, PlanterBlock.class})
public class PlanterBlockFertilizerMixin {
    @Inject(method = "updateTick", at = @At("TAIL"))
    private void expireChunkFertilizer(World world, int x, int y, int z, Random random, CallbackInfo ci) {
        ChunkAttributeManager.expireFertilizer(world, x, y, z);
    }

    @Inject(method = "notifyOfFullStagePlantGrowthOn", at = @At("HEAD"), cancellable = true)
    private void preserveTimedChunkFertilizer(World world, int x, int y, int z, Block plant, CallbackInfo ci) {
        if (ChunkAttributeManager.hasActiveFertilizer(world, x, y, z)) {
            ci.cancel();
        }
    }
}
