package com.itlesports.nightmaremode.achievements;

import api.achievement.AchievementTab;
import api.achievement.AchievementTabList;
import com.itlesports.nightmaremode.mixin.interfaces.AchievementAccessor;
import net.minecraft.src.Achievement;
import net.minecraft.src.AchievementList;

import java.util.*;

import static btw.achievement.BTWAchievements.*;
import static com.itlesports.nightmaremode.achievements.JourneyAchievementTabs.*;
import static com.itlesports.nightmaremode.achievements.NMAchievements.*;

/**
 * Single authoritative 11-tab compact (1-unit spaced) layout for Journey Mode.
 * Every parent->child edge reflects real verified crafting/progression dependencies.
 */
public final class JourneyAchievementLayout {
    private static final Set<Achievement<?>> KILLED = Collections.newSetFromMap(new IdentityHashMap<>());

    private JourneyAchievementLayout() {}

    public static void apply() {
        KILLED.clear();
        JourneyAchievementTabs.ensureInitialized();

        // Purge obsolete / redundant entries
        kill(btw.achievement.BTWAchievements.CRAFT_PLANTER);
        kill(USE_DIAMOND_PILE);
        kill(EQUIP_WOOL_ARMOR);
        kill(CRAFT_STONE_HOE);
        kill(CRAFT_BARK_BOX);
        kill(CRAFT_BASKET);
        kill(EXPLODED_WITH_BLASTING_OIL);
        kill(TOSS_THE_MILK);
        kill(MAKE_COMPANION_SLAB);
        kill(CRAFT_STEEL);
        kill(CRAFT_STEEL_COMBO_TOOL);
        kill(CRAFT_INFERNAL_ENCHANTER);
        kill(USE_INFERNAL_ENCHANTER);
        kill(MAX_INFERNAL_ENCHANT);
        kill(STEEL_BEACON_RESPAWN_ACROSS_DIMENSIONS);
        kill(GET_BOOTSIES);
        kill(BLOOD_SWORD);
        kill(BLOOD_PICK);
        kill(BLOOD_AXE);
        kill(BLOOD_SHOVEL);
        kill(BLOOD_HOE);
        kill(STEEL_SWORD);
        kill(STEEL_AXE);
        kill(STEEL_PICKAXE);
        kill(STEEL_SHOVEL);
        kill(STEEL_HOE);
        kill(CRAFT_SOUL_URN_ROOT);
        kill(ENTER_END_ROOT);
        kill(JM_NETHER_CROPS);

        pruneKilledParents();

        layoutTab0GettingStarted();
        layoutTab1IronAge();
        layoutTab2Fishing();
        layoutTab3Nether();
        layoutTab4Chemistry();
        layoutTab5Alloys();
        layoutTab6Stations();
        layoutTab7Automation();
        layoutTab8GreatJourney();
        layoutTab9EndGame();
        layoutTab10Extras();

        JourneyAchievementTabs.reorderTabs();
        recalculateAllTabBounds();
    }

    // =========================================================================
    // TAB 0 — GETTING STARTED (compact 1-unit trees, clean parent trunks)
    // =========================================================================
    private static void layoutTab0GettingStarted() {
        AchievementTab t = TAB_GETTING_STARTED;

        // Core spine (row 0) — tight +1 on straight runs
        place(t, MORNING_SECOND_DAY, 0, 0);
        place(t, FIND_SHAFT, 1, 0, MORNING_SECOND_DAY);
        place(t, CRAFT_POINTY_STICK, 2, 0, FIND_SHAFT);
        place(t, CRAFT_SHARP_STONE, 3, 0, CRAFT_POINTY_STICK);
        place(t, FIND_STRING, 4, 0, CRAFT_SHARP_STONE);
        place(t, CRAFT_STONE_AXE, 5, 0, FIND_STRING);
        place(t, FIND_LOGS, 6, 0, CRAFT_STONE_AXE);
        place(t, CRAFT_OVEN, 7, 0, FIND_LOGS, DRY_BRICKS);
        place(t, SMELT_IRON, 8, 0, CRAFT_OVEN, MINE_IRON_ORE);
        place(t, CRAFT_IRON_CHISEL, 9, 0, SMELT_IRON);
        place(t, MAKE_WORK_STUMP, 10, 0, CRAFT_IRON_CHISEL);
        place(t, CRAFT_STONE_PICKAXE, 11, 0, MAKE_WORK_STUMP);
        place(t, CRAFT_IRON_INGOT, 12, 0, CRAFT_STONE_PICKAXE);

        // MORNING_SECOND_DAY (0,0) fan left (col 0 empty except (0,0)!)
        place(t, IRON_ZOMBIE, -2, -4);
        place(t, FIND_REEDS, -1, -3, MORNING_SECOND_DAY);
        place(t, CRAFT_WICKER, -2, -3, FIND_REEDS);
        place(t, CRAFT_BASKET_NM, -3, -3, CRAFT_WICKER);
        place(t, FIRST_BLOODMOON, -1, -1, MORNING_SECOND_DAY);
        place(t, BLOOD_ORB, -2, -1, FIRST_BLOODMOON);

        place(t, HIT_BURNING_SKELETON, -1, 1, MORNING_SECOND_DAY);
        place(t, KILL_SQUID, -1, 2, MORNING_SECOND_DAY);
        place(t, COOK_SQUID, -2, 2, KILL_SQUID);
        place(t, FIND_BONES, -1, 3, MORNING_SECOND_DAY);
        place(t, CRAFT_BONE_CLUB, -2, 3, FIND_BONES);
        place(t, KILLED_SKELETON_WITH_CLUB, -3, 3, CRAFT_BONE_CLUB);

        // FIND_SHAFT (1,0) fan (col 1 empty above/below!)
        place(t, JM_CLEAN_WATER, 1, -2, FIND_SHAFT);
        place(t, JM_RAIN_BARREL, 1, -3, JM_CLEAN_WATER);
        place(t, CRAFT_WOODEN_CLUB, 2, 1, FIND_SHAFT);
        place(t, KILL_ANIMAL, 2, 2, CRAFT_WOODEN_CLUB);
        place(t, CRAFT_FIRE_PLOUGH, 1, 3, FIND_SHAFT);
        place(t, CRAFT_CAMPFIRE, 1, 4, CRAFT_FIRE_PLOUGH);
        place(t, COOK_FOOD, 2, 4, CRAFT_CAMPFIRE, KILL_ANIMAL);

        // CRAFT_POINTY_STICK (2,0) knitting branch (col 2 clear -1..-4)
        place(t, CRAFT_KNITTING_NEEDLES, 2, -2, CRAFT_POINTY_STICK);
        place(t, CRAFT_WOOL_KNIT, 2, -3, CRAFT_KNITTING_NEEDLES);
        place(t, CRAFT_BEDROLL, 3, -3, CRAFT_WOOL_KNIT);
        place(t, JM_WOOL_LINED_LEATHER, 2, -4, CRAFT_WOOL_KNIT);

        // CRAFT_SHARP_STONE (3,0) -> MINE_IRON_ORE (8,4) (col 3 clear 1..4, row 4 cols 3..8 empty!)
        place(t, MINE_IRON_ORE, 8, 4, CRAFT_SHARP_STONE);

        // FIND_STRING (4,0) fan (col 4 clear -1..-3 & 1)
        place(t, CRAFT_BANDAGE, 5, -1, FIND_STRING);
        place(t, CRAFT_BOW_DRILL, 5, -2, CRAFT_BANDAGE);
        place(t, PLACE_TOOL, 5, -3, FIND_STRING);
        place(t, CRAFT_LADDER, 6, -3, PLACE_TOOL);
        place(t, CRAFT_STONE_SHOVEL, 5, 1, FIND_STRING);
        place(t, CRAFT_WET_BRICKS, 6, 1, CRAFT_STONE_SHOVEL);
        place(t, DRY_BRICKS, 7, 1, CRAFT_WET_BRICKS);

        // Mid-late single verticals
        place(t, MAKE_SKY_BASE, 6, -1, FIND_LOGS);
        place(t, CRAFT_IRON_NEEDLES, 8, -1, SMELT_IRON);
        place(t, FIND_STONE_BRICK, 9, -1, CRAFT_IRON_CHISEL);
        place(t, JM_HAMMER_ANVIL, 10, -1, MAKE_WORK_STUMP);

        // CRAFT_IRON_CHISEL (9,0) lower fan (col 9 clear 1..3)
        place(t, MINE_REDSTONE_ORE, 10, 1, CRAFT_IRON_CHISEL);
        place(t, CRAFT_COMPASS, 11, 1, MINE_REDSTONE_ORE);
        place(t, POWER_THE_CAKE, 11, 2, MINE_REDSTONE_ORE);
        place(t, MINE_DIAMOND_ORE, 10, 3, CRAFT_IRON_CHISEL);

        // CRAFT_STONE_PICKAXE (11,0) upper fan (col 11 clear -1..-4)
        place(t, CRAFT_ROAD, 12, -1, CRAFT_STONE_PICKAXE);
        place(t, CRAFT_STONE_LADDER, 12, -2, CRAFT_STONE_PICKAXE);
        place(t, MINE_LAVA_PILLOW, 12, -3, CRAFT_STONE_PICKAXE);
        place(t, KILL_WITHER_STRATA_3, 12, -4, CRAFT_STONE_PICKAXE);
    }

