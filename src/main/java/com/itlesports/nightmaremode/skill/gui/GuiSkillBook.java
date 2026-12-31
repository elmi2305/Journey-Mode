package com.itlesports.nightmaremode.skill.gui;

import com.itlesports.nightmaremode.skill.item.SkillBookTier;
import com.itlesports.nightmaremode.skill.layout.SkillBookTheme;
import com.itlesports.nightmaremode.util.NMFields;
import net.minecraft.src.Block;
import net.minecraft.src.GuiScreen;
import net.minecraft.src.Icon;
import net.minecraft.src.MathHelper;
import net.minecraft.src.ResourceLocation;
import net.minecraft.src.ScaledResolution;
import net.minecraft.src.Tessellator;
import net.minecraft.src.TextureMap;
import org.lwjgl.opengl.GL11;

import java.util.Random;

abstract class GuiSkillBook extends GuiScreen {
    protected static final int VIEW_INSET = 14;
    protected static final int VIEW_TOP = 34;
    private static final ResourceLocation BACKGROUND_TEXTURE = new ResourceLocation(NMFields.modID, "textures/gui/skill/background.png");
    private static final ResourceLocation TAB_OUTLINE_TEXTURE = new ResourceLocation(NMFields.modID, "textures/gui/skill/tab_outline.png");
    private static final double STAR_TILE_W = 512.0;
    private static final double STAR_TILE_H = 288.0;
    private static final int BLOCK_TILE_SIZE = 16;

    protected final SkillBookTier tier;
    protected SkillBookTheme theme;
    protected int paneWidth, paneHeight, paneLeft, paneTop;

    GuiSkillBook(SkillBookTier tier) {
        this.tier = tier;
    }

    @Override
    public void initGui() {
        // GuiScreen supplies scaled dimensions on every open and resize.
        if (tier == SkillBookTier.BASIC) {
            paneWidth = tier.maxWidth;
            paneHeight = tier.maxHeight;
        } else {
            paneWidth = Math.min(tier.maxWidth, width - 48);
            int available = height - 24;
            if (tier == SkillBookTier.PHASE) {
                available = Math.min(available, Math.max(SkillBookTier.DEADZONE.maxHeight, height - 48));
            }
            paneHeight = Math.min(tier.maxHeight, available);
        }
        // A journal tab extends 29 pixels past the right edge.
        paneLeft = Math.max(0, Math.min((width - paneWidth) / 2, width - paneWidth - 34));
        paneTop = (height - paneHeight) / 2;
    }

    protected int journalX() {
        return Math.min(paneLeft + paneWidth + 3, width - 31);
    }

    protected void drawBookFrame(int footer) {
        drawBookFrame(footer, 0.0, 0.0, -200.0, 200.0);
    }

