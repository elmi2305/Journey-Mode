package com.itlesports.nightmaremode.skill.layout;

import com.itlesports.nightmaremode.skill.item.SkillBookTier;
import net.minecraft.src.ResourceLocation;

public enum SkillBookTheme {
    // Tier 0 (Basic): authentic Minecraft GUI frame + tiled skill book starfield background.
    CLASSIC(SkillBookTier.BASIC, Backdrop.CLASSIC_STARS, true, null, 1.0F,
            classicFrame(), classicControls(),
            new Graph(0xFF5AB96F, 0xFFE1C16E, 0xFF6F91AC, 0xFF292929, 0xFF111111, 0xFFFF4FD8,
                    0x70C174, 0x638AA7, 0x4A4A52),
            0x78CF8B, 0xE7B777, 0x61DBEF, 0xFF825A, 0xB09AEF, 0x91A2CA, 0xF0C56D, 0xEE83CC),

    // Tier 1 (Mastery / Diamond) signature theme.
    MASTERY_BLUE(SkillBookTier.MASTERY, Backdrop.CUSTOM, false, null, 1.0F,
            new Frame(0xFF030B20, 0xFF3469AA, 0xFFB8EEFF, 0xFF112955, 0xFF102F55, 0xFF071326),
            new Controls(0xFF43D6FA, 0xFF155396, 0xFFC4FAFF, 0xFFE0EAFF, 0xFF071933, 0xFF79EAFF),
            new Graph(0xFF46E5C7, 0xFFFFDF89, 0xFF6DABFF, 0xFF345176, 0xFF0B1C3B, 0xFFEF92FF,
                    0x42CFCC, 0x639BE1, 0x385578),
            0x72DAD6, 0x92B5FF, 0x54DEFF, 0xE4B084, 0xADA2FF, 0x81CADD, 0xFFDD95, 0xEEA9F4),

    // Tier 1+ (Diamond skill book and above): Achievements-style underground strata + block tiling themes.
    ACHIEVEMENTS(SkillBookTier.MASTERY, Backdrop.ACHIEVEMENTS, true, null, 1.0F,
            classicFrame(), classicControls(),
            brightOnDarkGraph(),
            0x9EE69E, 0xF0D27C, 0x8CD6F2, 0xF29F7C, 0xC4B0F5, 0xA8C0DE, 0xF5D488, 0xF0A3D8),

    FLOWERS(SkillBookTier.MASTERY, Backdrop.TILED_BLOCK, true,
            new ResourceLocation("nightmare", "textures/gui/menu_backgrounds/journey.png"), 0.52F,
            classicFrame(), classicControls(),
            brightOnDarkGraph(),
            0xB2F29D, 0xFFE487, 0x9CE8FF, 0xFFAF8A, 0xDFB8FF, 0xB5E8D5, 0xFFF0A6, 0xFFB0DE),

    DIRT(SkillBookTier.MASTERY, Backdrop.TILED_BLOCK, true,
            new ResourceLocation("minecraft", "textures/blocks/dirt.png"), 0.52F,
            classicFrame(), classicControls(),
            brightOnDarkGraph(),
            0x9AD98E, 0xF2CB79, 0x8AD0EB, 0xF29A77, 0xC9B2F2, 0xA6C0D6, 0xF0CC82, 0xEB9ED0),

    SAND(SkillBookTier.MASTERY, Backdrop.TILED_BLOCK, true,
            new ResourceLocation("minecraft", "textures/blocks/sand.png"), 0.50F,
            classicFrame(), classicControls(),
            brightOnDarkGraph(),
            0x84D98E, 0xFFE07A, 0x7ED0F5, 0xFF9C72, 0xC6A8F5, 0x98C6DE, 0xF5D67D, 0xF09ACE),

    COBBLESTONE(SkillBookTier.MASTERY, Backdrop.TILED_BLOCK, true,
            new ResourceLocation("minecraft", "textures/blocks/cobblestone.png"), 0.50F,
            classicFrame(), classicControls(),
            brightOnDarkGraph(),
            0x8BE098, 0xF2D17B, 0x86D4F2, 0xF59D78, 0xC7B0F5, 0xA5C2DC, 0xF2CF84, 0xEE9FD2),

    STONE_BRICKS_1(SkillBookTier.MASTERY, Backdrop.TILED_BLOCK, true,
            new ResourceLocation("minecraft", "textures/blocks/stonebrick.png"), 0.52F,
            classicFrame(), classicControls(),
            brightOnDarkGraph(),
            0x8BE098, 0xF2D17B, 0x86D4F2, 0xF59D78, 0xC7B0F5, 0xA5C2DC, 0xF2CF84, 0xEE9FD2),