    // =========================================================================
    // TAB 1 — IRON & OVERWORLD (STRICTLY ALL NON-SECRET!)
    // =========================================================================
    private static void layoutTab1IronAge() {
        AchievementTab t = TAB_IRON_AGE;

        place(t, IRON_AGE, 0, 0, CRAFT_STONE_PICKAXE);

        // Left fan: Early Iron Gear & Utilities
        place(t, EQUIP_IRON_ARMOR, -1, -3, IRON_AGE);
        place(t, CRAFT_IRON_LADDER, -1, -2, IRON_AGE);
        place(t, GET_IRON_SWORD, -1, -1, IRON_AGE);
        place(t, CRAFT_IRON_SHEARS, -1, 0, IRON_AGE);
        place(t, CRAFT_CHAIN_ARMOR, -1, 1, IRON_AGE);
        place(t, JM_KIT_STAND, -1, 2, IRON_AGE);
        place(t, JM_IRON_BOTTLE, -1, 3, IRON_AGE);

        // Upper wing: Mechanics & Wind Power (Solar Drying Cabinet moved to Stations tab)
        place(t, CRAFT_GEAR, 1, -3, IRON_AGE);
        place(t, CRAFT_HAND_CRANK, 2, -6, CRAFT_GEAR);
        place(t, CRAFT_MILLSTONE, 2, -5, CRAFT_GEAR);
        place(t, ALCHEMY_DUST, 3, -5, CRAFT_MILLSTONE);
        place(t, JM_MECHANICAL_WRENCH, 2, -4, CRAFT_GEAR);
        place(t, JM_TERRAIN_EXTRACTOR, 2, -3, CRAFT_GEAR);

        // Hemp & Sail
        place(t, CRAFT_IRON_HOE, 1, -1, IRON_AGE);
        place(t, FIND_HEMP_SEEDS, 2, -1, CRAFT_IRON_HOE);
        place(t, NMAchievements.CRAFT_PLANTER, 3, -2, FIND_HEMP_SEEDS);
        place(t, HARVEST_HEMP, 3, -1, FIND_HEMP_SEEDS);
        place(t, GRIND_HEMP_FIBERS, 4, -1, HARVEST_HEMP);
        place(t, CRAFT_FABRIC, 5, -1, GRIND_HEMP_FIBERS);
        place(t, CRAFT_BED, 5, -2, CRAFT_FABRIC);
        place(t, CRAFT_SAIL, 6, -1, CRAFT_FABRIC);
        place(t, BOAT_WITH_SAIL, 7, -2, CRAFT_SAIL);
        place(t, CRAFT_WINDMILL, 7, -1, CRAFT_SAIL);

        // Main spine: Wood, Saw, Hopper, Hibachi, Kiln & Crucible
        place(t, CRAFT_IRON_AXE, 1, 0, IRON_AGE);
        place(t, CRAFT_PLANKS, 2, 0, CRAFT_IRON_AXE);
        place(t, CRAFT_HAMPER, 2, 1, CRAFT_PLANKS);
        place(t, CRAFT_SAW, 3, 0, CRAFT_PLANKS);
        place(t, CRAFT_TURNTABLE, 3, 1, CRAFT_SAW);
        place(t, CRAFT_CHEST, 4, 0, CRAFT_SAW);
        place(t, BLOOD_CHEST, 4, 1, CRAFT_CHEST);
        place(t, CRAFT_HOPPER, 5, 0, CRAFT_CHEST);
        place(t, CRAFT_BELLOWS, 6, 0, CRAFT_HOPPER);
        place(t, CRAFT_HIBACHI, 7, 0, CRAFT_BELLOWS);
        place(t, STOKE_FIRE, 8, 0, CRAFT_HIBACHI);
        place(t, CRAFT_WATER_WHEEL, 9, -2, STOKE_FIRE);
        place(t, CRAFT_DYNAMITE, 9, 1, STOKE_FIRE);
        place(t, REDNECK_FISHING, 10, 1, CRAFT_DYNAMITE);
        place(t, SPIN_POTTERY, 9, 0, STOKE_FIRE);
        place(t, CRAFT_CRUCIBLE, 10, 0, SPIN_POTTERY);
        place(t, ANCIENT_SAND, 11, -1, CRAFT_CRUCIBLE);
        place(t, USE_EMERALD_PILE, 11, -2, CRAFT_CRUCIBLE);
        place(t, CRAFT_URN, 11, 0, CRAFT_CRUCIBLE);

        // Cauldron & Tanning
        place(t, CRAFT_CAULDRON, 1, 2, IRON_AGE);
        place(t, FIND_DUNG, 2, 2, CRAFT_CAULDRON);
        place(t, CRAFT_TANNED_LEATHER, 3, 2, FIND_DUNG);
        place(t, GET_FRIED_CALAMARI, 1, 1, CRAFT_CAULDRON);

        // Parallel Overworld Ores -> Diamond Cistern Refinement (mathematically disjoint L-paths!)
        place(t, CRAFT_IRON_PICKAXE, 1, 6, IRON_AGE);
        place(t, IFHY_CISTERN, 2, 4, CRAFT_IRON_PICKAXE);
        place(t, IFHY_NICKEL_INGOT, 3, 3, CRAFT_IRON_PICKAXE);
        place(t, IFHY_LITHIUM_REFINED, 3, 6, CRAFT_IRON_PICKAXE);
        place(t, JM_CRYSTAL_SHARD, 4, 7, CRAFT_IRON_PICKAXE);
        place(t, JM_CRYSTAL_LENS, 4, 8, JM_CRYSTAL_SHARD);
        place(t, JM_CRYSTAL_PRECISION_GEAR, 5, 8, JM_CRYSTAL_LENS);

        place(t, FIND_DIAMONDS, 5, 5, IFHY_CISTERN, IFHY_LITHIUM_REFINED, IFHY_NICKEL_INGOT, JM_CRYSTAL_SHARD);
        place(t, FIND_CREEPER_OYSTERS, 5, 6, FIND_DIAMONDS);
        place(t, CRAFT_DIAMOND_INGOT, 6, 5, FIND_DIAMONDS);
        place(t, LISTEN_TO_MUSIC, 7, 8, CRAFT_DIAMOND_INGOT);
        place(t, CRAFT_DIAMOND_PICKAXE, 7, 5, CRAFT_DIAMOND_INGOT);

        // Pre-Nether Diamond-Tier Overworld Veins & Heat-Resistant Armor
        place(t, JM_PLATINUM_INGOT, 8, 3, CRAFT_DIAMOND_PICKAXE);
        place(t, JM_VOLCANIC_CALDERA, 8, 4, CRAFT_DIAMOND_PICKAXE);
        place(t, FIND_OBSIDIAN, 8, 5, CRAFT_DIAMOND_PICKAXE);
        place(t, JM_GLACIAL_FROSTPEAK, 8, 6, CRAFT_DIAMOND_PICKAXE);
        place(t, JM_HEAT_RESISTANT_ARMOR, 8, 7, CRAFT_DIAMOND_PICKAXE);
        place(t, ENTER_NETHER, 9, 5, FIND_OBSIDIAN);
        place(t, LOCATE_FORTRESS_WITH_PILE, 10, 5, ENTER_NETHER);
        place(t, LOCATE_FORTRESS_BOUNDS_WITH_PILE, 11, 5, LOCATE_FORTRESS_WITH_PILE);
    }

