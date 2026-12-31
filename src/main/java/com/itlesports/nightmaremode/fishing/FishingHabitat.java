package com.itlesports.nightmaremode.fishing;

import net.minecraft.src.*;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.LinkedHashMap;

public final class FishingHabitat {
    private static final Map<World, Map<Long, Float>> OFFSHORE = new WeakHashMap<>();
    public final float sourceDepth, offshore, maxDepth;
    public final float hookSourceDepth, averageSourceDepth;
    public final float descentMultiplier, rarityMultiplier;
    public final String biome;
    public final String biomeKey;

    public FishingHabitat(EntityFishHook hook, boolean lava) {
        World world = hook.worldObj;
        int x = MathHelper.floor_double(hook.posX), z = MathHelper.floor_double(hook.posZ);
        int surface = MathHelper.floor_double(hook.posY);
        Material fluid = lava ? Material.lava : Material.water;
        if (world.getBlockMaterial(x, surface, z) != fluid) surface--;
        float total = 0, hookDepth = 0;
        int[][] columns = {{0,0},{2,0},{-2,0},{0,2},{0,-2}};
        for (int[] column : columns) {
            int count = 0;
            for (int y = surface; y > 0 && count < 64; y--) {
                if (world.getBlockMaterial(x + column[0], y, z + column[1]) != fluid
                        || world.getBlockMetadata(x + column[0], y, z + column[1]) != 0) break;
                count++;
            }
            total += count;
            if (column[0] == 0 && column[1] == 0) hookDepth = count;
        }
        hookSourceDepth = hookDepth;
        averageSourceDepth = total / columns.length;
        sourceDepth = (hookSourceDepth + averageSourceDepth) * 0.5F;
        BiomeGenBase hookBiome = world.getBiomeGenForCoords(x, z);
        biome = hookBiome.biomeName.toLowerCase(Locale.ROOT);
        biomeKey = resolveFishingBiomeKey(world, hook, hookBiome);
        boolean ocean = !lava && "ocean".equals(biomeKey);
        offshore = ocean ? offshore(world, x, z) : 0;
        float habitatBonus = switch (biomeKey) {
            case "jungle" -> 30;
            case "swamp" -> 10;
            case "river", "cold" -> 20;
            default -> 0;
        };
        maxDepth = FishingGame.depthCap(sourceDepth, offshore, habitatBonus, ocean);
        descentMultiplier = FishingGame.deepWaterSpeed(sourceDepth, ocean);
        rarityMultiplier = FishingGame.deepWaterRarity(sourceDepth, ocean);
    }

    public static String classifyBiome(BiomeGenBase biome) {
        if (biome == null || biome.biomeName == null) return "river";
        String name = biome.biomeName.toLowerCase(Locale.ROOT);
        if (name.contains("ocean")) return "ocean";
        if (name.contains("beach")) return "beach";
        if (name.contains("swamp") || name.contains("bog")) return "swamp";
        if (name.contains("jungle")) return "jungle";
        if (name.contains("taiga") || name.contains("ice") || name.contains("frozen")
                || name.contains("snow") || name.contains("glacial")) return "cold";
        if (name.contains("desert") || name.contains("dry flats")) return "desert";
        return "river";
    }

    private static String resolveFishingBiomeKey(World world, EntityFishHook hook, BiomeGenBase hookBiome) {
        String key = classifyBiome(hookBiome);
        // Rivers passing through jungles, deserts, swamps, or cold biomes inherit the angler's shore biome.
        if ("river".equals(key) && hook.angler != null) {
            int ax = MathHelper.floor_double(hook.angler.posX);
            int az = MathHelper.floor_double(hook.angler.posZ);
            String anglerKey = classifyBiome(world.getBiomeGenForCoords(ax, az));
            if ("jungle".equals(anglerKey) || "swamp".equals(anglerKey)
                    || "cold".equals(anglerKey) || "desert".equals(anglerKey)) {
                return anglerKey;
            }
        }
        return key;
    }

    public boolean supportsGiantSquid() {
        return "ocean".equals(biomeKey) && maxDepth >= 175
                && offshore * 256 >= FishingTuning.GIANT_SQUID_MIN_OFFSHORE_BLOCKS;
    }

    private static synchronized float offshore(World world, int x, int z) {
        Map<Long, Float> cache = OFFSHORE.computeIfAbsent(world, ignored -> new LinkedHashMap<Long, Float>(64, 0.75F, true) {
            @Override protected boolean removeEldestEntry(Map.Entry<Long, Float> eldest) { return size() > 1024; }
        });
        long key = (long)(x >> 4) << 32 | (z >> 4) & 0xFFFFFFFFL;
        Float found = cache.get(key);
        if (found != null) return found;
        int centerX = (x & ~15) + 8, centerZ = (z & ~15) + 8;
        float distance = 256;
        // biome-cache queries use the seed and never request or generate terrain chunks.
        for (int ray = 0; ray < 16; ray++) {
            double angle = ray * Math.PI / 8;
            for (int radius = 16; radius <= 256 && radius < distance; radius += 16) {
                BiomeGenBase sample = world.getWorldChunkManager().getBiomeGenAt(
                        centerX + (int)(Math.cos(angle) * radius), centerZ + (int)(Math.sin(angle) * radius));
                if (!sample.biomeName.toLowerCase(Locale.ROOT).contains("ocean")) { distance = radius; break; }
            }
        }
        float result = distance / 256;
        cache.put(key, result);
        return result;
    }

}
