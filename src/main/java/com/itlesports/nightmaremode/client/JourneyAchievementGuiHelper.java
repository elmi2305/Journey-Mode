package com.itlesports.nightmaremode.client;

import api.achievement.AchievementHandler;
import api.achievement.AchievementTab;
import api.achievement.AchievementTabList;
import btw.achievement.BTWAchievements;
import btw.community.nightmaremode.NightmareMode;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.src.Achievement;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.StatCollector;

import java.util.ArrayList;
import java.util.List;

/**
 * Spoiler-free fog-of-war rules for Journey Mode's Achievement Atlas.
 *
 * Contract:
 * - Unlocked achievements reveal their full icon, title, description, and EMI lookup.
 * - Frontier achievements (not secret, all parents unlocked) display only a veiled '?' socket
 *   with NO item silhouette, NO real name, NO description, and NO EMI lookup.
 * - All other achievements (secret or with any locked parent) are completely hidden.
 * - Future era tabs stay veiled until the player unlocks or reaches their frontier.
 * - TAB_EXTRAS (Secrets & Feats) stays hidden until at least one secret/extra is unlocked.
 */
@Environment(EnvType.CLIENT)
public final class JourneyAchievementGuiHelper {
    public enum NodeState {
        UNLOCKED,
        FRONTIER,
        HIDDEN
    }

    private JourneyAchievementGuiHelper() {}

    public static boolean canUseDevReveal() {
        return NightmareMode.devMode || NightmareMode.showBetaOverlay;
    }

    public static NodeState getNodeState(EntityPlayer player, Achievement<?> ach, boolean devRevealAll) {
        if (ach == null || player == null) {
            return NodeState.HIDDEN;
        }
        if (AchievementHandler.hasUnlocked(player, ach)) {
            return NodeState.UNLOCKED;
        }
        if (devRevealAll && canUseDevReveal()) {
            return NodeState.UNLOCKED;
        }
        if (ach.isSecret) {
            return NodeState.HIDDEN;
        }
        return AchievementHandler.hasUnlockedAllParents(player, ach) ? NodeState.FRONTIER : NodeState.HIDDEN;
    }

    public static String tabTitle(EntityPlayer player, AchievementTab tab) {
        int unlocked = 0;
        int total = 0;
        for (Object entry : tab.achievementList) {
            if (!(entry instanceof Achievement<?> achievement)) continue;
            total++;
            if (player != null && AchievementHandler.hasUnlocked(player, achievement)) unlocked++;
        }
        int percent = total == 0 ? 0 : 100 * unlocked / total;
        return StatCollector.translateToLocal(tab.getName()) + " - " + percent + "%";
    }

    public static boolean isTabVisible(EntityPlayer player, AchievementTab tab, boolean devRevealAll) {
        if (tab == null || tab.achievementList == null || tab.achievementList.isEmpty()) {
            return false;
        }
        if (devRevealAll && canUseDevReveal()) {
            return true;
        }
        if (tab == BTWAchievements.TAB_GETTING_STARTED || tab.getIndex() == 0) {
            return true;
        }
        if (tab == BTWAchievements.TAB_EXTRAS) {
            for (Object o : tab.achievementList) {
                Achievement<?> a = (Achievement<?>) o;
                if (a != null && AchievementHandler.hasUnlocked(player, a)) {
                    return true;
                }
            }
            return false;
        }
        for (Object o : tab.achievementList) {
            Achievement<?> a = (Achievement<?>) o;
            if (a == null) continue;
            if (AchievementHandler.hasUnlocked(player, a)) {
                return true;
            }
            if (!a.isSecret && AchievementHandler.hasUnlockedAllParents(player, a)) {
                return true;
            }
        }
        return false;
    }

    public static List<AchievementTab> getVisibleTabs(EntityPlayer player, boolean devRevealAll) {
        List<AchievementTab> out = new ArrayList<>();
        if (AchievementTabList.tabList == null) return out;
        for (AchievementTab tab : AchievementTabList.tabList) {
            if (isTabVisible(player, tab, devRevealAll)) {
                out.add(tab);
            }
        }
        return out;
    }

    public static String formatProgress(EntityPlayer player, AchievementTab tab) {
        if (player == null || tab == null || tab.achievementList == null) return "";
        int unlockedRegular = 0;
        int totalRegular = 0;
        int unlockedSecret = 0;
        for (Object o : tab.achievementList) {
            Achievement<?> a = (Achievement<?>) o;
            if (a == null) continue;
            boolean done = AchievementHandler.hasUnlocked(player, a);
            if (a.isSecret) {
                if (done) unlockedSecret++;
            } else {
                totalRegular++;
                if (done) unlockedRegular++;
            }
        }
        if (tab == BTWAchievements.TAB_EXTRAS) {
            int totalUnlocked = unlockedRegular + unlockedSecret;
            return totalUnlocked + " Discovered";
        }
        String base = unlockedRegular + " / " + totalRegular;
        if (unlockedSecret > 0) {
            base += "  +" + unlockedSecret + " secret";
        }
        return base;
    }
}
