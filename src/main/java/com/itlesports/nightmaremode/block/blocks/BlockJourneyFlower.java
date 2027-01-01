package com.itlesports.nightmaremode.block.blocks;

import btw.block.BTWBlocks;
import btw.block.blocks.PlanterBlock;
import com.itlesports.nightmaremode.agriculture.ChunkAttribute;
import com.itlesports.nightmaremode.agriculture.ChunkAttributeManager;
import com.itlesports.nightmaremode.agriculture.ChunkAttributes;
import com.itlesports.nightmaremode.agriculture.ChunkPollutionManager;
import com.itlesports.nightmaremode.agriculture.FlowerCross;
import com.itlesports.nightmaremode.agriculture.JourneyFlower;
import com.itlesports.nightmaremode.block.NMBlocks;
import com.itlesports.nightmaremode.item.items.ItemScythe;
import com.itlesports.nightmaremode.util.NMFields;
import com.itlesports.nightmaremode.worldgen.JourneyBiome;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.src.*;

import java.util.Random;

public final class BlockJourneyFlower extends BlockFlower {
    public static final int MATURE = 2;
    public static final int WILD = 3;
    private final JourneyFlower flower;
    @Environment(EnvType.CLIENT) private Icon[] stages;

    public BlockJourneyFlower(int id, JourneyFlower flower) {
        super(id, Material.plants);
        this.flower = flower;
        this.setTickRandomly(true);
        this.setHardness(0.2F);
        this.setStepSound(Block.soundGrassFootstep);
        this.setCreativeTab(null);
        this.setUnlocalizedName("ifhy" + flower.name + "Crop");
        this.setTextureName("nightmare:ifhy" + flower.name + "Crop");
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return super.canPlaceBlockAt(world, x, y, z) && (this.canPlant(world, x, y, z) || this.canGenerate(world, x, y, z));
    }

    @Override @Environment(EnvType.CLIENT)
    public void getSubBlocks(int id, CreativeTabs tab, java.util.List variants) {
        // Only the plantable item and seeds belong in item lists.
    }

    public boolean canPlant(World world, int x, int y, int z) {
        return y >= 1 && world.isAirBlock(x, y, z) && this.canPlantOnSoil(world, x, y - 1, z);
    }

    private boolean canPlantOnSoil(World world, int x, int y, int z) {
        if (this.flower.dimension == -1) {
            return world.provider.dimensionId == -1 && isNetherSoil(world.getBlockId(x, y, z));
        }
        return isAnyPlanter(world, x, y, z)
                || this.flower.dimension == world.provider.dimensionId && isAnyFarmland(world.getBlockId(x, y, z));
    }

    private boolean canAcceptCultivatedSoil(World world, int x, int y, int z) {
        int soil = world.getBlockId(x, y, z);
        if (this.flower.dimension == -1) {
            return isNetherSoil(soil);
        }
        return isAnyFarmland(soil) || isAnyPlanter(world, x, y, z);
    }

    private boolean isCrossTerrain(World world, int x, int y, int z) {
        JourneyBiome terrain = FlowerCross.requiredTerrain(this.flower);
        return terrain != null
                && this.flower.dimension == world.provider.dimensionId
                && world.getBlockId(x, y - 1, z) == terrain.terrainBlock().blockID;
    }

    private static boolean isAnyFarmland(int id) {
        return id == Block.tilledField.blockID || id == BTWBlocks.farmland.blockID || id == BTWBlocks.fertilizedFarmland.blockID
                || id == NMBlocks.netherFarmland.blockID;
    }

    private static boolean isNetherSoil(int id) {
        return id == NMBlocks.netherFarmland.blockID
                || NMBlocks.netherPlanter != null && id == NMBlocks.netherPlanter.blockID;
    }

    private static boolean isOverworldPlanter(World world, int x, int y, int z) {
        int id = world.getBlockId(x, y, z);
        if (id == BTWBlocks.planterWithSoil.blockID) return true;
        if (id == BTWBlocks.planter.blockID) {
            int meta = world.getBlockMetadata(x, y, z);
            return meta == PlanterBlock.TYPE_SOIL || meta == PlanterBlock.TYPE_SOIL_FERTILIZED;
        }
        return false;
    }

    private static boolean isAnyPlanter(World world, int x, int y, int z) {
        return isOverworldPlanter(world, x, y, z)
                || NMBlocks.netherPlanter != null && world.getBlockId(x, y, z) == NMBlocks.netherPlanter.blockID;
    }