    STONE_BRICKS_2(SkillBookTier.MASTERY, Backdrop.TILED_BLOCK, true,
            new ResourceLocation("btw", "textures/blocks/stonebrick_strata_2.png"), 0.58F,
            classicFrame(), classicControls(),
            brightOnDarkGraph(),
            0x8CE09C, 0xF2D480, 0x8AD6F5, 0xF5A07D, 0xCBB5F7, 0xAAC6E0, 0xF5D48A, 0xF0A3D5),

    STONE_BRICKS_3(SkillBookTier.MASTERY, Backdrop.TILED_BLOCK, true,
            new ResourceLocation("btw", "textures/blocks/stonebrick_strata_3.png"), 0.66F,
            classicFrame(), classicControls(),
            brightOnDarkGraph(),
            0x8EE4A0, 0xF5D885, 0x8EDAF7, 0xF7A480, 0xCEB8FA, 0xAECAE3, 0xF7D88F, 0xF2A7D8),

    MOSSY_STONE_BRICKS(SkillBookTier.MASTERY, Backdrop.TILED_BLOCK, true,
            new ResourceLocation("minecraft", "textures/blocks/stonebrick_mossy.png"), 0.52F,
            classicFrame(), classicControls(),
            brightOnDarkGraph(),
            0x9BE699, 0xF5D882, 0x8EDBF2, 0xF5A27D, 0xCBB5F5, 0xA8CCD6, 0xF5D78A, 0xF0A5D4),

    WHITE_STONE_BRICKS(SkillBookTier.MASTERY, Backdrop.TILED_BLOCK, true,
            new ResourceLocation("btw", "textures/blocks/white_stone_brick.png"), 0.44F,
            classicFrame(), classicControls(),
            brightOnDarkGraph(),
            0x8BE098, 0xF2D17B, 0x86D4F2, 0xF59D78, 0xC7B0F5, 0xA5C2DC, 0xF2CF84, 0xEE9FD2),

    OBSIDIAN(SkillBookTier.MASTERY, Backdrop.TILED_BLOCK, true,
            new ResourceLocation("minecraft", "textures/blocks/obsidian.png"), 0.78F,
            classicFrame(), classicControls(),
            new Graph(0xFF66E8C8, 0xFFFFDC80, 0xFF9EA8FF, 0xFF453D5E, 0xFF14111E, 0xFFFF7AE0,
                    0x6BE6CA, 0x9BA4FA, 0x5A5075),
            0x8BE0DA, 0xCCA6FA, 0x7ED4FF, 0xFF98BE, 0xB89EFF, 0x96B0FA, 0xFFD49E, 0xF28AF5),

    NETHERRACK(SkillBookTier.MASTERY, Backdrop.TILED_BLOCK, true,
            new ResourceLocation("minecraft", "textures/blocks/netherrack.png"), 0.54F,
            classicFrame(), classicControls(),
            brightOnDarkGraph(),
            0x98E09B, 0xFFD580, 0x94D6F5, 0xFF9C7A, 0xD4B0F5, 0xB0C2DE, 0xFFD28C, 0xF5A0CC),

    NETHER_BRICK(SkillBookTier.MASTERY, Backdrop.TILED_BLOCK, true,
            new ResourceLocation("minecraft", "textures/blocks/nether_brick.png"), 0.72F,
            classicFrame(), classicControls(),
            brightOnDarkGraph(),
            0x98E09B, 0xFFD580, 0x94D6F5, 0xFF9C7A, 0xD4B0F5, 0xB0C2DE, 0xFFD28C, 0xF5A0CC),

    SOUL_SAND(SkillBookTier.MASTERY, Backdrop.TILED_BLOCK, true,
            new ResourceLocation("minecraft", "textures/blocks/soul_sand.png"), 0.62F,
            classicFrame(), classicControls(),
            brightOnDarkGraph(),
            0x94E0A8, 0xF5D284, 0x8EDAF2, 0xF5A082, 0xCEB4F5, 0xAAC8D9, 0xF5D68E, 0xF0A6D2),

    OAK_PLANKS(SkillBookTier.MASTERY, Backdrop.TILED_BLOCK, true,
            new ResourceLocation("minecraft", "textures/blocks/planks_oak.png"), 0.48F,
            classicFrame(), classicControls(),
            brightOnDarkGraph(),
            0x9AE096, 0xFFE082, 0x8FD8F5, 0xFFA27A, 0xCFB5F5, 0xA8C8DE, 0xFFE094, 0xF5A5D4),

