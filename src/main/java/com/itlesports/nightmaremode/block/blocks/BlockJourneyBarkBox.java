package com.itlesports.nightmaremode.block.blocks;

import btw.block.blocks.BarkBoxBlock;
import com.itlesports.nightmaremode.mixin.blocks.BarkBoxBlockAccessor;
import com.itlesports.nightmaremode.util.NMFields;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.src.IconRegister;
import net.minecraft.src.Item;
import net.minecraft.src.World;

public final class BlockJourneyBarkBox extends BarkBoxBlock {
    private final Item barkItem;
    private final String openTopTexture;

    public BlockJourneyBarkBox(int blockId, String unlocalizedName, String logTexture, String openTopTexture, Item barkItem) {
        super(blockId, 0);
        this.barkItem = barkItem;
        this.openTopTexture = openTopTexture;
        this.setUnlocalizedName(unlocalizedName);
        this.setTextureName(logTexture);
    }

    @Override
    public String getModId() {
        return NMFields.modID;
    }

    @Override
    public boolean dropComponentItemsOnBadBreak(World world, int x, int y, int z, int metadata, float chanceOfDrop) {
        this.dropItemsIndividually(world, x, y, z, this.barkItem.itemID, 2, 0, chanceOfDrop);
        return true;
    }

    @Override
    @Environment(EnvType.CLIENT)
    public void registerIcons(IconRegister register) {
        this.blockIcon = register.registerIcon(this.getTextureName());
        ((BarkBoxBlockAccessor)(Object)this).nm$setIconBaseOpenTop(register.registerIcon(this.openTopTexture));
    }
}
