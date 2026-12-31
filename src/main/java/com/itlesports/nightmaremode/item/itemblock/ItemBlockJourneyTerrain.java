package com.itlesports.nightmaremode.item.itemblock;

import com.itlesports.nightmaremode.block.blocks.BlockJourneyTerrain;
import net.minecraft.src.ItemStack;

public class ItemBlockJourneyTerrain extends NMItemBlock {
    public ItemBlockJourneyTerrain(int id) {
        super(id);
        this.setHasSubtypes(true);
    }

    @Override
    public int getMetadata(int damage) {
        return damage == BlockJourneyTerrain.COBBLED ? BlockJourneyTerrain.COBBLED : 0;
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return stack.getItemDamage() == BlockJourneyTerrain.COBBLED
                ? super.getUnlocalizedName() + ".cobbled"
                : super.getUnlocalizedName();
    }
}
