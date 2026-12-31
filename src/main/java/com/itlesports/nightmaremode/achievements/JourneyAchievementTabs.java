package com.itlesports.nightmaremode.achievements;

import api.achievement.AchievementTab;
import api.achievement.AchievementTabList;
import btw.achievement.BTWAchievements;
import com.itlesports.nightmaremode.item.NMItems;
import com.itlesports.nightmaremode.mixin.interfaces.AchievementTabAccessor;
import net.minecraft.src.Block;
import net.minecraft.src.Icon;
import net.minecraft.src.Item;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Custom Journey Mode achievement tabs and chronological 11-tab ordering.
 */
public final class JourneyAchievementTabs {
    public static final AchievementTab TAB_FISHING = new AchievementTab("journey_fishing") {
        @Override
        public Icon genAchievementIcon(int mapX, int mapY, int windowX, int windowY) {
            int cx = windowX + 288 >> 4;
            int cy = windowY + 288 >> 4;
            Random rand = new Random(4099L + (cx + mapX) * 29L + (cy + mapY) * 19L);
            int depth = cy + mapY;
            float b = Math.max(0.28F, 0.72F - Math.max(0, depth) * 0.03F);
            GL11.glColor4f(b * 0.70F, b * 0.85F, b, 1.0F);
            int r = rand.nextInt(18);
            if (r == 0) return Block.blockLapis.getIcon(0, 0);
            if (r <= 2) return Block.gravel.getIcon(0, 0);
            if (r <= 5) return Block.sand.getIcon(0, 0);
            if (r <= 9) return Block.blockClay.getIcon(0, 0);
            return Block.stone.getIcon(0, 0);
        }
    }.setIcon(Item.fishingRod);

    public static final AchievementTab TAB_NETHER = new AchievementTab("journey_nether") {
        @Override
        public Icon genAchievementIcon(int mapX, int mapY, int windowX, int windowY) {
            int cx = windowX + 288 >> 4;
            int cy = windowY + 288 >> 4;
            Random rand = new Random(7919L + (cx + mapX) * 31L + (cy + mapY) * 17L);
            float b = 0.62F - Math.min(0.20F, Math.abs(cy + mapY) * 0.014F);
            GL11.glColor4f(b, b * 0.85F, b * 0.85F, 1.0F);
            int r = rand.nextInt(16);
            if (r == 0) return Block.glowStone.getIcon(0, 0);
            if (r <= 2) return Block.oreNetherQuartz.getIcon(0, 0);
            if (r <= 5) return Block.slowSand.getIcon(0, 0);
            if (r <= 8) return Block.netherBrick.getIcon(0, 0);
            return Block.netherrack.getIcon(0, 0);
        }
    }.setIcon(NMItems.tungstenIngot);

    public static final AchievementTab TAB_CHEMISTRY = new AchievementTab("journey_chemistry") {
        @Override
        public Icon genAchievementIcon(int mapX, int mapY, int windowX, int windowY) {
            int cx = windowX + 288 >> 4;
            int cy = windowY + 288 >> 4;
            Random rand = new Random(13001L + (cx + mapX) * 41L + (cy + mapY) * 23L);
            float b = 0.60F - Math.min(0.18F, Math.abs(cy + mapY) * 0.012F);
            GL11.glColor4f(b * 0.90F, b * 0.98F, b, 1.0F);
            int r = rand.nextInt(20);
            if (r == 0) return Block.oreLapis.getIcon(0, 0);
            if (r <= 2) return Block.obsidian.getIcon(0, 0);
            if (r <= 5) return Block.blockClay.getIcon(0, 0);
            if (r <= 9) return Block.coalBlock.getIcon(0, 0);
            return Block.stoneBrick.getIcon(0, 0);
        }
    }.setIcon(NMItems.brewPowder);

    public static final AchievementTab TAB_ALLOYS = new AchievementTab("journey_alloys") {
        @Override
        public Icon genAchievementIcon(int mapX, int mapY, int windowX, int windowY) {
            int cx = windowX + 288 >> 4;
            int cy = windowY + 288 >> 4;
            Random rand = new Random(17389L + (cx + mapX) * 37L + (cy + mapY) * 13L);
            GL11.glColor4f(0.60F, 0.58F, 0.56F, 1.0F);
            int r = rand.nextInt(20);
            if (r == 0) return Block.oreGold.getIcon(0, 0);
            if (r <= 2) return Block.oreIron.getIcon(0, 0);
            if (r <= 5) return Block.obsidian.getIcon(0, 0);
            if (r <= 9) return Block.cobblestone.getIcon(0, 0);
            return Block.stone.getIcon(0, 0);
        }
    }.setIcon(NMItems.coresteelIngot);

    public static final AchievementTab TAB_STATIONS = new AchievementTab("journey_stations") {
        @Override
        public Icon genAchievementIcon(int mapX, int mapY, int windowX, int windowY) {
            int cx = windowX + 288 >> 4;
            int cy = windowY + 288 >> 4;
            Random rand = new Random(22307L + (cx + mapX) * 43L + (cy + mapY) * 29L);
            GL11.glColor4f(0.64F, 0.60F, 0.54F, 1.0F);
            int r = rand.nextInt(18);
            if (r == 0) return Block.oreRedstone.getIcon(0, 0);
            if (r <= 3) return Block.planks.getIcon(0, 0);
            if (r <= 7) return Block.stoneBrick.getIcon(0, 0);
            return Block.cobblestone.getIcon(0, 0);
        }
    }.setIcon(NMItems.mechanicalWrench);

    public static final AchievementTab TAB_GREAT_JOURNEY = new AchievementTab("journey_expedition") {
        @Override
        public Icon genAchievementIcon(int mapX, int mapY, int windowX, int windowY) {
            int cx = windowX + 288 >> 4;
            int band = Math.floorMod(cx + mapX, 25);
            GL11.glColor4f(0.60F, 0.60F, 0.64F, 1.0F);
            if (band < 5) return Block.mycelium.getIcon(0, 0);
            if (band < 10) return Block.sandStone.getIcon(0, 0);
            if (band < 15) return Block.cobblestoneMossy.getIcon(0, 0);
            if (band < 20) return Block.blockLapis.getIcon(0, 0);
            return Block.ice.getIcon(0, 0);
        }
    }.setIcon(Item.minecartEmpty);

    private JourneyAchievementTabs() {}

    public static void ensureInitialized() {
        // Accessing the class triggers static initialization of custom tabs.
    }

    public static void reorderTabs() {
        List<AchievementTab> desired = Arrays.asList(
                BTWAchievements.TAB_GETTING_STARTED,
                BTWAchievements.TAB_IRON_AGE,
                TAB_FISHING,
                TAB_NETHER,
                TAB_CHEMISTRY,
                TAB_ALLOYS,
                TAB_STATIONS,
                BTWAchievements.TAB_AUTOMATION,
                TAB_GREAT_JOURNEY,
                BTWAchievements.TAB_END_GAME,
                BTWAchievements.TAB_EXTRAS
        );
        List<AchievementTab> list = AchievementTabList.tabList;
        for (AchievementTab t : desired) {
            if (!list.contains(t)) list.add(t);
        }
        List<AchievementTab> ordered = new ArrayList<>(desired);
        for (AchievementTab t : list) {
            if (!ordered.contains(t)) ordered.add(t);
        }
        list.clear();
        list.addAll(ordered);
        for (int i = 0; i < list.size(); i++) {
            ((AchievementTabAccessor) list.get(i)).setIndex(i);
        }
    }
}