    // =========================================================================
    // TAB 2 — FISHING
    // =========================================================================
    private static void layoutTab2Fishing() {
        AchievementTab t = TAB_FISHING;

        place(t, CRAFT_BONE_HOOK, 0, 0, FIND_BONES);
        place(t, BAIT_FISHING_ROD, 1, 0, CRAFT_BONE_HOOK);
        place(t, JM_FIRST_FISH, 2, 0, BAIT_FISHING_ROD);

        // Crafted tackle is independent of the Fisherman's trade levels.
        place(t, JM_FISH_WIDE_HOOK, -1, 0, CRAFT_BONE_HOOK);
        place(t, JM_FISH_TWIN_HOOK, -1, -1, CRAFT_BONE_HOOK, IFHY_NICKEL_INGOT);
        place(t, JM_FISH_DEPTH_WINCH, -1, -2, IFHY_NICKEL_INGOT);
        place(t, JM_FISH_SKIMMER, -1, -3, JM_ETCHED_PLATINUM);

        place(t, JM_NICKEL_ROD, 2, -3, BAIT_FISHING_ROD, IFHY_NICKEL_INGOT);
        place(t, JM_NETHER_ROD, 2, -4, BAIT_FISHING_ROD, ENTER_NETHER);
        place(t, JM_TUNGSTEN_ROD, 3, -4, JM_NETHER_ROD, JM_TUNGSTEN_INGOT);
        place(t, JM_FISH_LAVAFISH, 3, -5, JM_NETHER_ROD);

        // Fisherman offers, in order of profession level.
        place(t, CRAFT_IRON_ROD, 3, -2, BAIT_FISHING_ROD);
        place(t, JM_DIAMOND_ROD, 4, -2, CRAFT_IRON_ROD);
        place(t, JM_STEEL_ROD, 5, -2, JM_DIAMOND_ROD);
        place(t, JM_FISH_BELL, 3, -1, JM_FIRST_FISH);
        place(t, JM_FISH_LURE, 4, -1, JM_FISH_BELL);
        place(t, JM_FISH_AUTO_REEL, 5, -1, JM_FISH_LURE);
        place(t, JM_FISH_RARE_LURE, 6, -1, JM_FISH_AUTO_REEL);
        place(t, JM_ARMOR_ANGLER, -1, 1, JM_FIRST_FISH);
        place(t, JOURNEY_MASTER_FISHERMAN, -1, 2, JM_FIRST_FISH);
        place(t, JM_FISHING_ESSENCE, -2, 2, JOURNEY_MASTER_FISHERMAN);

        // Ocean catches by depth. Pearls and giant squid are independent rewards.
        place(t, JM_FISH_JELLYFISH, 3, 0, JM_FIRST_FISH);
        place(t, JM_FISH_BABY_SQUID, 4, 0, JM_FISH_JELLYFISH);
        place(t, JM_FISH_STONEFISH, 5, 0, JM_FISH_BABY_SQUID);
        place(t, JM_FISH_LIONFISH, 6, 0, JM_FISH_STONEFISH);
        place(t, JM_FISH_SUNFISH, 7, 0, JM_FISH_LIONFISH);
        place(t, JM_FISH_BLOBFISH, 8, 0, JM_FISH_SUNFISH);
        place(t, JM_FISH_ANGLERFISH, 9, 0, JM_FISH_BLOBFISH);
        place(t, JM_FISH_OARFISH, 10, 0, JM_FISH_ANGLERFISH);
        place(t, JM_GIANT_SQUID, 11, 0, JM_FISH_OARFISH);
        place(t, JM_FISH_PEARL, 9, 1, JM_FISH_BLOBFISH);
        place(t, JM_FISH_SWORDFISH, 7, 1, JM_FISH_LIONFISH);
        place(t, JM_FISH_PUFFERFISH, 4, 1, JM_FISH_JELLYFISH);

        // A catch in one habitat shouldn't require a tour of the others.
        place(t, JM_FISH_GOLDEN_CARP, 3, 2, JM_FIRST_FISH);
        place(t, JM_FISH_ALLIGATOR_GAR, 3, 3, JM_FIRST_FISH);
        place(t, JM_FISH_ELECTRIC_EEL, 4, 3, JM_FISH_ALLIGATOR_GAR);
        place(t, JM_FISH_ARAPAIMA, 3, 4, JM_FIRST_FISH);
        place(t, JM_FISH_FROSTFISH, 1, 3, JM_FIRST_FISH);
        place(t, JM_FISH_DUNE_KOI, 1, 4, JM_FIRST_FISH);
    }

