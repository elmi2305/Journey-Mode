package com.itlesports.nightmaremode.client;

import btw.client.render.util.TranslucentModelBox;
import btw.entity.model.PlayerModel;
import com.itlesports.nightmaremode.scary.ScaryEvent;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.src.*;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

@Environment(EnvType.CLIENT)
public final class ScaryRenderer extends Gui {
    public static final int EYE_PANEL_ROWS = 18;
    private static final ScaryRenderer INSTANCE = new ScaryRenderer();
    private static final ResourceLocation TAB_EYE = new ResourceLocation("nightmare:textures/effects/scary_tab_eye.png");
    private static final ResourceLocation HORIZON_EYES = new ResourceLocation("nightmare:textures/effects/scary_horizon_eyes.png");
    private static final ResourceLocation ACHIEVEMENT_EYES_BG = new ResourceLocation("nightmare:textures/effects/scary_achievement_eyes.png");
    private static final ResourceLocation ACHIEVEMENT = new ResourceLocation("textures/gui/achievement/achievement_background.png");
    private static final ResourceLocation STEVE = new ResourceLocation("textures/entity/steve.png");
    private static final RenderItem ITEM_RENDERER = new RenderItem();
    private static final ModelBiped WAVER_EYES_MODEL = new ModelBiped(0.0F, 0.0F, 64, 32);
    private static final PlayerModel WAVER_PLAYER_MODEL = createPlayerModel();

