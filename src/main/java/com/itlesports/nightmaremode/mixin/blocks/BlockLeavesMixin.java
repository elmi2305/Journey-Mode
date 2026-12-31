package com.itlesports.nightmaremode.mixin.blocks;

import btw.community.nightmaremode.NightmareMode;
import com.itlesports.nightmaremode.item.NMItems;
import com.itlesports.nightmaremode.item.items.ItemLeafRake;
import com.itlesports.nightmaremode.skill.SkillHandler;
import com.itlesports.nightmaremode.util.elements.NMEvents;
import com.itlesports.nightmaremode.agriculture.ChunkPollutionManager;
import com.itlesports.nightmaremode.network.PollutionVisualNet;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.src.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Random;

import static com.itlesports.nightmaremode.util.NMFields.CRIMSON_COLOR;

@Mixin(BlockLeaves.class)
public class BlockLeavesMixin extends BlockLeavesBase {
    @Shadow
    protected int[][][] adjacentTreeBlocks3D;

    public BlockLeavesMixin(int par1, Material par2Material, boolean par3) {
        super(par1, par2Material, par3);
    }


    @Override
    public int quantityDropped(Random par1Random) {
        return com.itlesports.nightmaremode.world.BalanceProfile.isEasy() ? (par1Random.nextInt(3) == 0 ? 1 : 0) : (par1Random.nextInt(8) == 0 ? 1 : 0);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void doHardness(int par1, CallbackInfo ci)
    {
        this.setHardness(0.08f);
    }
    @Override
    public boolean isBreakableBarricade(World world, int i, int j, int k, boolean advancedBreaker) {
        return false;
    }

    @Inject(method = "idDropped", at= @At("HEAD"),cancellable = true)
    private void allowAppleDrops(int metadata, Random rand, int fortuneModifier, CallbackInfoReturnable<Integer> cir){
        if(rand.nextInt(3) == 0){
            cir.setReturnValue(NMItems.twig.itemID);
            return;
        }
        cir.setReturnValue(NMItems.leaf.itemID);
    }



    @Override
    public void dropBlockAsItemWithChance(World world, int x, int y, int z, int metadata, float chance, int fortune) {
        if (world.isRemote) return;

        super.dropBlockAsItemWithChance(world, x, y, z, metadata, chance, fortune);
        if (com.itlesports.nightmaremode.world.BalanceProfile.isEasy() && world.rand.nextBoolean()) {
            int twigCount = world.rand.nextInt(2);
            if (twigCount > 0) {
                this.dropBlockAsItem_do(world, x, y, z, new ItemStack(NMItems.twig, twigCount));
            }
        }
        EntityPlayer player = world.getClosestPlayer(x + 0.5D, y + 0.5D, z + 0.5D, 8.0D);
        float bonus = player == null ? 0.0F : SkillHandler.getPlayerData(player).twigDropChanceBonus;
        if (bonus > 0.0F && world.rand.nextFloat() < bonus) {
            this.dropBlockAsItem_do(world, x, y, z, new ItemStack(NMItems.twig));
        }
        ItemStack held = player == null ? null : player.getCurrentEquippedItem();
        if (held != null && held.getItem() instanceof ItemLeafRake rake
                && world.rand.nextFloat() < rake.getTwigDropChance()) {
            this.dropBlockAsItem_do(world, x, y, z, new ItemStack(NMItems.twig));
        }
    }

    @Override
    public int tickRate(World w) {
        return 4;
    }

    @Environment(value = EnvType.CLIENT)
    @Inject(method = "colorMultiplier", at = @At("RETURN"), cancellable = true)
    private void tintPollutedLeaves(IBlockAccess blockAccess, int x, int y, int z, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(PollutionVisualNet.tintColor(cir.getReturnValue(), x, z));
    }

    @Inject(method = "breakBlock", at = @At("TAIL"))
    private void markCustomNeighborLeavesForDecay(World world, int x, int y, int z, int blockId, int meta, CallbackInfo ci) {
        if (!world.checkChunksExist(x - 2, y - 2, z - 2, x + 2, y + 2, z + 2)) return;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int nx = x + dx, ny = y + dy, nz = z + dz;
                    int neighborId = world.getBlockId(nx, ny, nz);
                    if (neighborId == 0 || neighborId == Block.leaves.blockID) continue;
                    Block neighbor = Block.blocksList[neighborId];
                    if (neighbor != null && neighbor.isLeafBlock(world, nx, ny, nz)) {
                        int neighborMeta = world.getBlockMetadata(nx, ny, nz);
                        if ((neighborMeta & 8) == 0) {
                            world.SetBlockMetadataWithNotify(nx, ny, nz, neighborMeta | 8, 4);
                        }
                    }
                }
            }
        }
    }

    @Inject(method = "updateAdjacentTreeBlockArray", at = @At("HEAD"), cancellable = true)
    private void fixNeighborCoordLeafDecayCheck(World world, int x, int y, int z, CallbackInfo ci) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    int nx = x + dx, ny = y + dy, nz = z + dz;
                    Block neighbor = Block.blocksList[world.getBlockId(nx, ny, nz)];
                    if (neighbor != null && neighbor.canSupportLeaves(world, nx, ny, nz)) {
                        this.adjacentTreeBlocks3D[dx + 16][dy + 16][dz + 16] = 0;
                    } else if (neighbor != null && neighbor.isLeafBlock(world, nx, ny, nz)) {
                        this.adjacentTreeBlocks3D[dx + 16][dy + 16][dz + 16] = -2;
                    } else {
                        this.adjacentTreeBlocks3D[dx + 16][dy + 16][dz + 16] = -1;
                    }
                }
            }
        }
        for (int dist = 1; dist <= 4; dist++) {
            for (int dx = -4; dx <= 4; dx++) {
                for (int dy = -4; dy <= 4; dy++) {
                    for (int dz = -4; dz <= 4; dz++) {
                        if (this.adjacentTreeBlocks3D[dx + 16][dy + 16][dz + 16] != dist - 1) continue;
                        if (this.adjacentTreeBlocks3D[dx + 15][dy + 16][dz + 16] == -2) this.adjacentTreeBlocks3D[dx + 15][dy + 16][dz + 16] = dist;
                        if (this.adjacentTreeBlocks3D[dx + 17][dy + 16][dz + 16] == -2) this.adjacentTreeBlocks3D[dx + 17][dy + 16][dz + 16] = dist;
                        if (this.adjacentTreeBlocks3D[dx + 16][dy + 15][dz + 16] == -2) this.adjacentTreeBlocks3D[dx + 16][dy + 15][dz + 16] = dist;
                        if (this.adjacentTreeBlocks3D[dx + 16][dy + 17][dz + 16] == -2) this.adjacentTreeBlocks3D[dx + 16][dy + 17][dz + 16] = dist;
                        if (this.adjacentTreeBlocks3D[dx + 16][dy + 16][dz + 15] == -2) this.adjacentTreeBlocks3D[dx + 16][dy + 16][dz + 15] = dist;
                        if (this.adjacentTreeBlocks3D[dx + 16][dy + 16][dz + 17] == -2) this.adjacentTreeBlocks3D[dx + 16][dy + 16][dz + 17] = dist;
                    }
                }
            }
        }
        ci.cancel();
    }

    @Inject(method = "updateTick", at = @At("HEAD"), cancellable = true)
    private void decayPollutedLeaves(World world, int x, int y, int z, Random random, CallbackInfo ci) {
        if (!world.isRemote && ChunkPollutionManager.isAtLeast(world, x, z, ChunkPollutionManager.BLIGHT_STARTS)
                && random.nextInt(8) == 0) {
            this.dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
            world.setBlockToAir(x, y, z);
            ci.cancel();
        }
    }
}