    // =========================================================================
    // TAB 3 — THE NETHER
    // =========================================================================
    private static void layoutTab3Nether() {
        AchievementTab t = TAB_NETHER;

        place(t, HARDMODE, 0, 0, ENTER_NETHER);

        // Milling supplies both the forge and the fuel branches.
        place(t, GET_GROUND_NETHERRACK, 1, 0, HARDMODE);
        place(t, JM_NETHER_SLUDGE, 2, 1, GET_GROUND_NETHERRACK);
        place(t, CRAFT_HELLFORGE, 3, 1, JM_NETHER_SLUDGE);
        place(t, MAKE_HELLFIRE_DUST, 3, 0, GET_GROUND_NETHERRACK);
        place(t, CRAFT_NETHER_COAL, 4, 0, MAKE_HELLFIRE_DUST);
        place(t, CRAFT_SOUL_URN, 5, 0, CRAFT_NETHER_COAL);

        place(t, FIND_BLAZE_ROD, 3, -4, HARDMODE);
        place(t, JM_TUNGSTEN_INGOT, 1, -2, HARDMODE);
        place(t, JM_TUNGSTEN_FORGE, 3, -2, JM_TUNGSTEN_INGOT, MAKE_HELLFIRE_DUST, FIND_BLAZE_ROD);
        place(t, JM_HIGH_SPEED_RAIL, 2, -3, JM_TUNGSTEN_INGOT);
        place(t, JM_TEMPERSTEEL, 4, -2, JM_TUNGSTEN_FORGE, JM_VOLCANIC_CALDERA, JM_GLACIAL_FROSTPEAK);

        place(t, FILTER_BRIMSTONE, -1, -1, HARDMODE);
        place(t, CRAFT_GUNPOWDER, -2, -1, FILTER_BRIMSTONE);
        place(t, CRAFT_TNT, -3, -1, CRAFT_GUNPOWDER);

        // Lower fan off HARDMODE (left wing clear of col 1!)
        place(t, SLEEP_NETHER, -1, 1, HARDMODE);
        place(t, JM_CINDER_STALK, -1, 2, HARDMODE);
        place(t, JM_SOUL_BULB, -1, 3, HARDMODE);
        place(t, JM_DENSE_NETHERRACK_CORE, 1, 4, HARDMODE);
        place(t, JM_NETHER_GEMS, 2, 5, JM_DENSE_NETHERRACK_CORE);
        place(t, JM_CORESTEEL_INGOT, 2, 6, JM_DENSE_NETHERRACK_CORE);
        place(t, CRAFT_REFINED_DIAMOND, 3, 4, JM_DENSE_NETHERRACK_CORE);
        place(t, JM_DEADZONE_SHARD, 2, 3, JM_DENSE_NETHERRACK_CORE);

        // Posts (T1 needs Deadzone Shard)
        place(t, JM_NETHER_POST_T1, 4, 2, JM_DEADZONE_SHARD);
        place(t, JM_NETHER_POST_T2, 5, 2, JM_NETHER_POST_T1);
        place(t, JM_INVOCATION_SEAL, 6, 2, JM_NETHER_POST_T2);
        place(t, JM_NETHER_POST_T3, 5, 3, JM_NETHER_POST_T2);
        place(t, JM_END_ACCORD, 6, 3, JM_NETHER_POST_T3);

        // Blood & Deadzone Alloy (Nether T3 Deadzone — NOT Overworld Great Journey!)
        place(t, BLOOD_INGOT, 4, 3, CRAFT_REFINED_DIAMOND, JM_DEADZONE_SHARD, BLOOD_ORB, JM_PLATINUM_CATALYST);
        place(t, JM_DEADZONE_ALLOY, 4, 4, BLOOD_INGOT, JM_DARK_INGOT);
    }

    // =========================================================================
    // TAB 4 — CHEMISTRY & ALCHEMY
    // =========================================================================
    private static void layoutTab4Chemistry() {
        AchievementTab t = TAB_CHEMISTRY;

        // The cistern also makes brew powder from fish, before a fortress visit.
        place(t, JM_BREW_POWDER, 0, 0, IFHY_CISTERN);
        place(t, JM_POTION_BASE, 1, -3, JM_BREW_POWDER);
        place(t, JM_WAYFARERS_DRAUGHT, 2, -3, JM_POTION_BASE);
        place(t, JM_HEAT_RELIEF_TONIC, 2, -4, JM_POTION_BASE);
        place(t, JM_NIGHT_BASE, 1, -5, JM_BREW_POWDER);
        place(t, JM_MINERS_TONIC, 2, -5, JM_NIGHT_BASE);
        place(t, JM_FIRE_BASE, 1, -2, JM_BREW_POWDER);
        place(t, JM_FIREWALKERS_DRAFT, 2, -2, JM_FIRE_BASE);
        place(t, JM_BITTER_BASE, 1, -1, JM_BREW_POWDER);
        place(t, JM_EXPEDITION_INFUSION, 3, -3, CRAFT_STEEL_INGOT);

        // Etching and carbon processing meet at the platinum catalyst.
        place(t, JM_HYDROCHLORIC_ACID, 1, 0, JM_BREW_POWDER);
        place(t, JM_ETCHING_BATH, 2, 0, JM_HYDROCHLORIC_ACID);
        place(t, JM_ETCHED_PLATINUM, 3, 0, JM_ETCHING_BATH, JM_PLATINUM_INGOT);
        place(t, JM_PLATINUM_CATALYST, 4, 1, JM_ETCHED_PLATINUM, JM_CARBON_PLATE);

        place(t, JM_GRAPHITE, 1, 2, JM_BREW_POWDER);
        place(t, JM_REFRACTORY_GRAPHITE, 2, 2, JM_GRAPHITE);
        place(t, JM_BOTTLED_AMMONIA, 1, 4, JM_BREW_POWDER);
        place(t, JM_CARBON_SUSPENSION, 2, 3, JM_GRAPHITE, JM_BOTTLED_AMMONIA);
        place(t, JM_CARBON_PLATE, 3, 3, JM_CARBON_SUSPENSION);
        place(t, JM_GRAPHITE_FIBER, 4, 3, JM_CARBON_PLATE);
        place(t, JM_BREWING_INTERFACE, 3, 4, JM_CARBON_SUSPENSION);
        place(t, JM_ALCHEMICAL_COLUMN, 5, 4, JM_BREWING_INTERFACE, JM_COBALT_INGOT, JM_INGOT_QUARTZGLASS);
        place(t, JM_EXPEDITION_AIR_PUMP, 3, 5, JM_CARBON_SUSPENSION, IFHY_NICKEL_INGOT);

        place(t, JM_COBALT_INGOT, 5, -1, JM_ETCHING_BATH);
        place(t, JM_DEEP_CORE_EXTRACTOR, 6, -2, JM_COBALT_INGOT, JM_TERRAIN_EXTRACTOR);
        place(t, JM_REINFORCED_GEARBOX, 6, -1, JM_COBALT_INGOT, JM_CRYSTAL_PRECISION_GEAR);
        place(t, JM_SIGNAL_ALLOY, 7, 0, IFHY_CISTERN);
        place(t, JM_SAFETY_CLUTCH, 6, 0, JM_SIGNAL_ALLOY, JM_COBALT_INGOT, JM_CRYSTAL_LENS);

        place(t, JM_CHEMISTRY_CRYSTALS, -1, 1, JM_BREW_POWDER);
        place(t, JM_SAP_TAPPING, -1, 2, JM_BREW_POWDER);
        place(t, JM_MINER_DRILL_T1, 1, 6, JM_TUNGSTEN_INGOT, JM_CRYSTAL_PRECISION_GEAR);
        place(t, JM_MINER_DRILL_T2, 2, 6, JM_MINER_DRILL_T1);
        place(t, JM_MINER_DRILL_T3, 3, 6, JM_MINER_DRILL_T2);
        place(t, JM_MINER_DRILL_T4, 4, 6, JM_MINER_DRILL_T3, CONVERT_SOULFORGE);
    }

