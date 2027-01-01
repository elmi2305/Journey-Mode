package com.itlesports.nightmaremode.achievements;

import api.achievement.AchievementTab;
import api.achievement.AchievementTabList;
import btw.achievement.BTWAchievements;
import btw.block.BTWBlocks;
import btw.block.blocks.AestheticOpaqueBlock;
import com.itlesports.nightmaremode.block.NMBlocks;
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
    public static final int GRID_SIZE = 27;

    public static final AchievementTab TAB_FISHING = new AchievementTab("journey_fishing") {
        @Override
        public Icon genAchievementIcon(int mapX, int mapY, int windowX, int windowY) {
            float light = Math.max(0.36F, 0.74F - ((windowY >> 4) + mapY) * 0.014F);
            GL11.glColor4f(light * 0.38F, light * 0.66F, light, 1.0F);
            return Block.waterStill.getIcon(1, 0);
        }
    }.setIcon(Item.fishingRod);

    public static final AchievementTab TAB_NETHER = new AchievementTab("journey_nether") {
        @Override
        public Icon genAchievementIcon(int mapX, int mapY, int windowX, int windowY) {
            int x = (windowX >> 4) + mapX;
            int y = (windowY >> 4) + mapY;
            int roof = (minDisplayRow * GRID_SIZE >> 4) - 2;
            int floor = ((maxDisplayRow + 1) * GRID_SIZE >> 4) + 2;
            float light = Math.max(0.32F, Math.min(0.65F, 0.60F - (y - roof) * 0.012F));
            GL11.glColor4f(light, light, light, 1.0F);
            if (y <= roof || y >= floor) return Block.bedrock.getIcon(0, 0);
            Random random = new Random(x * 341873128712L + y * 132897987541L);
            int ore = random.nextInt(24);
            if (ore == 0) return NMBlocks.tungstenOre.getIcon(0, 0);
            if (ore <= 2) return Block.oreNetherQuartz.getIcon(0, 0);
            return Block.netherrack.getIcon(0, 0);
        }
    }.setIcon(NMItems.tungstenIngot);

    public static final AchievementTab TAB_CHEMISTRY = new AchievementTab("journey_chemistry")
            .setIcon(NMItems.brewPowder);
    public static final AchievementTab TAB_ALLOYS = new AchievementTab("journey_alloys")
            .setIcon(NMItems.coresteelIngot);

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
            GL11.glColor4f(0.60F, 0.60F, 0.64F, 1.0F);
            return BTWBlocks.aestheticOpaque.getIcon(0, AestheticOpaqueBlock.SUBTYPE_ENDER_BLOCK);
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
