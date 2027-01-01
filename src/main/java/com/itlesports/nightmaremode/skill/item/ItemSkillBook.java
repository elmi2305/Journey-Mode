package com.itlesports.nightmaremode.skill.item;

import com.itlesports.nightmaremode.item.items.template.NetherItem;
import com.itlesports.nightmaremode.skill.SkillHandler;
import com.itlesports.nightmaremode.skill.SkillNet;
import com.itlesports.nightmaremode.skill.gui.GuiSkillTree;
import net.minecraft.src.CreativeTabs;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.EntityPlayerMP;
import net.minecraft.src.ItemStack;
import net.minecraft.src.Minecraft;
import net.minecraft.src.World;

public class ItemSkillBook extends NetherItem {
    private final SkillBookTier tier;

    public ItemSkillBook(int id) {
        this(id, SkillBookTier.BASIC);
    }

    public ItemSkillBook(int id, SkillBookTier tier) {
        super(id);
        this.tier = tier;
        this.setCreativeTab(CreativeTabs.tabMisc);
        this.setMaxStackSize(1);
    }

    public static boolean isSkillBook(ItemStack stack) {
        return tierOf(stack) != null;
    }

    public static SkillBookTier tierOf(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemSkillBook book ? book.tier : null;
    }

    public static boolean hasAny(EntityPlayer player) {
        return highestTier(player) != null;
    }

    public static SkillBookTier highestTier(EntityPlayer player) {
        if (player == null) return null;
        SkillBookTier best = null;
        for (ItemStack stack : player.inventory.mainInventory) {
            SkillBookTier candidate = tierOf(stack);
            if (candidate != null && (best == null || candidate.level > best.level)) best = candidate;
        }
        return best;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) {
            SkillNet.sendSyncRequest();
            Minecraft.getMinecraft().displayGuiScreen(new GuiSkillTree(tier));
        } else if (player instanceof EntityPlayerMP playerMP) {
            SkillHandler.sync(playerMP);
        }
        return stack;
    }
}