    // =========================================================================
    // TAB 5 — ALLOYS & ARMORY
    // =========================================================================
    private static void layoutTab5Alloys() {
        AchievementTab t = TAB_ALLOYS;

        // Early materials
        place(t, JM_ARMOR_GLASS, 0, 0, CRAFT_OVEN);
        place(t, JM_INGOT_CARBON_IRON, 0, 1, CRAFT_IRON_INGOT);
        place(t, JM_ARMOR_CARBON_IRON, 1, 1, JM_INGOT_CARBON_IRON);
        place(t, JM_INGOT_REINFORCED_IRON, 0, 2, CRAFT_IRON_INGOT);
        place(t, JM_ARMOR_REINFORCED_IRON, 1, 2, JM_INGOT_REINFORCED_IRON);
        place(t, JM_ARMOR_NICKEL, 0, 3, IFHY_NICKEL_INGOT);
        place(t, EQUIP_DIAMOND_ARMOR, 0, 4, CRAFT_DIAMOND_INGOT);
        place(t, JM_INGOT_VERDANT, 0, 5, FIND_DIAMONDS);
        place(t, JM_ARMOR_VERDANT, 1, 5, JM_INGOT_VERDANT);

        // Cistern and crystal alloys
        place(t, JM_ARMOR_SIGNAL, 3, 0, JM_SIGNAL_ALLOY);
        place(t, JM_INGOT_AZURE, 3, 1, IFHY_CISTERN);
        place(t, JM_ARMOR_AZURE, 4, 1, JM_INGOT_AZURE);
        place(t, JM_INGOT_PRISMATIC, 3, 2, JM_CRYSTAL_SHARD);
        place(t, JM_ARMOR_PRISMATIC, 4, 2, JM_INGOT_PRISMATIC);
        place(t, JM_ARMOR_REFINED_PRISMA, 5, 2, JM_ARMOR_PRISMATIC);
        place(t, JM_INGOT_QUARTZGLASS, 3, 3, JM_NETHER_SLUDGE);
        place(t, JM_ARMOR_QUARTZGLASS, 4, 3, JM_INGOT_QUARTZGLASS);
        place(t, JM_ARMOR_COBALT, 3, 4, JM_COBALT_INGOT);
        place(t, JM_ARMOR_GRAPHITE, 3, 5, JM_GRAPHITE_FIBER);
        place(t, JM_ARMOR_PLATINUM, 3, 6, JM_PLATINUM_INGOT);

        // Nether and post-Wither metals
        place(t, JM_ARMOR_TUNGSTEN, 6, 0, JM_TUNGSTEN_INGOT);
        place(t, JM_INGOT_BLACKGLASS, 6, 1, JM_TUNGSTEN_INGOT);
        place(t, JM_ARMOR_BLACKGLASS, 7, 1, JM_INGOT_BLACKGLASS);
        place(t, JM_ARMOR_TEMPERSTEEL, 6, 2, JM_TEMPERSTEEL);
        place(t, JM_ARMOR_CORESTEEL, 6, 3, JM_CORESTEEL_INGOT);
        place(t, JM_ARMOR_REFINED_DIAMOND, 6, 4, CRAFT_REFINED_DIAMOND);
        place(t, EQUIP_BLOOD_ARMOR, 6, 5, BLOOD_INGOT);
        place(t, EQUIP_STEEL_ARMOR, 6, 6, CRAFT_STEEL_INGOT);
        place(t, JM_ARMOR_DARK, 6, 7, JM_DARK_INGOT);
        place(t, JM_ARMOR_DEADZONE, 6, 8, JM_DEADZONE_ALLOY);

        // Expedition regions in travel order
        place(t, JM_ARMOR_SUN, 9, 0, JM_HEAT_RESISTANT_ARMOR);
        place(t, JM_ARMOR_GRAVITITE, 9, 1, JM_GRAVITITE_ORE);
        place(t, JM_ARMOR_SOLAR_QUARTZ, 9, 2, JM_SOLAR_QUARTZ);
        place(t, JM_ARMOR_AETHER, 9, 3, JM_AETHER_CHUNK);
        place(t, JM_ARMOR_ABYSS, 9, 4, JM_ABYSS_NODE);
        place(t, JM_ARMOR_CRYOLITE, 9, 5, JM_CRYOLITE);

        // Outer End
        place(t, JM_ARMOR_QUICKSILVER, 11, 0, JM_SEALED_QUICKSILVER);
        place(t, JM_ARMOR_ANCHOR, 11, 1, JM_ENDSTONE_CERAMIC);
        place(t, JM_ARMOR_PHASE_STEEL, 11, 2, JM_PHASE_STEEL);
    }