    private static PlayerModel createPlayerModel() {
        PlayerModel model = new PlayerModel(0.0F, 0.0F, 64, 64);
        model.bipedHeadwear.cubeList.remove(0);
        TranslucentModelBox.addBoxTo(model.bipedHeadwear, 32, 0, -4, -8, -4, 8, 8, 8, 0.5F);
        model.bipedLeftArm = new ModelRenderer(model, 32, 48);
        model.bipedLeftArm.addBox(-1.0F, -2.0F, -2.0F, 4, 12, 4, 0.0F);
        model.bipedLeftArm.setRotationPoint(5.0F, 2.0F, 0.0F);
        model.bipedLeftLeg = new ModelRenderer(model, 16, 48);
        model.bipedLeftLeg.addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, 0.0F);
        model.bipedLeftLeg.setRotationPoint(1.9F, 12.0F, 0.0F);
        return model;
    }

    private ScaryRenderer() {}

    public static void overlay() {
        ScaryEvent event = ScaryEvents.active();
        boolean eyePanel = ScaryEvents.eyePanelActive();
        float stare = ScaryEvents.stareIntensity();
        float glitch = ScaryEvents.stareGlitch();
        if (event == null && !eyePanel && stare == 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen != null) return;
        ScaledResolution resolution = new ScaledResolution(mc.gameSettings, mc.displayWidth, mc.displayHeight);
        int width = resolution.getScaledWidth();
        int height = resolution.getScaledHeight();
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_LIGHTING);
            if (stare > 0) renderStareVignette(width, height, stare);
            if (eyePanel) {
                // match vanilla's single-column panel (150 wide, 9 pixels per row, top at 10).
                // the panel itself is drawn by guiingame; only its contents are replaced here.
                int panelWidth = 150;
                int panelHeight = EYE_PANEL_ROWS * 9;
                double pulse = 1 + .009 * Math.sin(ScaryEvents.now() * .004);
                double imageSize = Math.min(panelWidth - 8, panelHeight - 8) * pulse;
                double imageLeft = (width - panelWidth) / 2 + (panelWidth - imageSize) / 2;
                double imageTop = 10 + (panelHeight - imageSize) / 2;
                mc.getTextureManager().bindTexture(TAB_EYE);
                GL11.glEnable(GL11.GL_TEXTURE_2D);
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                GL11.glDisable(GL11.GL_ALPHA_TEST);
                GL11.glDepthMask(false);
                GL11.glColor4f(1, 1, 1, .72f);
                quad(imageLeft, imageTop, imageSize, imageSize);
                if (glitch > 0) {
                    // displaced translucent eye fragments accompany the screen interference.
                    GL11.glColor4f(.5f, .8f, .85f, glitch * .19f);
                    quad(imageLeft + 5 * glitch, imageTop, imageSize, imageSize);
                    GL11.glColor4f(.65f, .2f, .2f, glitch * .16f);
                    quad(imageLeft - 7 * glitch, imageTop + 1, imageSize, imageSize);
                }
            }
            if (glitch > 0) renderStareGlitch(width, height, glitch);
            if (event == ScaryEvent.ACHIEVEMENT) {
                double phase = ScaryEvents.elapsed() / 3000.0;
                double edge = Math.max(0, 1 - Math.min(phase, 1 - phase) * 8);
                int x = width - 160;
                int y = -(int)(Math.pow(edge, 4) * 36);
                GL11.glEnable(GL11.GL_TEXTURE_2D);
                GL11.glColor4f(1, 1, 1, 1);
                mc.getTextureManager().bindTexture(ACHIEVEMENT);
                INSTANCE.drawTexturedModalRect(x, y, 96, 202, 160, 32);
                mc.fontRenderer.drawString(I18n.getString("achievement.get"), x + 30, y + 7, 0xffff00);
                // long titles fit the same reserved text area without running offscreen.
                GL11.glPushMatrix();
                GL11.glTranslatef(x + 30, y + 18, 0);
                float scale = Math.min(1, 125f / mc.fontRenderer.getStringWidth(ScaryEvents.title()));
                GL11.glScalef(scale, scale, 1);
                mc.fontRenderer.drawString(ScaryEvents.title(), 0, 0, 0xffffff);
                GL11.glPopMatrix();
                RenderHelper.enableGUIStandardItemLighting();
                ITEM_RENDERER.renderItemAndEffectIntoGUI(mc.fontRenderer, mc.getTextureManager(), new ItemStack(Item.eyeOfEnder), x + 8, y + 8);
            }
            if (event == ScaryEvent.ACHIEVEMENT_REMOVED && ScaryEvents.elapsed() < ScaryEvents.ACHIEVEMENT_REMOVED_TOAST_MS) {
                renderAchievementRemovedToast(mc, width);
            }
            if (event == ScaryEvent.STEAM_NOTIFICATION) renderSteamNotification(mc, width, height);
        } finally {
            GL11.glPopAttrib();
        }
    }

    private static final ResourceLocation STEAM_TOAST = new ResourceLocation("nightmare:dynamic/steam_toast");

    private static void renderSteamNotification(Minecraft mc, int width, int height) {
        double elapsed = ScaryEvents.elapsed();
        double enter = Math.min(1, Math.max(0, elapsed / 320));
        double exit = Math.min(1, Math.max(0, (elapsed - 4400) / 450));
        double visible = Math.pow(1 - exit, 3) - Math.pow(1 - enter, 3);
        if (visible <= 0) return;

        String sender = ScaryEvents.steamSender();
        String message = ScaryEvents.steamMessage();
        bindSteamToast(mc.getTextureManager(), sender == null ? "Herobrine" : sender, message == null ? "..." : message);

        // Work in framebuffer pixels so GUI scaling never magnifies the type or hairlines.
        int scale = new ScaledResolution(mc.gameSettings, mc.displayWidth, mc.displayHeight).getScaleFactor();
        double right = mc.displayWidth / (double) scale;
        double left = (mc.displayWidth - 320) / (double) scale;
        double top = (mc.displayHeight - Math.round(64 * visible)) / (double) scale;
        double bottom = top + 64.0 / scale;
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(left, bottom, 0, 0, 1);
        t.addVertexWithUV(right, bottom, 0, 1, 1);
        t.addVertexWithUV(right, top, 0, 1, 0);
        t.addVertexWithUV(left, top, 0, 0, 0);
        t.draw();
    }

    private static void bindSteamToast(TextureManager textures, String sender, String message) {
        // Reuse one GPU texture and rasterize only when the preview changes.
        class Preview {
            static String lastSender, lastMessage;
        }
        DynamicTexture texture = (DynamicTexture) textures.getTexture(STEAM_TOAST);
        if (texture == null || !sender.equals(Preview.lastSender) || !message.equals(Preview.lastMessage)) {
            java.awt.image.BufferedImage image = paintSteamToast(sender, message);
            if (texture == null) {
                textures.loadTexture(STEAM_TOAST, new DynamicTexture(image));
            } else {
                image.getRGB(0, 0, 320, 64, texture.getTextureData(), 0, 320);
                texture.updateDynamicTexture();
            }
            Preview.lastSender = sender;
            Preview.lastMessage = message;
        }
        textures.bindTexture(STEAM_TOAST);
    }

    private static java.awt.image.BufferedImage paintSteamToast(String sender, String message) {
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(320, 64, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = image.createGraphics();
        try {
            g.setColor(new java.awt.Color(0x0f1216));
            g.fillRect(0, 0, 320, 64);
            g.setPaint(new java.awt.GradientPaint(0, 1, new java.awt.Color(0x262b33), 0, 63, new java.awt.Color(0x171a21)));
            g.fillRect(1, 1, 318, 62);
            g.setColor(new java.awt.Color(0x373d46));
            g.fillRect(1, 1, 318, 1);
            g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);

            // Moonlit ridges in a square profile picture.
            g.setPaint(new java.awt.GradientPaint(0, 14, new java.awt.Color(0x192c50), 0, 46, new java.awt.Color(0x92cbd7)));
            g.fillRect(14, 14, 36, 36);
            g.setColor(new java.awt.Color(0xdafaff));
            g.fillOval(33, 20, 10, 10);
            g.fillRect(21, 21, 1, 1);
            g.fillRect(28, 26, 1, 1);
            g.setColor(new java.awt.Color(0x304963));
            g.fillPolygon(new int[]{14, 23, 32, 39, 50, 50, 14}, new int[]{39, 29, 36, 31, 40, 50, 50}, 7);
            g.setColor(new java.awt.Color(0x101d30));
            g.fillPolygon(new int[]{14, 24, 32, 44, 50, 50, 14}, new int[]{36, 40, 44, 35, 33, 50, 50}, 7);
            g.setColor(new java.awt.Color(0x57cbde));
            g.fillRect(50, 14, 2, 36);

            g.setColor(new java.awt.Color(0x8996a5));
            g.fillRoundRect(291, 15, 15, 11, 4, 4);
            g.fillPolygon(new int[]{294, 294, 299}, new int[]{25, 30, 25}, 3);
            g.setColor(new java.awt.Color(0x21262e));
            for (int x = 294; x <= 302; x += 4) g.fillOval(x, 20, 2, 2);

            g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 14));
            g.setColor(new java.awt.Color(0x66c0f4));
            g.drawString(steamPreview(g, sender, 216), 64, 27);
            g.setFont(g.getFont().deriveFont(java.awt.Font.PLAIN));
            g.setColor(new java.awt.Color(0xb8bcbf));
            g.drawString(steamPreview(g, message, 242), 64, 46);
        } finally {
            g.dispose();
        }
        return image;
    }

    private static String steamPreview(java.awt.Graphics2D g, String text, int width) {
        java.awt.FontMetrics metrics = g.getFontMetrics();
        if (metrics.stringWidth(text) <= width) return text;
        int end = 0;
        while (end < text.length()) {
            int next = text.offsetByCodePoints(end, 1);
            if (metrics.stringWidth(text.substring(0, next) + "...") > width) break;
            end = next;
        }
        return text.substring(0, end) + "...";
    }

    private void drawSkinFace(int x, int y, int size, int u, int v) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(x, y + size, 0, u / 64.0, (v + 8) / 64.0);
        t.addVertexWithUV(x + size, y + size, 0, (u + 8) / 64.0, (v + 8) / 64.0);
        t.addVertexWithUV(x + size, y, 0, (u + 8) / 64.0, v / 64.0);
        t.addVertexWithUV(x, y, 0, u / 64.0, v / 64.0);
        t.draw();
    }

    private static void renderStareVignette(int width, int height, float intensity) {
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDepthMask(false);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (int y = 0; y < 18; y++) {
            for (int x = 0; x < 28; x++) {
                for (int corner = 0; corner < 4; corner++) {
                    double u = (x + (corner == 1 || corner == 2 ? 1 : 0)) / 28.0;
                    double v = (y + (corner >= 2 ? 1 : 0)) / 18.0;
                    double radius = Math.sqrt(Math.pow((u - .5) * 2, 2) + Math.pow((v - .5) * 2, 2));
                    double edge = Math.max(0, Math.min(1, (radius - .25) / .85));
                    double fade = edge * edge * (3 - 2 * edge);
                    t.setColorRGBA(10, 0, 2, (int)(225 * fade * intensity));
                    t.addVertex(u * width, v * height, 0);
                }
            }
        }
        t.draw();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private static void renderStareGlitch(int width, int height, float intensity) {
        // short, dim horizontal dropouts; no full-screen flashes or persistent render targets.
        long burst = ScaryEvents.now() / 2300;
        java.util.Random noise = new java.util.Random(burst);
        int dark = ((int)(85 * intensity) << 24) | 0x030507;
        int split = ((int)(40 * intensity) << 24) | 0x527c80;
        for (int band = 0; band < 3; band++) {
            int y = noise.nextInt(Math.max(1, height));
            int thickness = 1 + noise.nextInt(3);
            drawRect(0, y, width, Math.min(height, y + thickness), dark);
            int x = noise.nextInt(Math.max(1, width));
            drawRect(x, y, Math.min(width, x + width / 4), Math.min(height, y + 1), split);
        }
        for (int i = 0; i < 16; i++) {
            int x = noise.nextInt(Math.max(1, width));
            int y = noise.nextInt(Math.max(1, height));
            drawRect(x, y, Math.min(width, x + 2 + noise.nextInt(12)), Math.min(height, y + 1), split);
        }
    }

    private static void quad(double x, double y, double width, double height) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(x, y + height, 0, 0, 1);
        t.addVertexWithUV(x + width, y + height, 0, 1, 1);
        t.addVertexWithUV(x + width, y, 0, 1, 0);
        t.addVertexWithUV(x, y, 0, 0, 0);
        t.draw();
    }

    public static void figure(float partialTicks) {
        if (ScaryEvents.active() != ScaryEvent.FIGURE || ScaryEvents.figure() == null) return;
        Vec3 position = ScaryEvents.figure();
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(position.xCoord - RenderManager.renderPosX, position.yCoord - RenderManager.renderPosY,
                    position.zCoord - RenderManager.renderPosZ);
            GL11.glRotatef(-ScaryEvents.figureYaw(), 0, 1, 0);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_FOG);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glColor4f(0, 0, 0, 1);
            // smooth anatomical masses form a tall stationary t-pose; nothing is added to the world.
            ellipsoid(0, 2.5, 0, .18, .25, .17);
            ellipsoid(0, 2.22, 0, .105, .15, .10);
            ellipsoid(0, 1.92, 0, .31, .37, .17);
            ellipsoid(0, 1.57, 0, .22, .30, .14);
            ellipsoid(0, 1.30, 0, .25, .22, .17);
            for (int side : new int[]{-1, 1}) {
                ellipsoid(side * .16, .96, 0, .13, .40, .14);
                ellipsoid(side * .18, .39, 0, .09, .34, .10);
                ellipsoid(side * .18, .08, -.09, .10, .08, .20);
                ellipsoid(side * .52, 2.12, 0, .31, .105, .11);
                ellipsoid(side * .99, 2.12, 0, .27, .073, .08);
                ellipsoid(side * 1.29, 2.12, 0, .13, .047, .085);
            }
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private static void ellipsoid(double x, double y, double z, double rx, double ry, double rz) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (int latitude = 0; latitude < 10; latitude++) {
            for (int longitude = 0; longitude < 16; longitude++) {
                for (int corner = 0; corner < 4; corner++) {
                    double a = Math.PI * ((latitude + (corner >= 2 ? 1 : 0)) / 10.0 - .5);
                    double b = Math.PI * 2 * (longitude + (corner == 1 || corner == 2 ? 1 : 0)) / 16.0;
                    t.addVertex(x + rx * Math.cos(a) * Math.cos(b), y + ry * Math.sin(a), z + rz * Math.cos(a) * Math.sin(b));
                }
            }
        }
        t.draw();
    }

    private static void renderAchievementRemovedToast(Minecraft mc, int width) {
        Achievement<?> ach = ScaryEvents.removedAchievement();
        if (ach == null) return;
        double elapsed = ScaryEvents.elapsed();
        double total = ScaryEvents.ACHIEVEMENT_REMOVED_TOAST_MS;
        double enter = Math.min(1.0, elapsed / 450.0);
        double exit = Math.min(1.0, Math.max(0.0, (elapsed - (total - 450.0)) / 450.0));
        double slide = Math.min(enter, 1.0 - exit);
        double edge = 1.0 - slide;
        int x = width - 160;
        int y = -(int) (edge * edge * 36.0);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
        mc.getTextureManager().bindTexture(ACHIEVEMENT);
        INSTANCE.drawTexturedModalRect(x, y, 96, 202, 160, 32);
        mc.fontRenderer.drawString("Achievement removed!", x + 30, y + 7, 0xffff00);
        String name = StatCollector.translateToLocal(ach.getName());
        GL11.glPushMatrix();
        GL11.glTranslatef(x + 30, y + 18, 0);
        int textW = Math.max(1, mc.fontRenderer.getStringWidth(name));
        float scale = Math.min(1.0f, 125.0f / textW);
        GL11.glScalef(scale, scale, 1.0f);
        mc.fontRenderer.drawString(name, 0, 0, 0xffffff);
        GL11.glPopMatrix();
        if (ach.theItemStack != null && ach.theItemStack.getItem() != null) {
            RenderHelper.enableGUIStandardItemLighting();
            ITEM_RENDERER.renderItemAndEffectIntoGUI(mc.fontRenderer, mc.getTextureManager(), ach.theItemStack, x + 8, y + 8);
        }
    }

    public static void renderAchievementEyesBackground(Minecraft mc, int mapLeft, int mapTop, int mapW, int mapH) {
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
            mc.getTextureManager().bindTexture(ACHIEVEMENT_EYES_BG);
            double tileW = 256.0;
            double tileH = 128.0;
            double uMax = mapW / tileW;
            double vMax = mapH / tileH;
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            t.addVertexWithUV(mapLeft, mapTop + mapH, 0.0, 0.0, vMax);
            t.addVertexWithUV(mapLeft + mapW, mapTop + mapH, 0.0, uMax, vMax);
            t.addVertexWithUV(mapLeft + mapW, mapTop, 0.0, uMax, 0.0);
            t.addVertexWithUV(mapLeft, mapTop, 0.0, 0.0, 0.0);
            t.draw();
        } finally {
            GL11.glPopAttrib();
        }
    }

    public static void horizonWaver(float partialTicks) {
        if (!ScaryEvents.waverVisible()) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityClientPlayerMP player = mc.thePlayer;
        if (player == null) return;
        Vec3 pos = ScaryEvents.waverPos();
        Vec3 eye = player.getPosition(partialTicks);
        double dx = eye.xCoord - pos.xCoord;
        double dz = eye.zCoord - pos.zCoord;
        double dy = eye.yCoord - (pos.yCoord + 1.55);
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0F;
        float headPitch = (float) -(Math.atan2(dy, horiz) * 180.0 / Math.PI);
        double jumpOffset = ScaryEvents.waverJumpOffset();
        boolean eyesSkin = ScaryEvents.waverUsesEyesSkin();
        ResourceLocation texture = eyesSkin ? HORIZON_EYES
                : (ScaryEvents.waverSkin() != null ? ScaryEvents.waverSkin() : STEVE);
        ModelBiped model = eyesSkin ? WAVER_EYES_MODEL : WAVER_PLAYER_MODEL;

        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(
                    pos.xCoord - RenderManager.renderPosX,
                    pos.yCoord + jumpOffset - RenderManager.renderPosY,
                    pos.zCoord - RenderManager.renderPosZ
            );
            GL11.glRotatef(180.0F - yaw, 0.0F, 1.0F, 0.0F);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            GL11.glScalef(-0.9375F, -0.9375F, 0.9375F);
            GL11.glTranslatef(0.0F, -1.5078125F, 0.0F);

            mc.getTextureManager().bindTexture(texture);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_LIGHTING);
            if (eyesSkin) {
                GL11.glDisable(GL11.GL_FOG);
            }
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

            model.isChild = false;
            model.isSneak = ScaryEvents.waverCrouching();
            model.onGround = ScaryEvents.waverSwingProgress();
            model.isRiding = false;
            model.aimedBow = false;
            model.heldItemLeft = 0;
            model.heldItemRight = 0;
            model.render(player, 0.0F, 0.0F, (ScaryEvents.now() % 100000L) * 0.02F, 0.0F, headPitch, 0.0625F);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
