package com.itlesports.nightmaremode.block.blocks;

import api.block.blocks.FallingFullBlock;
import com.itlesports.nightmaremode.util.NMFields;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.src.*;

import java.util.List;
import java.util.Random;

public final class BlockJourneyTerrain extends FallingFullBlock {
    public static final int SOLID = 0;
    public static final int LOOSE = 1;
    public static final int COBBLED = 2;

    private int badBreakPileItemId = 0;
    private boolean supportsCobbled = false;
    private String cobbledTextureName;
    @Environment(EnvType.CLIENT)
    private Icon cobbledIcon;

    public BlockJourneyTerrain(int id, Material material) {
        super(id, material);
    }

    public BlockJourneyTerrain setBadBreakPile(int itemId) {
        this.badBreakPileItemId = itemId;
        return this;
    }

    public BlockJourneyTerrain enableCobbled(String cobbledTextureName) {
        this.supportsCobbled = true;
        this.cobbledTextureName = cobbledTextureName;
        this.setPicksEffectiveOn();
        this.setChiselsEffectiveOn();
        return this;
    }

    public boolean supportsCobbled() {
        return this.supportsCobbled;
    }

    private static boolean isFallingMetadata(int metadata) {
        return metadata == LOOSE || metadata == COBBLED;
    }

    @Override
    public String getModId() {
        return NMFields.modID;
    }

    // worldgen writes zero. normal stacks place loose (1); cobbled stacks place cobbled (2).
    @Override
    public int onBlockPlaced(World world, int x, int y, int z, int side,
                             float hitX, float hitY, float hitZ, int metadata) {
        return this.supportsCobbled && metadata == COBBLED ? COBBLED : LOOSE;
    }

    @Override
    public int damageDropped(int metadata) {
        return this.supportsCobbled && metadata == COBBLED ? COBBLED : SOLID;
    }

    @Override
    public int getHarvestToolLevel(IBlockAccess blockAccess, int x, int y, int z) {
        if (this.supportsCobbled) {
            return blockAccess.getBlockMetadata(x, y, z) == COBBLED ? 0 : 2;
        }
        return super.getHarvestToolLevel(blockAccess, x, y, z);
    }

    @Override
    public int getEfficientToolLevel(IBlockAccess blockAccess, int x, int y, int z) {
        if (this.supportsCobbled) {
            return 0;
        }
        return super.getEfficientToolLevel(blockAccess, x, y, z);
    }

    @Override
    public boolean canConvertBlock(ItemStack stack, World world, int x, int y, int z) {
        return this.supportsCobbled && world.getBlockMetadata(x, y, z) != COBBLED;
    }

    @Override
    public boolean convertBlock(ItemStack stack, World world, int x, int y, int z, int side) {
        if (!this.supportsCobbled || world.getBlockMetadata(x, y, z) == COBBLED) {
            return false;
        }
        world.setBlockMetadataWithNotify(x, y, z, COBBLED, 3);
        if (!world.isRemote) {
            world.playAuxSFX(2001, x, y, z, this.blockID);
            this.scheduleCheckForFall(world, x, y, z);
        }
        return true;
    }

    @Override
    public boolean dropComponentItemsOnBadBreak(World world, int x, int y, int z, int metadata, float chanceOfDrop) {
        if (this.badBreakPileItemId > 0) {
            this.dropItemsIndividually(world, x, y, z, this.badBreakPileItemId, 6, 0, chanceOfDrop);
            return true;
        }
        // Cobbled biome stone never converts into vanilla loose cobblestone.
        if (this.supportsCobbled && metadata == COBBLED) {
            this.dropItemsIndividually(world, x, y, z, this.blockID, 1, COBBLED, chanceOfDrop);
            return true;
        }
        return false;
    }

    @Override
    public void scheduleCheckForFall(World world, int x, int y, int z) {
        if (isFallingMetadata(world.getBlockMetadata(x, y, z))) super.scheduleCheckForFall(world, x, y, z);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        int meta = world.getBlockMetadata(x, y, z);
        if (world.isRemote || !isFallingMetadata(meta)) return;
        if (world.checkChunksExist(x - 32, y - 32, z - 32, x + 32, y + 32, z + 32)) {
            super.updateTick(world, x, y, z, random);
        } else if (canFallIntoBlockAtPos(world, x, y - 1, z)) {
            // the base instant fall at chunk borders drops metadata and would solidify the block.
            world.setBlockToAir(x, y, z);
            while (y > 0 && canFallIntoBlockAtPos(world, x, y - 1, z)) --y;
            if (y > 0) world.setBlock(x, y, z, blockID, meta, 3);
        }
    }

    @Override
    @Environment(EnvType.CLIENT)
    public void getSubBlocks(int id, CreativeTabs tab, List list) {
        list.add(new ItemStack(id, 1, SOLID));
        if (this.supportsCobbled) {
            list.add(new ItemStack(id, 1, COBBLED));
        }
    }

    @Override
    @Environment(EnvType.CLIENT)
    public void registerIcons(IconRegister register) {
        super.registerIcons(register);
        if (this.supportsCobbled && this.cobbledTextureName != null) {
            this.cobbledIcon = register.registerIcon(this.cobbledTextureName);
        }
    }

    @Override
    @Environment(EnvType.CLIENT)
    public Icon getIcon(int side, int metadata) {
        if (this.supportsCobbled && metadata == COBBLED && this.cobbledIcon != null) {
            return this.cobbledIcon;
        }
        return super.getIcon(side, metadata);
    }
}