    // =========================================================================
    // TAB 6 — STATIONS & UPGRADES
    // =========================================================================
    private static void layoutTab6Stations() {
        AchievementTab t = TAB_STATIONS;

        // Cistern Ladder (row 0)
        place(t, JM_CISTERN_PLATINUM, 0, 0, IFHY_CISTERN, JM_PLATINUM_INGOT);
        place(t, JM_CISTERN_REFINED_DIAMOND, 1, 0, JM_CISTERN_PLATINUM, CRAFT_REFINED_DIAMOND);
        place(t, JM_CISTERN_BLOOD, 2, 0, JM_CISTERN_REFINED_DIAMOND, BLOOD_INGOT);
        place(t, JM_CISTERN_STEEL, 3, 0, JM_CISTERN_BLOOD, CRAFT_STEEL_INGOT);
        place(t, JM_CISTERN_PHASE_STEEL, 4, 0, JM_CISTERN_STEEL, JM_PHASE_STEEL);

        // Cauldron Ladder (row 1)
        place(t, JM_CAULDRON_CORESTEEL, 0, 1, CRAFT_CAULDRON, JM_CORESTEEL_INGOT);
        place(t, JM_CAULDRON_SOULFORGED, 1, 1, JM_CAULDRON_CORESTEEL, CRAFT_STEEL_INGOT);
        place(t, JM_CAULDRON_PHASE_STEEL, 2, 1, JM_CAULDRON_SOULFORGED, JM_PHASE_STEEL);

        // Crucible & Forge Ladders (row 2)
        place(t, JM_CRUCIBLE_SOULFORGED, 0, 2, CRAFT_CRUCIBLE, CRAFT_STEEL_INGOT);
        place(t, JM_CRUCIBLE_ENDER, 1, 2, JM_CRUCIBLE_SOULFORGED, JM_PHASE_STEEL);
        place(t, JM_FORGE_DEADZONE, 3, 2, JM_TUNGSTEN_FORGE, JM_DEADZONE_ALLOY);
        place(t, JM_FORGE_ENDER, 4, 2, JM_FORGE_DEADZONE, JM_PHASE_STEEL);

        // Millstone Ladder (row 3)
        place(t, JM_MILLSTONE_OBSIDIAN, 0, 3, CRAFT_MILLSTONE, FIND_OBSIDIAN);
        place(t, JM_MILLSTONE_PLATINUM, 1, 3, JM_MILLSTONE_OBSIDIAN, JM_PLATINUM_INGOT);
        place(t, JM_MILLSTONE_PRISMATIC, 2, 3, JM_MILLSTONE_PLATINUM, JM_INGOT_PRISMATIC);
        place(t, JM_MILLSTONE_ENDER, 3, 3, JM_MILLSTONE_PRISMATIC, JM_PHASE_STEEL);

        // Saw Ladder (row 4, Diamond Saw sidegrade above/below Platinum Saw!)
        place(t, JM_SAW_PLATINUM, 0, 4, CRAFT_SAW, JM_PLATINUM_INGOT);
        place(t, JM_SAW_DIAMOND, 0, 5, CRAFT_SAW, CRAFT_DIAMOND_INGOT);
        place(t, JM_SAW_BLOOD, 1, 4, JM_SAW_PLATINUM, BLOOD_INGOT);
        place(t, JM_SAW_STEEL, 2, 4, JM_SAW_BLOOD, CRAFT_STEEL_INGOT);
        place(t, JM_SAW_DEADZONE, 3, 4, JM_SAW_STEEL, JM_DEADZONE_ALLOY);
        place(t, JM_SAW_ENDER, 4, 4, JM_SAW_DEADZONE, JM_PHASE_STEEL);

        // Diamond, coresteel and automation upgrades branch from the iron anvil.
        place(t, JM_ANVIL_NETHERRACK, 0, 6, ENTER_NETHER);
        place(t, JM_ANVIL_LITHIUM, 1, 6, IFHY_LITHIUM_REFINED);
        place(t, JM_ANVIL_IRON, 2, 6, CRAFT_IRON_INGOT, CRAFT_CAULDRON);
        place(t, JM_ANVIL_DIAMOND, 3, 5, JM_ANVIL_IRON, CRAFT_DIAMOND_INGOT);
        place(t, JM_ANVIL_CORESTEEL, 3, 6, JM_ANVIL_IRON, JM_CORESTEEL_INGOT);
        place(t, JM_ANVIL_PLATINUM, 4, 6, JM_ANVIL_CORESTEEL, JM_PLATINUM_INGOT);
        place(t, JM_ANVIL_GLASS, 0, 7, JM_HAMMER_ANVIL);

        place(t, JM_ANVIL_UPG_SIGNAL, 2, 7, JM_ANVIL_IRON, JM_SIGNAL_ALLOY);
        place(t, JM_ANVIL_UPG_BLOOD, 3, 7, JM_ANVIL_UPG_SIGNAL, BLOOD_INGOT);
        place(t, JM_ANVIL_UPG_DEADZONE, 4, 7, JM_ANVIL_UPG_BLOOD, JM_DEADZONE_ALLOY);
        place(t, JM_ANVIL_UPG_PHASE, 5, 7, JM_ANVIL_UPG_DEADZONE, JM_PHASE_STEEL);

        // Rain Barrels & Solar Drying (row 8)
        place(t, JM_RAIN_BARREL_WOOD, 0, 8, JM_RAIN_BARREL);
        place(t, JM_RAIN_BARREL_IRON, 1, 8, JM_RAIN_BARREL_WOOD);
        place(t, JM_SOLAR_DRYING_CABINET, 3, 8, JM_BREW_POWDER);
        place(t, JM_DIAMOND_SOLAR_CABINET, 4, 8, JM_SOLAR_DRYING_CABINET, CRAFT_DIAMOND_INGOT);

        // Event Condensers (row 9)
        place(t, JM_BLOOD_CONDENSER, 0, 9, BLOOD_INGOT);
        place(t, JM_BLOOD_CONDENSER_STEEL, 1, 9, JM_BLOOD_CONDENSER, CRAFT_STEEL_INGOT);
        place(t, JM_BLOOD_CONDENSER_DARK, 2, 9, JM_BLOOD_CONDENSER_STEEL, JM_DARK_INGOT);
        place(t, JM_ECLIPSE_CONDENSER, 4, 9, GET_ECLIPSE_SHARD);
        place(t, JM_ECLIPSE_CONDENSER_QUICKSILVER, 5, 9, JM_ECLIPSE_CONDENSER, JM_SEALED_QUICKSILVER);
        place(t, JM_ECLIPSE_CONDENSER_PHASE, 6, 9, JM_ECLIPSE_CONDENSER_QUICKSILVER, JM_PHASE_STEEL);
    }

    // =========================================================================
    // TAB 7 — AUTOMATION & WITHER
    // =========================================================================
    private static void layoutTab7Automation() {
        AchievementTab t = TAB_AUTOMATION;

        place(t, CURE_VILLAGER, 0, 0, CRAFT_SOUL_URN);

        // Left wing: Soul Automation
        place(t, CRAFT_PISTON, -1, -1, CRAFT_SOUL_URN);
        place(t, MAKE_PACKED_EARTH, -2, -1, CRAFT_PISTON);
        place(t, USE_PISTON_SHOVEL, -1, -2, CRAFT_PISTON);
        place(t, CRAFT_ASPHALT, -1, 0, CRAFT_SOUL_URN);
        place(t, CRAFT_NETHER_PLANT, -1, 1, CRAFT_SOUL_URN);
        place(t, FERTILIZE_NETHER_PLANT, -2, 1, CRAFT_NETHER_PLANT);
        place(t, ANGER_PIGMEN_WITH_PLANTS, -1, 2, CRAFT_NETHER_PLANT);

        // Villagers & Wither Ritual (non-overlapping trunks!)
        place(t, TRADED_WITH_BUTCHER, 1, -4, CURE_VILLAGER);
        place(t, MAX_LEVEL_BUTCHER, 2, -5, TRADED_WITH_BUTCHER);
        place(t, GET_RUNED_SKULL, 2, -4, TRADED_WITH_BUTCHER);

        place(t, TRADED_WITH_PRIEST, 1, -2, CURE_VILLAGER);
        place(t, MAX_LEVEL_PRIEST, 2, -2, TRADED_WITH_PRIEST);
        place(t, GET_INFUSED_SKULL, 3, -3, TRADED_WITH_PRIEST, GET_RUNED_SKULL);
        place(t, SUMMON_WITHER, 4, -3, GET_INFUSED_SKULL);
        place(t, KILLED_WITHER, 5, -3, SUMMON_WITHER);
        place(t, CRAFTED_BEACON, 5, -5, KILLED_WITHER);

        place(t, TRADED_WITH_LIBRARIAN, 1, 0, CURE_VILLAGER);
        place(t, FIND_DORMANT_SOULFORGE, 2, -1, CURE_VILLAGER);
        place(t, CONVERT_SOULFORGE, 5, 0, KILLED_WITHER, TRADED_WITH_LIBRARIAN, FIND_DORMANT_SOULFORGE);
        place(t, MAX_LEVEL_LIBRARIAN, 6, 0, CONVERT_SOULFORGE);

        place(t, MAKE_COMPANION_CUBE, 2, 1, TRADED_WITH_LIBRARIAN);
        place(t, POKE_COMPANION, 3, 1, MAKE_COMPANION_CUBE);
        place(t, VILLAGER_VESSEL, 3, 2, MAKE_COMPANION_CUBE);

        place(t, TRADED_WITH_BLACKSMITH, 1, 3, CURE_VILLAGER);
        place(t, MAX_LEVEL_BLACKSMITH, 2, 3, TRADED_WITH_BLACKSMITH);

        place(t, TRADED_WITH_FARMER, 1, 4, CURE_VILLAGER);
        place(t, MAX_LEVEL_FARMER, 2, 4, TRADED_WITH_FARMER);

        // Post-Wither Steel & Dark (strictly post-Wither!)
        place(t, MINE_STEEL, 6, -3, KILLED_WITHER);
        place(t, CRAFT_STEEL_INGOT, 7, -3, MINE_STEEL, JM_PLATINUM_INGOT, CRAFT_REFINED_DIAMOND);
        place(t, CRAFT_STEEL_LOCKER, 8, -4, CRAFT_STEEL_INGOT);
        place(t, STEEL_BATTLEAXE, 8, -3, CRAFT_STEEL_INGOT);
        place(t, STEEL_MATTOCK, 8, -2, CRAFT_STEEL_INGOT);
        place(t, JM_DARK_INGOT, 7, -1, CRAFT_STEEL_INGOT, BLOOD_INGOT);

        place(t, WITHER_BLOODMOON, 6, -2, KILLED_WITHER);
        place(t, CRAFT_CORPSE_EYE, 6, -1, WITHER_BLOODMOON);
    }