    protected void drawBookFrame(int footer, double camX, double camY, double layoutMinY, double layoutMaxY) {
        GL11.glColor4f(1, 1, 1, 1);
        int x = paneLeft, y = paneTop + 18, right = x + paneWidth, bottom = paneTop + paneHeight;
        int l = x + VIEW_INSET, t = paneTop + VIEW_TOP, r = right - VIEW_INSET, b = bottom - footer;

        if (theme.classicFrame) {
            drawClassicMcFrame(x, y, right, bottom, l, t, r, b);
        } else {
            drawCustomOrnateFrame(x, y, right, bottom, l, t, r, b);
        }

        drawCanvasBackdrop(l, t, r, b, camX, camY, layoutMinY, layoutMaxY);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private void drawClassicMcFrame(int x, int y, int right, int bottom, int l, int t, int r, int b) {
        // Authentic vanilla Minecraft #C6C6C6 beveled window border at every book tier size.
        drawRect(x - 1, y - 1, right + 1, bottom + 1, 0xFF000000);
        drawRect(x, y, right, bottom, 0xFFC6C6C6);
        drawRect(x, y, right - 1, y + 2, 0xFFFFFFFF);
        drawRect(x, y, x + 2, bottom - 1, 0xFFFFFFFF);
        drawRect(x + 1, bottom - 2, right, bottom, 0xFF555555);
        drawRect(right - 2, y + 1, right, bottom, 0xFF555555);
        drawRect(right - 2, y, right - 1, y + 1, 0xFFC6C6C6);
        drawRect(x, bottom - 2, x + 1, bottom - 1, 0xFFC6C6C6);

        // Recessed inner viewport border (dark top/left, crisp white bottom/right).
        drawRect(l - 1, t - 1, r + 1, b + 1, 0xFF373737);
        drawRect(l, b, r + 1, b + 1, 0xFFFFFFFF);
        drawRect(r, t, r + 1, b + 1, 0xFFFFFFFF);
        drawRect(l, t, r, b, 0xFF000000);
    }

    private void drawCustomOrnateFrame(int x, int y, int right, int bottom, int l, int t, int r, int b) {
        SkillBookTheme.Frame frame = theme.frame;
        drawRect(x + 2, y + 3, right + 3, bottom + 3, 0x82000000);
        drawRect(x, y, right, bottom, frame.shadow());
        drawRect(x + 1, y + 1, right - 1, bottom - 1, frame.rim());
        drawRect(x + 2, y + 2, right - 2, bottom - 3, frame.highlight());
        drawRect(x + 3, y + 3, right - 2, bottom - 2, frame.shadow());
        drawRect(x + 5, y + 5, right - 5, bottom - 5, frame.surface());
        drawRect(x + 10, y + 8, right - 10, y + 9, theme.controls.accent());
        drawRivet(x + 7, y + 8);
        drawRivet(right - 8, y + 8);
        drawRivet(x + 7, bottom - 9);
        drawRivet(right - 8, bottom - 9);

        drawRect(l - 2, t - 2, r + 2, b + 2, frame.rim());
        drawRect(l - 1, t - 1, r + 1, b + 1, frame.shadow());
    }

    private void drawCanvasBackdrop(int l, int t, int r, int b, double camX, double camY,
                                    double layoutMinY, double layoutMaxY) {
        int w = r - l;
        int h = b - t;
        if (w <= 0 || h <= 0) return;
        switch (theme.backdrop) {
            case CLASSIC_STARS -> {
                drawTiledTexture(l, t, w, h, BACKGROUND_TEXTURE, STAR_TILE_W, STAR_TILE_H,
                        camX * 0.15, camY * 0.15, 1.0F);
                drawViewportVignette(l, t, r, b, 0x38000000, 0x30000000);
            }
            case ACHIEVEMENTS -> {
                drawAchievementsBackdrop(l, t, w, h, camX, camY, layoutMinY, layoutMaxY);
                drawViewportVignette(l, t, r, b, 0x55000000, 0x55000000);
            }
            case TILED_BLOCK -> {
                drawTiledTexture(l, t, w, h, theme.tileTexture, BLOCK_TILE_SIZE, BLOCK_TILE_SIZE,
                        camX * 0.5, camY * 0.5, theme.tileBrightness);
                drawViewportVignette(l, t, r, b, 0x48000000, 0x44000000);
            }
            case CUSTOM -> {
                drawGradientRect(l, t, r, b, theme.frame.canvasTop(), theme.frame.canvasBottom());
                drawPattern(l, t, r, b);
                int topShade = theme == SkillBookTheme.PAPER ? 0x22000000 : 0x55000000;
                int botShade = theme == SkillBookTheme.PAPER ? 0x1E000000 : 0x48000000;
                drawViewportVignette(l, t, r, b, topShade, botShade);
            }
        }
    }

    private void drawViewportVignette(int l, int t, int r, int b, int topShade, int botShade) {
        drawGradientRect(l, t, r, Math.min(b, t + 14), topShade, 0);
        drawGradientRect(l, Math.max(t, b - 14), r, b, 0, botShade);
    }

    private void drawTiledTexture(int x, int y, int width, int height, ResourceLocation texture,
                                  double tileW, double tileH, double scrollX, double scrollY, float brightness) {
        if (texture == null) return;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        mc.renderEngine.bindTexture(texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glColor4f(brightness, brightness, brightness, 1.0F);
        double u0 = scrollX / tileW;
        double v0 = scrollY / tileH;
        double u1 = u0 + width / tileW;
        double v1 = v0 + height / tileH;
        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        tess.addVertexWithUV(x, y + height, this.zLevel, u0, v1);
        tess.addVertexWithUV(x + width, y + height, this.zLevel, u1, v1);
        tess.addVertexWithUV(x + width, y, this.zLevel, u1, v0);
        tess.addVertexWithUV(x, y, this.zLevel, u0, v0);
        tess.draw();
        GL11.glPopAttrib();
    }

    private void drawAchievementsBackdrop(int x, int y, int width, int height,
                                          double camX, double camY, double layoutMinY, double layoutMaxY) {
        GL11.glPushAttrib(GL11.GL_SCISSOR_BIT | GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        applyViewportScissor(x, y, width, height);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        mc.renderEngine.bindTexture(TextureMap.locationBlocksTexture);

        int camXi = MathHelper.floor_double(camX * 0.65);
        int camYi = MathHelper.floor_double(camY * 0.65);
        int offX = camXi & 15;
        int offY = camYi & 15;
        int gxBase = camXi >> 4;
        int gyBase = camYi >> 4;

        // Normalize vertical tile row across the layout's height so ores deepen into bedrock near the bottom.
        double spanY = Math.max(240.0, (layoutMaxY - layoutMinY) * 0.65 + height);
        double minTileY = (layoutMinY * 0.65 - height * 0.35) / 16.0;
        double maxTileY = minTileY + spanY / 16.0;
        Random rng = new Random();

        for (int ty = -16; ty < height + 16; ty += 16) {
            int row = gyBase + (ty >> 4);
            double frac = (row - minTileY) / Math.max(12.0, maxTileY - minTileY);
            int depth = Math.max(0, Math.min(40, (int) Math.round(frac * 36.0)));
            float shade = Math.max(0.28F, Math.min(0.58F, 0.58F - depth * 0.008F));
            GL11.glColor4f(shade, shade, shade, 1.0F);
            for (int tx = -16; tx < width + 16; tx += 16) {
                int col = gxBase + (tx >> 4);
                Icon icon = achievementTileIcon(rng, col, row, depth);
                if (icon == null) icon = Block.stone.getIcon(0, 0);
                drawTexturedModelRectFromIcon(x + tx - offX, y + ty - offY, icon, 16, 16);
            }
        }
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopAttrib();
    }

    private static Icon achievementTileIcon(Random rng, int col, int row, int depth) {
        rng.setSeed(1234L + col * 3129871L ^ row * 116129781L);
        rng.nextInt();
        int roll = rng.nextInt(Math.max(1, 1 + depth)) + depth / 2;
        if (roll > 36 || depth >= 35) {
            return Block.bedrock.getIcon(0, 0);
        }
        if (roll == 22) {
            int rare = rng.nextInt(4);
            if (rare == 0) return Block.oreDiamond.getIcon(0, 0);
            if (rare == 1) return Block.oreRedstone.getIcon(0, 0);
            if (rare == 2) return Block.oreGold.getIcon(0, 0);
            return Block.oreLapis.getIcon(0, 0);
        }
        if (roll == 14) return Block.oreGold.getIcon(0, 0);
        if (roll == 10) return Block.oreIron.getIcon(0, 0);
        if (roll == 8) return Block.oreCoal.getIcon(0, 0);
        if (roll > 4) return Block.stone.getIcon(0, 0);
        if (roll > 1) return Block.dirt.getIcon(0, 0);
        return Block.sand.getIcon(0, 0);
    }

    private void applyViewportScissor(int x, int y, int width, int height) {
        ScaledResolution resolution = new ScaledResolution(this.mc.gameSettings, this.mc.displayWidth, this.mc.displayHeight);
        int scale = resolution.getScaleFactor();
        GL11.glScissor(x * scale, this.mc.displayHeight - (y + height) * scale, width * scale, height * scale);
    }

    private void drawRivet(int x, int y) {
        drawRect(x - 3, y - 1, x + 4, y + 2, theme.frame.shadow());
        drawRect(x - 1, y - 3, x + 2, y + 4, theme.frame.shadow());
        drawRect(x - 2, y - 1, x + 3, y + 2, theme.controls.accent());
        drawRect(x - 1, y - 2, x + 2, y + 3, theme.controls.accent());
        drawRect(x - 1, y - 1, x + 1, y + 1, theme.frame.highlight());
    }

    private final Random pattern = new Random();

    private void drawPattern(int l, int t, int r, int b) {
        if (r - l < 8 || b - t < 8) return;
        pattern.setSeed(713L);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glBegin(GL11.GL_QUADS);
        if (theme == SkillBookTheme.MASTERY_BLUE) {
            tint(theme.controls.accent(), 0.09F);
            for (int x = l + 12; x < r; x += 24) quad(x, t, 1, b - t);
            for (int y = t + 12; y < b; y += 24) quad(l, y, r - l, 1);
        } else if (theme == SkillBookTheme.PAPER) {
            // Subtle notebook-style faint ruled lines and fine paper grain.
            tint(0x8FA7BF, 0.22F);
            for (int y = t + 16; y < b; y += 16) quad(l, y, r - l, 1);
            tint(0xC88A8A, 0.20F);
            if (l + 22 < r) quad(l + 22, t, 1, b - t);
        }
        boolean paper = theme == SkillBookTheme.PARCHMENT_ARCHIVE || theme == SkillBookTheme.PAPER;
        int count = (r - l) * (b - t) / (paper ? 150 : 550);
        for (int i = 0; i < count; i++) {
            int x = l + 3 + pattern.nextInt(r - l - 6);
            int y = t + 3 + pattern.nextInt(b - t - 6);
            if (paper) {
                tint(theme.frame.shadow(), theme == SkillBookTheme.PAPER ? 0.055F : 0.11F);
                quad(x, y, 1 + i % 3, 1);
            } else if (theme == SkillBookTheme.PHASE_ASTRAL && i % 17 == 0) {
                tint(i % 2 == 0 ? theme.controls.accent() : theme.controls.search(), 0.46F);
                quad(x - 2, y, 5, 1);
                quad(x, y - 2, 1, 5);
                tint(0xFFFFFF, 0.86F);
                quad(x, y, 1, 1);
            } else {
                tint(i % 4 == 0 ? theme.frame.highlight() : theme.controls.accent(), 0.14F + (i % 5) * 0.07F);
                quad(x, y, 1, theme == SkillBookTheme.DEADZONE_CRIMSON && i % 3 == 0 ? 2 : 1);
            }
        }
        GL11.glEnd();
        GL11.glPopAttrib();
    }

    private static void quad(int x, int y, int w, int h) {
        GL11.glVertex2i(x, y + h);
        GL11.glVertex2i(x + w, y + h);
        GL11.glVertex2i(x + w, y);
        GL11.glVertex2i(x, y);
    }

    protected static void tint(int rgb, float alpha) {
        GL11.glColor4f((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, alpha);
    }

    protected void drawTab(int x, int y, boolean selected, boolean journal) {
        if (theme.classicFrame) {
            float value = selected || journal ? 1 : 0.65F;
            GL11.glColor4f(value, value, value, 1);
            mc.renderEngine.bindTexture(TAB_OUTLINE_TEXTURE);
            GL11.glPushMatrix();
            GL11.glTranslatef(journal ? x + 26 : x, y, 0);
            if (journal) GL11.glRotatef(90, 0, 0, 1);
            drawFullTexturedRect(0, 0, 26, 26);
            GL11.glPopMatrix();
        } else {
            drawRect(x, y, x + 26, y + 26, theme.frame.shadow());
            drawRect(x + 1, y + 1, x + 25, y + 25, selected ? theme.controls.accent() : theme.frame.rim());
            drawGradientRect(x + 2, y + 2, x + 24, y + 24,
                    selected ? theme.controls.active() : theme.frame.surface(), theme.frame.shadow());
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    private void drawFullTexturedRect(int x, int y, int width, int height) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(x, y + height, this.zLevel, 0, 1);
        t.addVertexWithUV(x + width, y + height, this.zLevel, 1, 1);
        t.addVertexWithUV(x + width, y, this.zLevel, 1, 0);
        t.addVertexWithUV(x, y, this.zLevel, 0, 0);
        t.draw();
    }
}
