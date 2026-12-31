package com.itlesports.nightmaremode.util;

import api.item.items.FireStarterItem;
import api.item.items.ToolItem;
import btw.item.BTWItems;
import btw.item.items.ClubItem;
import com.itlesports.nightmaremode.item.items.ItemAR;
import com.itlesports.nightmaremode.item.items.ItemDrill;
import com.itlesports.nightmaremode.item.items.ItemMechanicalWrench;
import com.itlesports.nightmaremode.item.items.ItemRPG;
import com.itlesports.nightmaremode.item.items.ItemSwordfish;
import com.itlesports.nightmaremode.item.items.template.ItemKnife;
import com.itlesports.nightmaremode.mixin.interfaces.EntityAnimalInvoker;
import com.itlesports.nightmaremode.util.elements.NMDifficultyParam;
import com.itlesports.nightmaremode.util.interfaces.CarcassAnimal;
import com.itlesports.nightmaremode.world.BalanceProfile;
import net.minecraft.src.*;

import java.util.List;

/**
 * Consolidates Journey Mode's proximity and held-weapon animal panic rules.
 * Regular BTW animal startle/panic behaviors (pushing, burning, damage, etc.) are left untouched.
 */
public final class NMAnimalPanicRules {
    private NMAnimalPanicRules() {
    }

    public static void tickNearbyAnimals(EntityPlayer player) {
        if (player == null || player.worldObj == null || player.worldObj.isRemote || player.ticksExisted % 10 != 0) {
            return;
        }
        if (BalanceProfile.isCombatEasy()) {
            return;
        }
        if (!player.worldObj.getDifficultyParameter(NMDifficultyParam.ShouldMobsBeBuffed.class)) {
            return;
        }
        if (player.capabilities != null && player.capabilities.isCreativeMode) {
            return;
        }

        double range = NMUtils.getIsEclipse() ? 3.0D : 5.0D;
        List list = player.worldObj.getEntitiesWithinAABBExcludingEntity(player, player.boundingBox.expand(range, range, range));
        ItemStack held = player.getHeldItem();
        boolean isNotSneaking = !player.isSneaking();
        boolean holdingThreat = isThreateningItem(held);

        for (Object tempEntity : list) {
            if (!(tempEntity instanceof EntityAnimal animal)) continue;
            if (animal == player.ridingEntity) continue;
            if (animal.isSprinting() || animal instanceof EntityWolf || animal.getLeashed()) continue;
            if (animal instanceof CarcassAnimal carcass && carcass.nm$isCarcass()) continue;
            if (NMUtils.getIsMobEclipsed(animal)
                    && (animal instanceof EntityChicken || animal instanceof EntityPig || animal instanceof EntitySheep)) {
                continue;
            }
            boolean shouldHorseStayClose = animal instanceof EntityHorse horse
                    && ((held != null && held.itemID == BTWItems.wheat.itemID)
                    || horse.getInLove() > 0
                    || horse.isTame());
            if (shouldHorseStayClose) continue;

            if (isNotSneaking || holdingThreat) {
                ((EntityAnimalInvoker) animal).invokeOnNearbyPlayerStartles(player);
            }
        }
    }

    public static boolean isThreateningItem(ItemStack stack) {
        if (stack == null) return false;
        Item item = stack.getItem();
        if (item == null) return false;
        return item instanceof ItemSword
                || item instanceof ToolItem
                || item instanceof ItemTool
                || item instanceof ItemHoe
                || item instanceof ItemShears
                || item instanceof ItemBow
                || item instanceof ClubItem
                || item instanceof ItemKnife
                || item instanceof ItemDrill
                || item instanceof ItemMechanicalWrench
                || item instanceof ItemSwordfish
                || item instanceof ItemAR
                || item instanceof ItemRPG
                || item instanceof ItemFlintAndSteel
                || item instanceof FireStarterItem;
    }
}