    // =========================================================================
    // TAB 8 — THE GREAT JOURNEY (already 0 errors, 0 warnings!)
    // =========================================================================
    private static void layoutTab8GreatJourney() {
        AchievementTab t = TAB_GREAT_JOURNEY;

        place(t, CONVERT_EYES_OF_ENDER, 0, 0, CONVERT_SOULFORGE, JM_END_ACCORD);

        place(t, JM_ENTER_DEADZONE, 1, 0, CONVERT_EYES_OF_ENDER);
        place(t, JM_GRAVITITE_ORE, 1, -1, JM_ENTER_DEADZONE);

        place(t, JM_ENTER_CRUEL_DESERT, 2, 0, JM_ENTER_DEADZONE);
        place(t, JM_SOLAR_QUARTZ, 2, -1, JM_ENTER_CRUEL_DESERT);

        place(t, JM_ENTER_GREAT_VOID, 3, 0, JM_ENTER_CRUEL_DESERT);
        place(t, JM_AETHER_CHUNK, 3, 1, JM_ENTER_GREAT_VOID);

        place(t, JM_ENTER_LOST_OCEAN, 4, 0, JM_ENTER_GREAT_VOID);
        place(t, JM_ABYSS_NODE, 4, -1, JM_ENTER_LOST_OCEAN);

        place(t, JM_ENTER_FROZEN_WASTES, 5, 0, JM_ENTER_LOST_OCEAN);
        place(t, JM_CRYOLITE, 5, -1, JM_ENTER_FROZEN_WASTES);

        place(t, JM_REACH_STRONGHOLD, 6, 0, JM_ENTER_FROZEN_WASTES);
        place(t, ENTER_END, 7, 0, JM_REACH_STRONGHOLD);
    }

    // =========================================================================
    // TAB 9 — BEYOND THE DRAGON
    // =========================================================================
    private static void layoutTab9EndGame() {
        AchievementTab t = TAB_END_GAME;

        place(t, KILLED_DRAGON, 0, 0, ENTER_END);

        // Upper: Outer End, Ender Assembler & Phase Portals
        place(t, JM_OUTER_END, 1, -1, KILLED_DRAGON);
        place(t, JM_ENDER_ASSEMBLER, 2, -1, JM_OUTER_END);
        place(t, JM_SEALED_QUICKSILVER, 3, -2, JM_ENDER_ASSEMBLER);
        place(t, JM_ENDSTONE_CERAMIC, 4, -2, JM_SEALED_QUICKSILVER);
        place(t, JM_PHASE_STEEL, 5, -1, JM_ENDER_ASSEMBLER, JM_ENDSTONE_CERAMIC);
        place(t, JM_PHASE_PORTAL, 6, -1, JM_PHASE_STEEL);

        // Center: Solar Eclipse & Nightmare Merchant -> Blood Wither
        place(t, FIRST_ECLIPSE, 1, 0, KILLED_DRAGON);
        place(t, GET_ECLIPSE_SHARD, 2, 0, FIRST_ECLIPSE);
        place(t, KILL_ECLIPSE_ANIMAL, 2, 1, FIRST_ECLIPSE);
        place(t, GET_MAGIC_FEATHER, 3, 1, KILL_ECLIPSE_ANIMAL);
        place(t, MAGIC_ARROW, 4, 1, GET_MAGIC_FEATHER);
        place(t, ECLIPSE_COW_MILK, 3, 2, KILL_ECLIPSE_ANIMAL);
        place(t, ECLIPSE_BOW, 5, 0, GET_ECLIPSE_SHARD, MAGIC_ARROW);

        place(t, NIGHTMARE_MERCHANT, 1, 2, FIRST_ECLIPSE);
        place(t, NIGHTMARE_MERCHANT_LEVEL_2, 2, 3, NIGHTMARE_MERCHANT);

        // 4 Eclipse mobs in nested disjoint L-rectangles left of col 0 (0 collisions, 0 crossings!)
        place(t, ECLIPSE_ENDERMAN, -4, 1, KILLED_DRAGON);
        place(t, ECLIPSE_GHAST, -3, 2, KILLED_DRAGON);
        place(t, ECLIPSE_SQUID, -2, 3, KILLED_DRAGON);
        place(t, ECLIPSE_SHADOW_ZOMBIE, -1, 4, KILLED_DRAGON);
        place(t, ECLIPSE_WITCH, 0, 5, ECLIPSE_SHADOW_ZOMBIE, ECLIPSE_SQUID, ECLIPSE_GHAST, ECLIPSE_ENDERMAN);

        place(t, NIGHTMARE_MERCHANT_LEVEL_3, 3, 4, NIGHTMARE_MERCHANT_LEVEL_2, ECLIPSE_WITCH);
        place(t, NIGHTMARE_MERCHANT_LEVEL_4, 4, 4, NIGHTMARE_MERCHANT_LEVEL_3);
        place(t, NIGHTMARE_MERCHANT_LEVEL_5, 5, 4, NIGHTMARE_MERCHANT_LEVEL_4);
        place(t, JM_BLOOD_BONE_ALTAR, 6, 4, NIGHTMARE_MERCHANT_LEVEL_5);
        place(t, KILL_BLOODWITHER, 7, 2, JM_BLOOD_BONE_ALTAR, ECLIPSE_BOW);
        place(t, RIFLE_RPG, 8, 2, KILL_BLOODWITHER);

        // Lower: 12-Beacon Chevron -> BEACON_ALL (rows 6..9, clear of row 5!)
        place(t, BEACON_GOLD,         0, 8, CRAFTED_BEACON);
        place(t, BEACON_IRON,         1, 7, CRAFTED_BEACON);
        place(t, BEACON_LAPIS,        2, 6, CRAFTED_BEACON);
        place(t, BEACON_DIAMOND,      3, 6, CRAFTED_BEACON);
        place(t, BEACON_EMERALD,      4, 6, CRAFTED_BEACON);
        place(t, MAX_STEEL_BEACON,    5, 6, CRAFTED_BEACON);
        place(t, BEACON_HELLFIRE,     6, 6, CRAFTED_BEACON);
        place(t, BEACON_GLOWSTONE,    7, 6, CRAFTED_BEACON);
        place(t, BEACON_GLASS,        8, 6, CRAFTED_BEACON);
        place(t, BEACON_DUNG,         9, 6, CRAFTED_BEACON);
        place(t, BEACON_SPIDER,      10, 7, CRAFTED_BEACON);
        place(t, BEACON_ENDER_BLOCK, 11, 8, CRAFTED_BEACON);
        place(t, BEACON_ALL,          5, 9,
                MAX_STEEL_BEACON, BEACON_GOLD, BEACON_IRON, BEACON_LAPIS, BEACON_DIAMOND,
                BEACON_EMERALD, BEACON_HELLFIRE, BEACON_GLOWSTONE, BEACON_GLASS,
                BEACON_DUNG, BEACON_SPIDER, BEACON_ENDER_BLOCK);
    }