    SPRUCE_PLANKS(SkillBookTier.MASTERY, Backdrop.TILED_BLOCK, true,
            new ResourceLocation("minecraft", "textures/blocks/planks_spruce.png"), 0.58F,
            classicFrame(), classicControls(),
            brightOnDarkGraph(),
            0x9AE096, 0xFFE082, 0x8FD8F5, 0xFFA27A, 0xCFB5F5, 0xA8C8DE, 0xFFE094, 0xF5A5D4),

    BRICKS(SkillBookTier.MASTERY, Backdrop.TILED_BLOCK, true,
            new ResourceLocation("minecraft", "textures/blocks/brick.png"), 0.52F,
            classicFrame(), classicControls(),
            brightOnDarkGraph(),
            0x9BE39B, 0xFFE082, 0x94DCFA, 0xFFA480, 0xD2B8F7, 0xAECAE0, 0xFFDF94, 0xF5A8D6),

    BOOKSHELF(SkillBookTier.MASTERY, Backdrop.TILED_BLOCK, true,
            new ResourceLocation("minecraft", "textures/blocks/bookshelf.png"), 0.48F,
            classicFrame(), classicControls(),
            brightOnDarkGraph(),
            0x9AE098, 0xFFE085, 0x90D8F5, 0xFFA480, 0xD0B6F5, 0xA8C8DE, 0xFFDF94, 0xF5A6D4),

    END_STONE(SkillBookTier.MASTERY, Backdrop.TILED_BLOCK, true,
            new ResourceLocation("minecraft", "textures/blocks/end_stone.png"), 0.44F,
            classicFrame(), classicControls(),
            brightOnDarkGraph(),
            0x8CE09C, 0xFFE07D, 0x88D4F5, 0xFFA07A, 0xD0B0FA, 0xA5C6DE, 0xFFE08F, 0xF2A0D4),

    SNOW(SkillBookTier.MASTERY, Backdrop.TILED_BLOCK, true,
            new ResourceLocation("minecraft", "textures/blocks/snow.png"), 0.78F,
            classicFrame(), classicControls(),
            darkInkGraph(),
            0x1F5C48, 0x6E421B, 0x1B4B6B, 0x8A3318, 0x4E296B, 0x2F445C, 0x7A4714, 0x7D1F44),

    // Tier 2 (Deadzone Codex) signature themes.
    DEADZONE_CRIMSON(SkillBookTier.DEADZONE, Backdrop.CUSTOM, false, null, 1.0F,
            new Frame(0xFF10090F, 0xFF814050, 0xFFFFB582, 0xFF291D29, 0xFF321622, 0xFF100D15),
            new Controls(0xFFFF5262, 0xFF741F37, 0xFFFFD7BE, 0xFFFFE0D4, 0xFF1A101B, 0xFFFFB764),
            new Graph(0xFFFF606C, 0xFFFFD176, 0xFFBF94C6, 0xFF563846, 0xFF20121E, 0xFF80F0E7,
                    0xF05360, 0xBD84AC, 0x633444),
            0xEC9279, 0xE5B376, 0xD6A6D9, 0xFF594F, 0xC783BD, 0xA890B4, 0xFFC183, 0xFF7495),

    PARCHMENT_ARCHIVE(SkillBookTier.DEADZONE, Backdrop.CUSTOM, false, null, 1.0F,
            new Frame(0xFF311D17, 0xFFA86E37, 0xFFFFDB8E, 0xFF513021, 0xFFE4C993, 0xFFB5905D),
            new Controls(0xFFECBE71, 0xFF285453, 0xFFFFE6AC, 0xFFFFE6C4, 0xFF39221B, 0xFFFFD975),
            new Graph(0xFF146155, 0xFFB64B18, 0xFF365677, 0xFF70604D, 0xFF35231D, 0xFF922254,
                    0x175047, 0x384864, 0x856947),
            0x1B5036, 0x723715, 0x124259, 0x952909, 0x522452, 0x303A4E, 0x803B0E, 0x821637),

