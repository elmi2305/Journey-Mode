package com.itlesports.nightmaremode.agriculture;

import com.itlesports.nightmaremode.worldgen.JourneyBiome;

import java.util.List;

import static com.itlesports.nightmaremode.agriculture.JourneyFlower.*;
import static com.itlesports.nightmaremode.worldgen.JourneyBiome.*;

/** Shared by farmland/planter ticks and EMI. When present, the terrain block is the center bed itself. */
public record FlowerCross(JourneyFlower first, JourneyFlower second, JourneyFlower offspring,
                          JourneyBiome terrain, int basePercent) {
    public static final int SOIL_THRESHOLD = 50;
    public static final int SOIL_BONUS = 20;
    public static final int FERTILIZER_BONUS = 15;

    public static final List<FlowerCross> HYBRIDS = List.of(
            new FlowerCross(WHITEBELL, BOG_FLOWER, PINKBELL, null, 55),
            new FlowerCross(WATERLEAF, WHITEBELL, SNOW_FLOWER, SNOWY_VALLEY, 40),
            new FlowerCross(PINKBELL, WATERLEAF, GLOW_FLOWER, MISTY_JUNGLE, 40),
            new FlowerCross(PINKBELL, WHITEBELL, DRY_LEAF, DRY_FLATS, 40),
            new FlowerCross(ASHROOT, EMBER_FLOWER, ASH_FERN, null, 35),
            new FlowerCross(DRY_LEAF, GLOW_FLOWER, MAGMA_BLOSSOM, VOLCANIC_CALDERA, 25),
            new FlowerCross(SNOW_FLOWER, PINKBELL, RIME_BELL, GLACIAL_FROSTPEAK, 25));

    public static boolean isHybrid(JourneyFlower flower) {
        for (FlowerCross cross : HYBRIDS) {
            if (cross.offspring == flower) return true;
        }
        return false;
    }

    public static JourneyBiome requiredTerrain(JourneyFlower flower) {
        for (FlowerCross cross : HYBRIDS) {
            if (cross.offspring == flower) return cross.terrain;
        }
        return null;
    }

    public static FlowerCross find(JourneyFlower a, JourneyFlower b) {
        if (a == b) return isHybrid(a) ? null : new FlowerCross(a, a, a, null, 100);
        for (FlowerCross cross : HYBRIDS) {
            if (a == cross.first && b == cross.second || a == cross.second && b == cross.first) return cross;
        }
        return null;
    }

    public int chancePercent(float soil, boolean fertilized) {
        return Math.min(100, basePercent + (soil >= SOIL_THRESHOLD ? SOIL_BONUS : 0)
                + (fertilized ? FERTILIZER_BONUS : 0));
    }
}