    // =========================================================================
    // TAB 10 — SECRETS & FEATS (Hidden until >= 1 unlocked; staggered rows!)
    // =========================================================================
    private static void layoutTab10Extras() {
        AchievementTab t = TAB_EXTRAS;

        // 7 Deadly Sins
        place(t, SINNER, 1, 0);
        place(t, GREED, 0, -1);
        place(t, GLUTTONY, 1, -1);
        place(t, ENVY, 2, -1);
        place(t, SLOTH, 2, 0);
        place(t, WRATH, 2, 1);
        place(t, LUST, 1, 1);
        place(t, PRIDE, 0, 1);

        // Wayfarer Journals
        for (int i = 0; i < JOURNEY_JOURNALS.length; i++) {
            place(t, JOURNEY_JOURNALS[i], 4 + i, -1);
        }

        // Hidden Feats (2 clean rows, avoids 3x3 solid grid!)
        place(t, CRAFT_OVEN_FAST, 4, 1);
        place(t, KILL_BLOODZOMBIE, 5, 1);
        place(t, EAT_RAW_FOOD, 6, 1);
        place(t, KILL_WANDERING_TRADER, 7, 1);
        place(t, KILL_TERRENCE, 8, 1);
        place(t, SHADOW_JUMP_SCARE, 9, 1);
        place(t, DUNG_APPLE, 10, 1);

        place(t, RIDE_CHICKEN, 4, 3);
        place(t, ECLIPSE_COW_KNOCKBACK, 5, 3);
        place(t, HIGH_DAMAGE_ARROW, 6, 3);
        place(t, HIGH_PIERCE_ARROW, 7, 3);
        place(t, SURVIVE_HELL, 8, 3);
        place(t, JM_GLASS_ANVIL_SHATTER, 9, 3);

        // BTW Possession Tree (compact)
        place(t, POSSESS_ENTITY, 1, 5);
        place(t, POSSESS_ENTITY_WITH_DEATH, 2, 5, POSSESS_ENTITY);
        place(t, POSSESS_PIG, 0, 5, POSSESS_ENTITY);
        place(t, POSSESS_HORSE, 0, 6, POSSESS_ENTITY);
        place(t, POSSESS_VILLAGER, 0, 7, POSSESS_ENTITY);
        place(t, POSSESS_WOLF, 2, 6, POSSESS_ENTITY);
        place(t, POSSESS_SQUID_WITH_WOLF, 3, 6, POSSESS_WOLF);
        place(t, SQUID_TRANSFORMS_INTO_GHAST, 4, 6, POSSESS_SQUID_WITH_WOLF);
        place(t, POSSESS_CHICKEN, 2, 7, POSSESS_ENTITY);
        place(t, POSSESSED_CHICKEN_EXPLODES, 3, 7, POSSESS_CHICKEN);
        place(t, POSSESS_COW, 2, 8, POSSESS_ENTITY);
        place(t, COW_MUTANT_BIRTH, 3, 8, POSSESS_COW);
        place(t, POSSESS_SHEEP, 2, 9, POSSESS_ENTITY);
        place(t, SHEAR_POSSESSED_SHEEP_WITH_BLOCK_DISPENSER, 3, 9, POSSESS_SHEEP);
        place(t, LEAD_POSSESSED_SHEEP, 3, 10, POSSESS_SHEEP);
        place(t, SHEEP_DIVE_BOMB, 3, 11, POSSESS_SHEEP);
    }

    // =========================================================================
    // Helpers
    // =========================================================================
    private static void place(AchievementTab tab, Achievement<?> ach, int col, int row, Achievement<?>... parents) {
        if (ach == null || KILLED.contains(ach)) return;
        if (ach.tab != tab) {
            if (ach.tab != null) ach.tab.achievementList.remove(ach);
            ach.tab = tab;
            if (!tab.achievementList.contains(ach)) tab.achievementList.add(ach);
        }
        ((AchievementExt) ach).nightmareMode$setDisplay(row, col);
        List<Achievement<?>> validParents = new ArrayList<>();
        if (parents != null) {
            for (Achievement<?> p : parents) {
                if (p != null && !KILLED.contains(p)) validParents.add(p);
            }
        }
        ((AchievementAccessor) ach).setParentAchievements(validParents.toArray(new Achievement[0]));
    }

    private static void kill(Achievement<?> ach) {
        if (ach == null) return;
        KILLED.add(ach);
        AchievementList.achievementList.remove(ach);
        if (ach.tab != null) {
            ach.tab.achievementList.remove(ach);
        }
        for (AchievementTab tab : AchievementTabList.tabList) {
            if (tab != null && tab.achievementList != null) tab.achievementList.remove(ach);
        }
        Set<Achievement<?>> set = AchievementList.achievementsByEventType.get(ach.eventType);
        if (set != null) {
            set.remove(ach);
            if (set.isEmpty()) AchievementList.achievementsByEventType.remove(ach.eventType);
        }
    }

    private static void pruneKilledParents() {
        for (AchievementTab tab : AchievementTabList.tabList) {
            if (tab == null || tab.achievementList == null) continue;
            for (Object o : tab.achievementList) {
                Achievement<?> a = (Achievement<?>) o;
                if (a == null || a.parentAchievements == null) continue;
                List<Achievement<?>> kept = new ArrayList<>();
                for (Achievement<?> p : a.parentAchievements) {
                    if (p != null && !KILLED.contains(p)) kept.add(p);
                }
                ((AchievementAccessor) a).setParentAchievements(kept.toArray(new Achievement[0]));
            }
        }
    }

    private static void recalculateAllTabBounds() {
        for (AchievementTab tab : AchievementTabList.tabList) {
            if (tab == null || tab.achievementList == null || tab.achievementList.isEmpty()) continue;
            int minC = Integer.MAX_VALUE, maxC = Integer.MIN_VALUE;
            int minR = Integer.MAX_VALUE, maxR = Integer.MIN_VALUE;
            for (Object o : tab.achievementList) {
                Achievement<?> a = (Achievement<?>) o;
                if (a == null) continue;
                minC = Math.min(minC, a.displayColumn);
                maxC = Math.max(maxC, a.displayColumn);
                minR = Math.min(minR, a.displayRow);
                maxR = Math.max(maxR, a.displayRow);
            }
            if (minC != Integer.MAX_VALUE) {
                tab.minDisplayColumn = minC;
                tab.maxDisplayColumn = maxC;
                tab.minDisplayRow = minR;
                tab.maxDisplayRow = maxR;
            }
        }
    }
}