    public boolean canGenerate(World world, int x, int y, int z) {
        if (y < 1 || this.flower.dimension != world.provider.dimensionId || FlowerCross.isHybrid(this.flower)) return false;
        if (this.flower == JourneyFlower.DEEP_KELP) {
            return world.getBlockId(x, y, z) == Block.waterStill.blockID && world.getBlockMetadata(x, y, z) == 0
                    && this.canGrowWild(world, x, y, z);
        }
        boolean clear = world.isAirBlock(x, y, z)
                || this.flower == JourneyFlower.FROST_FLOWER
                && world.getBlockId(x, y, z) == Block.snow.blockID && world.getBlockMetadata(x, y, z) == 0;
        return clear && this.canGrowWild(world, x, y, z);
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        if (y < 1) return false;
        if (this.canPlantOnSoil(world, x, y - 1, z)) return true;
        if (this.isCrossTerrain(world, x, y, z)) return true;
        return this.flower.dimension == world.provider.dimensionId
                && world.getBlockMetadata(x, y, z) == WILD && this.canGrowWild(world, x, y, z);
    }

    private boolean canGrowWild(World world, int x, int y, int z) {
        int soil = world.getBlockId(x, y - 1, z);
        if (world.provider.dimensionId == 0) {
            JourneyBiome biome = JourneyBiome.at(world.getBiomeGenForCoords(x, z));
            if (biome != null && biome.wildFlower == this.flower && biome.supportsTree(soil)) return true;
        }
        return switch (this.flower) {
            case ASHROOT, EMBER_FLOWER, ASH_FERN -> soil == Block.netherrack.blockID;
            case DARK_MUSHROOM -> soil == NMBlocks.underGrass.blockID || soil == NMBlocks.underFlowerDirts.blockID
                    || soil == Block.grass.blockID || soil == Block.dirt.blockID;
            case SUN_GRASS -> soil == Block.sand.blockID || soil == Block.sandStone.blockID;
            case CLIFF_MOSS -> soil == Block.stone.blockID;
            case MAGMA_BLOSSOM, RIME_BELL -> false; // Only matching expedition biome substrates, handled above.
            case DEEP_KELP -> (soil == Block.stone.blockID || soil == Block.gravel.blockID || soil == Block.sand.blockID)
                    && world.getBlockMaterial(x, y + 1, z) == Material.water;
            case FROST_FLOWER -> soil == Block.snow.blockID || soil == Block.blockSnow.blockID || soil == Block.ice.blockID
                    || soil == Block.grass.blockID || soil == Block.dirt.blockID;
            default -> soil == Block.grass.blockID || soil == Block.dirt.blockID;
        };
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        super.updateTick(world, x, y, z, random);
        if (world.isRemote || world.getBlockId(x, y, z) != this.blockID || !canGrow(world, x, z)) return;
        int stage = world.getBlockMetadata(x, y, z);
        if (stage < MATURE) {
            if (random.nextFloat() < this.growthChance(world, x, z)) {
                world.setBlockMetadataWithNotify(x, y, z, stage + 1, stage + 1 == MATURE ? 3 : 2);
            }
            return;
        }
        if (this.flower.dimension != world.provider.dimensionId) return;
        // Only the west or north parent rolls, once per pair on its random tick.
        this.tryCross(world, x, y, z, 1, 0, random);
        this.tryCross(world, x, y, z, 0, 1, random);
    }

    private static boolean canGrow(World world, int x, int z) {
        return !ChunkPollutionManager.isAtLeast(world, x, z, ChunkPollutionManager.GRASS_STOPS_SPREADING);
    }

    private float growthChance(World world, int x, int z) {
        ChunkAttributes attributes = ChunkAttributeManager.get(world, x, z);
        float preference = attributes.get(this.flower.likes);
        if (this.flower.dislikes != null) preference -= attributes.get(this.flower.dislikes) * 0.65F;
        return 0.34F * Math.max(0.30F, 0.65F + preference / ChunkAttributes.MAX_VALUE);
    }

