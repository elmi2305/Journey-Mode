package com.itlesports.nightmaremode.block.blocks;

import btw.block.blocks.PlanterBlockSoil;
import com.itlesports.nightmaremode.agriculture.ChunkAttribute;
import com.itlesports.nightmaremode.agriculture.ChunkAttributeManager;
import com.itlesports.nightmaremode.block.tileEntities.CisternTileEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.src.*;

/** Fertile netherrack planter for Nether crops and flowers. Never reverts when dry and never grows weeds. */
public class BlockNetherPlanter extends PlanterBlockSoil {
    private static final int EXTRA_HYDRATION_RANGE = 2;

    @Environment(EnvType.CLIENT)
    private Icon iconTopWet;
    @Environment(EnvType.CLIENT)
    private Icon iconTopDry;

    public BlockNetherPlanter(int id) {
        super(id);
        this.setUnlocalizedName("ifhyNetherPlanter");
        this.setCreativeTab(CreativeTabs.tabDecorations);
    }

    @Override
    @Environment(EnvType.CLIENT)
    public void registerIcons(IconRegister register) {
        super.registerIcons(register);
        this.iconTopWet = register.registerIcon("nightmare:ifhyNetherPlanterTopWet");
        this.iconTopDry = register.registerIcon("nightmare:ifhyNetherPlanterTopDry");
    }

    @Override
    @Environment(EnvType.CLIENT)
    public Icon getIcon(int side, int metadata) {
        if (side == 1) {
            return this.getIsHydrated(metadata) ? this.iconTopWet : this.iconTopDry;
        }
        return this.blockIcon;
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        super.onBlockAdded(world, x, y, z);
        if (!world.isRemote && (this.hasIrrigatingBlocks(world, x, y, z) || world.isRainingAtPos(x, y + 1, z))) {
            this.setIsHydrated(world, x, y, z, true);
        }
    }

    @Override
    protected boolean hasIrrigatingBlocks(World world, int x, int y, int z) {
        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        int baseRange = (biome.getEnableSnow() || biome.canRainInBiome()) ? 4 : 2;
        int range = baseRange + EXTRA_HYDRATION_RANGE;
        for (int checkX = x - range; checkX <= x + range; ++checkX) {
            for (int checkY = y - 1; checkY <= y + 1; ++checkY) {
                for (int checkZ = z - range; checkZ <= z + range; ++checkZ) {
                    if (world.getBlockMaterial(checkX, checkY, checkZ) == Material.water) {
                        return true;
                    }
                    TileEntity tile = world.getBlockTileEntity(checkX, checkY, checkZ);
                    if (tile instanceof CisternTileEntity
                            && ((CisternTileEntity) tile).getFluid() == CisternTileEntity.FLUID_LAVA) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    public boolean attemptToApplyFertilizerTo(World world, int x, int y, int z) {
        return ChunkAttributeManager.applyFertilizer(world, x, y, z, ChunkAttribute.NITROGEN);
    }

    @Override
    public boolean getIsFertilizedForPlantGrowth(World world, int x, int y, int z) {
        return ChunkAttributeManager.hasActiveFertilizer(world, x, y, z)
                || super.getIsFertilizedForPlantGrowth(world, x, y, z);
    }

    @Override
    public void notifyOfFullStagePlantGrowthOn(World world, int x, int y, int z, Block plant) {
        if (!ChunkAttributeManager.hasActiveFertilizer(world, x, y, z)) {
            super.notifyOfFullStagePlantGrowthOn(world, x, y, z, plant);
        }
    }
}
