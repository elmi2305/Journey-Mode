package com.itlesports.nightmaremode.util;

import net.minecraft.src.Block;
import net.minecraft.src.Chunk;
import net.minecraft.src.ExtendedBlockStorage;
import net.minecraft.src.Item;
import net.minecraft.src.ItemStack;

/**
 * Remaps legacy item and block IDs relocated in commit cce6ef20 (Accessories compatibility)
 * when loading pre-migration worlds, without clobbering IDs if another addon registers them.
 */
public final class NMIdMigration {
    private static final int ITEM_SHIFT = 256;

    private NMIdMigration() {
    }

    public static int remapBlockId(int blockId) {
        // Relocated cup block IDs: 2551..2555 -> 2490..2494
        if (blockId >= 2551 && blockId <= 2555) {
            return blockId - 2551 + 2490;
        }
        return blockId;
    }

    public static int remapItemId(int itemId) {
        // Relocated cup ItemBlock IDs (unshifted block IDs)
        if (itemId >= 2551 && itemId <= 2555) {
            return remapBlockId(itemId);
        }
        int unshifted = itemId - ITEM_SHIFT;
        // 2600..2650 -> 4800..4850 (seaweed, twigs, hammers, cups, drill, nickel/lithium/crystal/diamond chains, washed/stomped iron)
        if (unshifted >= 2600 && unshifted <= 2650) {
            return (unshifted - 2600 + 4800) + ITEM_SHIFT;
        }
        // 2675 (perch) -> 4851
        if (unshifted == 2675) {
            return 4851 + ITEM_SHIFT;
        }
        // 2700..2720 -> 4852..4872 (bone shard, knives, ash, soul chip/flint, pighide, dusts, netherrack gear, lavafish, tungsten pickaxe)
        if (unshifted >= 2700 && unshifted <= 2720) {
            return (unshifted - 2700 + 4852) + ITEM_SHIFT;
        }
        // 2741 (knowledgeBook) -> 4873
        if (unshifted == 2741) {
            return 4873 + ITEM_SHIFT;
        }
        return itemId;
    }

    public static void migrateItemStack(ItemStack stack) {
        if (stack == null) return;
        int oldId = stack.itemID;
        int newId = remapItemId(oldId);
        if (newId == oldId) return;
        if (oldId >= 0 && oldId < Item.itemsList.length && Item.itemsList[oldId] != null) return;
        if (newId >= 0 && newId < Item.itemsList.length && Item.itemsList[newId] != null) {
            stack.itemID = newId;
        }
    }

    public static void migrateChunkBlocks(Chunk chunk) {
        if (chunk == null) return;
        ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
        if (sections == null) return;
        boolean modified = false;
        for (ExtendedBlockStorage section : sections) {
            if (section == null || section.isEmpty()) continue;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        int oldId = section.getExtBlockID(x, y, z);
                        int newId = remapBlockId(oldId);
                        if (newId == oldId) continue;
                        if (oldId >= 0 && oldId < Block.blocksList.length && Block.blocksList[oldId] != null) continue;
                        if (newId >= 0 && newId < Block.blocksList.length && Block.blocksList[newId] != null) {
                            section.setExtBlockID(x, y, z, newId);
                            modified = true;
                        }
                    }
                }
            }
        }
        if (modified) {
            chunk.isModified = true;
        }
    }
}