    private void tryCross(World world, int x, int y, int z, int dx, int dz, Random random) {
        int cx = x + dx, cz = z + dz;
        if (!world.blockExists(cx, y, cz) || !world.isAirBlock(cx, y, cz)) return;
        FlowerCross cross = this.crossAt(world, cx, y, cz, dx, dz);
        if (cross == null || !canGrow(world, cx, cz)) return;
        ChunkAttribute preferred = cross.offspring().likes;
        float soil = ChunkAttributeManager.get(world, cx, cz).get(preferred);
        boolean fertilized = ChunkAttributeManager.hasActiveFertilizer(world, cx, y - 1, cz);
        if (random.nextInt(100) < cross.chancePercent(soil, fertilized)) {
            world.setBlock(cx, y, cz, cross.offspring().block.blockID, 0, 3);
        }
    }

    private FlowerCross crossAt(World world, int cx, int y, int cz, int dx, int dz) {
        int bx = cx + dx, bz = cz + dz;
        if (!world.blockExists(bx, y, bz)) return null;
        if (!(Block.blocksList[world.getBlockId(bx, y, bz)] instanceof BlockJourneyFlower other)
                || world.getBlockMetadata(bx, y, bz) < MATURE) return null;
        FlowerCross cross = FlowerCross.find(this.flower, other.flower);
        if (cross == null) return null;
        if (cross.terrain() != null) {
            return world.getBlockId(cx, y - 1, cz) == cross.terrain().terrainBlock().blockID ? cross : null;
        }
        return cross.offspring().block.canAcceptCultivatedSoil(world, cx, y - 1, cz) ? cross : null;
    }

    @Override
    public int idPicked(World world, int x, int y, int z) {
        return this.flower.flower.itemID;
    }

    @Override
    protected boolean canSilkHarvest(int metadata) {
        return false;
    }

    // The dispenser must eject a loose flower, never store the crop block as an item.
    @Override
    public ItemStack getStackRetrievedByBlockDispenser(World world, int x, int y, int z) {
        return null;
    }

    @Override
    public boolean isBlockDestroyedByBlockDispenser(int metadata) {
        return metadata >= MATURE;
    }

    @Override
    public void onRemovedByBlockDispenser(World world, int x, int y, int z) {
        if (world.isRemote || world.getBlockMetadata(x, y, z) < MATURE) return;
        super.onRemovedByBlockDispenser(world, x, y, z);
        this.dropBlockAsItem_do(world, x, y, z, new ItemStack(this.flower.flower));
    }

    @Override
    public boolean getPreventsFluidFlow(World world, int x, int y, int z, Block fluid) {
        if (fluid.blockMaterial == Material.water) {
            if (world.getBlockMetadata(x, y, z) < MATURE) return true;
            // After harvesting the center, the next flow tick must not wash away the parents.
            for (int side = 2; side <= 5; side++) {
                int dx = Facing.offsetsXForSide[side], dz = Facing.offsetsZForSide[side];
                int cx = x + dx, cz = z + dz;
                if (world.blockExists(cx, y, cz) && world.getBlockMaterial(cx, y, cz) == Material.water
                        && this.crossAt(world, cx, y, cz, dx, dz) != null) return true;
            }
        }
        return super.getPreventsFluidFlow(world, x, y, z, fluid);
    }

    @Override
    public int idDropped(int metadata, Random random, int fortune) {
        return metadata >= MATURE ? this.flower.flower.itemID : this.flower.seeds.itemID;
    }

    @Override
    public void harvestBlock(World world, EntityPlayer player, int x, int y, int z, int metadata) {
        ItemStack tool = player.getCurrentEquippedItem();
        if (metadata >= MATURE && tool != null && tool.getItem() instanceof ItemScythe) {
            this.dropBlockAsItem_do(world, x, y, z, new ItemStack(this.flower.seeds, FlowerCross.isHybrid(this.flower) ? 1 : 2));
            return;
        }
        super.harvestBlock(world, player, x, y, z, metadata);
    }

    @Override public String getModId() { return NMFields.modID; }

    @Override @Environment(EnvType.CLIENT)
    public void registerIcons(IconRegister register) {
        this.stages = new Icon[3];
        for (int i = 0; i < this.stages.length; i++) {
            this.stages[i] = register.registerIcon("nightmare:ifhy" + this.flower.name + "Crop_stage_" + i);
        }
        this.blockIcon = this.stages[MATURE];
    }

    @Override @Environment(EnvType.CLIENT)
    public Icon getIcon(int side, int metadata) {
        return this.stages[Math.min(MATURE, metadata)];
    }
}