    PAPER(SkillBookTier.DEADZONE, Backdrop.CUSTOM, false, null, 1.0F,
            new Frame(0xFF2B2D33, 0xFF7A808C, 0xFFE4E7EE, 0xFF42464F, 0xFFF4F1E8, 0xFFE5E0D3),
            new Controls(0xFF98B8D8, 0xFF2F445C, 0xFFF2F7FC, 0xFFF0F2F5, 0xFF262A32, 0xFF4E8DD1),
            darkInkGraph(),
            0x1D5748, 0x6E3B16, 0x1D486B, 0x8F2E14, 0x4E2866, 0x2F4054, 0x7A4212, 0x7A1A42),

    // Tier 3 (Phase Compendium) signature theme.
    PHASE_ASTRAL(SkillBookTier.PHASE, Backdrop.CUSTOM, false, null, 1.0F,
            new Frame(0xFF08051C, 0xFF7158C7, 0xFFAAFFFF, 0xFF22194A, 0xFF24174B, 0xFF070A20),
            new Controls(0xFFE480FF, 0xFF553386, 0xFFFFDAFF, 0xFFE3E0FF, 0xFF100D32, 0xFF67F7FF),
            new Graph(0xFF65F4EE, 0xFFFF99F1, 0xFF9E98FF, 0xFF493D77, 0xFF151331, 0xFFFFCA64,
                    0x5EE5F2, 0xAA8DF6, 0x514376),
            0x81E1DB, 0xC897F9, 0x56E3FF, 0xFF8ABD, 0xAF8FFF, 0x899CFF, 0xFFCD9B, 0xF575FA);

    public enum Backdrop {
        CLASSIC_STARS,
        ACHIEVEMENTS,
        TILED_BLOCK,
        CUSTOM
    }

    public record Frame(int shadow, int rim, int highlight, int surface, int canvasTop, int canvasBottom) {}
    public record Controls(int accent, int active, int activeText, int text, int input, int search) {}
    public record Graph(int unlocked, int ready, int available, int locked, int fill, int focus,
                        int unlockedEdge, int availableEdge, int lockedEdge) {}

    public final SkillBookTier required;
    public final Backdrop backdrop;
    public final boolean classicFrame;
    public final ResourceLocation tileTexture;
    public final float tileBrightness;
    public final Frame frame;
    public final Controls controls;
    public final Graph graph;
    private final int[] guideColors;

    SkillBookTheme(SkillBookTier required, Backdrop backdrop, boolean classicFrame,
                   ResourceLocation tileTexture, float tileBrightness,
                   Frame frame, Controls controls, Graph graph, int... guideColors) {
        this.required = required;
        this.backdrop = backdrop;
        this.classicFrame = classicFrame;
        this.tileTexture = tileTexture;
        this.tileBrightness = tileBrightness;
        this.frame = frame;
        this.controls = controls;
        this.graph = graph;
        this.guideColors = guideColors;
    }

    private static Frame classicFrame() {
        return new Frame(0xFF555555, 0xFF373737, 0xFFFFFFFF, 0xFFC6C6C6, 0xFF12141B, 0xFF0A0C12);
    }

    private static Controls classicControls() {
        return new Controls(0xFF6FA8DC, 0xFF8B8B8B, 0xFFFFFFFF, 0xFFF2F2F2, 0xFF282828, 0xFF70D6FF);
    }

    private static Graph brightOnDarkGraph() {
        return new Graph(0xFF62CC78, 0xFFF0CF75, 0xFF84B4DC, 0xFF3B3B40, 0xFF141418, 0xFFFF5CE0,
                0x74D680, 0x7BAAD4, 0x55555E);
    }

    private static Graph darkInkGraph() {
        return new Graph(0xFF15634F, 0xFFB84E14, 0xFF2A4F7A, 0xFF5E626B, 0xFF262A30, 0xFF9C1E5A,
                0x165947, 0x2F4E73, 0x6C707A);
    }

    public int guideColor(int index) {
        return guideColors[index % guideColors.length];
    }

    public boolean unlockedBy(SkillBookTier tier) {
        return required.level <= tier.level;
    }

    public static SkillBookTheme signature(SkillBookTier tier) {
        return switch (tier) {
            case BASIC -> CLASSIC;
            case MASTERY -> MASTERY_BLUE;
            case DEADZONE -> DEADZONE_CRIMSON;
            case PHASE -> PHASE_ASTRAL;
        };
    }

    public SkillBookTheme next(SkillBookTier tier) {
        SkillBookTheme[] themes = values();
        for (int i = 1; i <= themes.length; i++) {
            SkillBookTheme candidate = themes[(ordinal() + i) % themes.length];
            if (candidate.unlockedBy(tier)) return candidate;
        }
        return signature(tier);
    }
}
