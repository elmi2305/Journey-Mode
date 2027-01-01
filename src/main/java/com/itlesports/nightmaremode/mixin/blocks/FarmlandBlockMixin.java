package com.itlesports.nightmaremode.mixin.blocks;

import btw.block.blocks.FarmlandBlock;
import btw.block.blocks.FarmlandBlockBase;
import com.itlesports.nightmaremode.agriculture.ChunkAttributeManager;
import com.itlesports.nightmaremode.block.blocks.BlockJourneyFlower;
import net.minecraft.src.Block;
import net.minecraft.src.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;

@Mixin(FarmlandBlock.class)
public abstract class FarmlandBlockMixin extends FarmlandBlockBase {
    @Shadow
    protected abstract void setWeedsGrowthLevel(World world, int i, int j, int k, int iGrowthLevel);

    protected FarmlandBlockMixin(int iBlockID) {
        super(iBlockID);
    }

    @Inject(method = "updateTick", at = @At("TAIL"))
    private void expireChunkFertilizer(
            World world,
            int x,
            int y,
            int z,
            Random random,
            CallbackInfo ci
    ) {
        ChunkAttributeManager.expireFertilizer(world, x, y, z);
    }

    @Inject(method = "notifyOfPlantAboveRemoved", at = @At("HEAD"), cancellable = true)
    private void keepFarmlandForJourneyFlowers(
            World world,
            int x,
            int y,
            int z,
            Block plant,
            CallbackInfo ci
    ) {
        if (plant instanceof BlockJourneyFlower) {
            ci.cancel();
        }
    }

    @Inject(method = "updateWeedGrowth", at = @At("HEAD"), cancellable = true)
    private void slowWeedsInNether(
            World world,
            int x,
            int y,
            int z,
            Random random,
            CallbackInfo ci
    ) {
        if (world.provider.dimensionId == -1 && random.nextInt(5) != 0) {
            ci.cancel();
        }
    }
}
