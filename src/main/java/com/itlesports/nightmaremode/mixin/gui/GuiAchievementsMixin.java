package com.itlesports.nightmaremode.mixin.gui;

import api.achievement.AchievementHandler;
import api.achievement.AchievementTab;
import com.itlesports.nightmaremode.achievements.JourneyAchievementTabs;
import com.itlesports.nightmaremode.client.JourneyAchievementGuiHelper;
import com.itlesports.nightmaremode.client.JourneyAchievementGuiHelper.NodeState;
import emi.dev.emi.emi.api.EmiApi;
import emi.dev.emi.emi.api.stack.EmiStack;
import emi.dev.emi.emi.api.stack.EmiStackInteraction;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.src.*;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Classic Minecraft / BTW beveled Achievement screen with Journey Mode's strict
 * zero-spoiler fog-of-war:
 * - Unlocked nodes display their real frame, item icon, name, description, and EMI lookup.
 * - Frontier nodes (all parents unlocked) show only the BTW '?' symbol — no silhouette,
 *   no real name, no description, and no EMI lookup.
 * - All other nodes and future era tabs stay hidden until reached.
 */
@Environment(EnvType.CLIENT)
@Mixin(GuiAchievements.class)
public abstract class GuiAchievementsMixin extends GuiScreen {
    @Shadow protected int achievementsPaneWidth;
    @Shadow protected int achievementsPaneHeight;
    @Shadow protected int mouseX;
    @Shadow protected int mouseY;
    @Shadow private static int tabIndex;

    @Unique private static final ResourceLocation JM_TABS_TEX = new ResourceLocation("btw", "textures/gui/achievement/tabs.png");
    @Unique private static final ResourceLocation JM_SYMBOLS_TEX = new ResourceLocation("btw", "textures/gui/achievement/symbols.png");
    @Unique private static final ResourceLocation JM_TRADING_TEX = new ResourceLocation("btw", "textures/gui/trading.png");
    @Unique private static final ResourceLocation JM_DEFAULT_SHAPE = new ResourceLocation("btw", "textures/gui/achievement/shape/default.png");

    @Unique private static final int JM_GRID = JourneyAchievementTabs.GRID_SIZE;
    @Unique private static final int JM_HEADER_H = 17;
    @Unique private static final int JM_BORDER = 9;
    @Unique private static final int JM_TAB_W = 28;
    @Unique private static final int JM_TAB_H = 32;
    @Unique private static boolean jmDevRevealAll = false;

    @Unique private int jmPaneW = 360;
    @Unique private int jmPaneH = 240;
    @Unique private int jmGuiLeft = 0;
    @Unique private int jmGuiTop = 0;
    @Unique private int jmMapLeft = 0;
    @Unique private int jmMapTop = 0;
    @Unique private int jmMapW = 342;
    @Unique private int jmMapH = 214;
    @Unique private double jmCamX = 0.0D;
    @Unique private double jmCamY = 0.0D;
    @Unique private int jmDragLastX = 0;
    @Unique private int jmDragLastY = 0;
    @Unique private boolean jmDragging = false;
    @Unique private boolean jmMovedDuringDrag = false;
    @Unique private Achievement<?> jmHoveredAch = null;
    @Unique private AchievementTab jmHoveredTab = null;
    @Unique private int jmLastTabIndex = -1;
    @Unique private int jmTabScroll = 0;

    @Unique
    private void jmUpdateLayout() {
        this.jmPaneW = Math.max(256, Math.min(this.width - 40, 560));
        this.jmPaneH = Math.max(186, Math.min(this.height - 52, 340));
        this.achievementsPaneWidth = this.jmPaneW;
        this.achievementsPaneHeight = this.jmPaneH;
        this.jmGuiLeft = (this.width - this.jmPaneW) / 2;
        this.jmGuiTop = (this.height - this.jmPaneH) / 2 + 12;
        this.jmMapLeft = this.jmGuiLeft + JM_BORDER;
        this.jmMapTop = this.jmGuiTop + JM_HEADER_H;
        this.jmMapW = this.jmPaneW - JM_BORDER * 2;
        this.jmMapH = this.jmPaneH - JM_HEADER_H - JM_BORDER;
    }

    @Unique
    private int jmMaxVisibleTabs() {
        return Math.max(1, (this.jmPaneW - 4) / JM_TAB_W);
    }

    @Unique
    private AchievementTab jmResolveActiveTab(List<AchievementTab> visible) {
        if (visible.isEmpty()) return null;
        for (AchievementTab t : visible) {
            if (t.getIndex() == tabIndex) return t;
        }
        AchievementTab fallback = visible.get(0);
        tabIndex = fallback.getIndex();
        return fallback;
    }

    @Unique
    private void jmCenterCamera(AchievementTab tab, boolean revealAll) {
        if (tab == null || tab.achievementList == null || tab.achievementList.isEmpty()) {
            this.jmCamX = 0.0D;
            this.jmCamY = 0.0D;
            return;
        }
        double sumX = 0.0D, sumY = 0.0D;
        int count = 0;
        for (Object o : tab.achievementList) {
            Achievement<?> a = (Achievement<?>) o;
            if (a == null) continue;
            NodeState st = JourneyAchievementGuiHelper.getNodeState(this.mc.thePlayer, a, revealAll);
            if (st != NodeState.HIDDEN) {
                sumX += a.displayColumn * JM_GRID + 11;
                sumY += a.displayRow * JM_GRID + 11;
                count++;
            }
        }
        if (count == 0) {
            double midC = (tab.minDisplayColumn + tab.maxDisplayColumn) * 0.5D;
            double midR = (tab.minDisplayRow + tab.maxDisplayRow) * 0.5D;
            this.jmCamX = midC * JM_GRID + 11;
            this.jmCamY = midR * JM_GRID + 11;
        } else {
            this.jmCamX = sumX / count;
            this.jmCamY = sumY / count;
        }
        this.jmClampCamera(tab);
    }

    @Unique
    private void jmClampCamera(AchievementTab tab) {
        if (tab == null) return;
        double pad = 80.0D;
        double minX = tab.minDisplayColumn * JM_GRID - pad;
        double maxX = (tab.maxDisplayColumn + 1) * JM_GRID + pad;
        double minY = tab.minDisplayRow * JM_GRID - pad;
        double maxY = (tab.maxDisplayRow + 1) * JM_GRID + pad;
        if (this.jmCamX < minX) this.jmCamX = minX;
        if (this.jmCamX > maxX) this.jmCamX = maxX;
        if (this.jmCamY < minY) this.jmCamY = minY;
        if (this.jmCamY > maxY) this.jmCamY = maxY;
    }

    @Inject(method = "initGui", at = @At("TAIL"))
    private void jmInitGui(CallbackInfo ci) {
        if (com.itlesports.nightmaremode.client.ScaryEvents.isAchievementTrapActive()) {
            com.itlesports.nightmaremode.client.ScaryEvents.enterAchievementSilhouette();
        }
        this.jmUpdateLayout();
        if (!JourneyAchievementGuiHelper.canUseDevReveal()) {
            jmDevRevealAll = false;
        }
        List<AchievementTab> visible = JourneyAchievementGuiHelper.getVisibleTabs(this.mc.thePlayer, jmDevRevealAll);
        AchievementTab active = this.jmResolveActiveTab(visible);
        this.jmLastTabIndex = active == null ? -1 : active.getIndex();
        this.jmEnsureTabInScroll(visible, active);
        this.jmCenterCamera(active, jmDevRevealAll);
    }

    @Unique
    private void jmEnsureTabInScroll(List<AchievementTab> visible, AchievementTab active) {
        if (active == null) return;
        int maxTabs = this.jmMaxVisibleTabs();
        int idx = visible.indexOf(active);
        if (idx < 0) return;
        if (idx < this.jmTabScroll) this.jmTabScroll = idx;
        if (idx >= this.jmTabScroll + maxTabs) this.jmTabScroll = idx - maxTabs + 1;
        int maxScroll = Math.max(0, visible.size() - maxTabs);
        if (this.jmTabScroll > maxScroll) this.jmTabScroll = maxScroll;
        if (this.jmTabScroll < 0) this.jmTabScroll = 0;
    }

    @Inject(method = "keyTyped", at = @At("HEAD"), cancellable = true)
    private void jmKeyTyped(char typedChar, int keyCode, CallbackInfo ci) {
        if (keyCode == Keyboard.KEY_R) {
            List<AchievementTab> visible = JourneyAchievementGuiHelper.getVisibleTabs(this.mc.thePlayer, jmDevRevealAll);
            this.jmCenterCamera(this.jmResolveActiveTab(visible), jmDevRevealAll);
            ci.cancel();
            return;
        }
        if (keyCode == Keyboard.KEY_F8 && JourneyAchievementGuiHelper.canUseDevReveal()) {
            jmDevRevealAll = !jmDevRevealAll;
            List<AchievementTab> visible = JourneyAchievementGuiHelper.getVisibleTabs(this.mc.thePlayer, jmDevRevealAll);
            AchievementTab active = this.jmResolveActiveTab(visible);
            this.jmEnsureTabInScroll(visible, active);
            this.jmCenterCamera(active, jmDevRevealAll);
            ci.cancel();
        }
    }

    @Inject(method = "handleMouseInput", at = @At("HEAD"), cancellable = true)
    private void jmHandleMouseInput(CallbackInfo ci) {
        super.handleMouseInput();
        ci.cancel();
    }

    @Inject(method = "mouseMovedOrUp", at = @At("HEAD"), cancellable = true)
    private void jmMouseMovedOrUp(int mx, int my, int state, CallbackInfo ci) {
        this.jmUpdateLayout();
        List<AchievementTab> visible = JourneyAchievementGuiHelper.getVisibleTabs(this.mc.thePlayer, jmDevRevealAll);
        int maxTabs = this.jmMaxVisibleTabs();

        if (state == 0) {
            // Tab scroll arrows (only when tabs overflow)
            if (visible.size() > maxTabs) {
                int arrowY = this.jmGuiTop - 18;
                int leftX = this.jmGuiLeft - 11;
                int rightX = this.jmGuiLeft + this.jmPaneW + 1;
                if (this.jmTabScroll > 0 && mx >= leftX && mx <= leftX + 10 && my >= arrowY && my <= arrowY + 15) {
                    this.jmTabScroll = Math.max(0, this.jmTabScroll - 1);
                    this.jmDragging = false;
                    ci.cancel();
                    return;
                }
                if (this.jmTabScroll + maxTabs < visible.size() && mx >= rightX && mx <= rightX + 10 && my >= arrowY && my <= arrowY + 15) {
                    this.jmTabScroll = Math.min(visible.size() - maxTabs, this.jmTabScroll + 1);
                    this.jmDragging = false;
                    ci.cancel();
                    return;
                }
            }

            // Tab click
            for (int i = 0; i < visible.size(); i++) {
                int slot = i - this.jmTabScroll;
                if (slot < 0 || slot >= maxTabs) continue;
                int tx = this.jmGuiLeft + slot * JM_TAB_W;
                int ty = this.jmGuiTop - 28;
                if (mx >= tx && mx < tx + JM_TAB_W && my >= ty && my < this.jmGuiTop) {
                    AchievementTab chosen = visible.get(i);
                    tabIndex = chosen.getIndex();
                    this.jmLastTabIndex = tabIndex;
                    this.jmCenterCamera(chosen, jmDevRevealAll);
                    this.jmDragging = false;
                    ci.cancel();
                    return;
                }
            }
        }

        if (!this.jmMovedDuringDrag && this.jmHoveredAch != null) {
            NodeState st = JourneyAchievementGuiHelper.getNodeState(this.mc.thePlayer, this.jmHoveredAch, jmDevRevealAll);
            if (st == NodeState.UNLOCKED && this.jmHoveredAch.theItemStack != null) {
                if (state == 0) {
                    EmiApi.displayRecipes(new EmiStackInteraction(EmiStack.of(this.jmHoveredAch.theItemStack)).getStack());
                } else if (state == 1) {
                    EmiApi.displayUses(new EmiStackInteraction(EmiStack.of(this.jmHoveredAch.theItemStack)).getStack());
                }
            }
        }
        this.jmDragging = false;
        this.jmMovedDuringDrag = false;
        super.mouseMovedOrUp(mx, my, state);
        ci.cancel();
    }

    @Inject(method = "drawScreen", at = @At("HEAD"), cancellable = true)
    private void jmDrawScreen(int mx, int my, float partialTicks, CallbackInfo ci) {
        this.jmUpdateLayout();
        if (!JourneyAchievementGuiHelper.canUseDevReveal()) {
            jmDevRevealAll = false;
        }
        List<AchievementTab> visible = JourneyAchievementGuiHelper.getVisibleTabs(this.mc.thePlayer, jmDevRevealAll);
        AchievementTab tab = this.jmResolveActiveTab(visible);
        if (tab != null && tab.getIndex() != this.jmLastTabIndex) {
            this.jmLastTabIndex = tab.getIndex();
            this.jmEnsureTabInScroll(visible, tab);
            this.jmCenterCamera(tab, jmDevRevealAll);
        }

        // Crisp 1:1 drag panning
        if (Mouse.isButtonDown(0)) {
            boolean inMap = mx >= this.jmMapLeft && mx < this.jmMapLeft + this.jmMapW
                    && my >= this.jmMapTop && my < this.jmMapTop + this.jmMapH;
            if (!this.jmDragging && inMap) {
                this.jmDragging = true;
                this.jmMovedDuringDrag = false;
                this.jmDragLastX = mx;
                this.jmDragLastY = my;
            } else if (this.jmDragging) {
                int dx = mx - this.jmDragLastX;
                int dy = my - this.jmDragLastY;
                if (dx != 0 || dy != 0) {
                    this.jmCamX -= dx;
                    this.jmCamY -= dy;
                    this.jmClampCamera(tab);
                    if (Math.abs(dx) + Math.abs(dy) > 2) this.jmMovedDuringDrag = true;
                    this.jmDragLastX = mx;
                    this.jmDragLastY = my;
                }
            }
        } else {
            this.jmDragging = false;
        }

        this.mouseX = mx;
        this.mouseY = my;

        this.drawDefaultBackground();

        // Inactive tabs behind frame
        this.jmHoveredTab = null;
        this.jmDrawTabs(visible, tab, mx, my, false);

        // Classic Minecraft #C6C6C6 beveled window frame
        this.jmDrawClassicFrame();

        // Active tab on top (seamless with frame)
        this.jmDrawTabs(visible, tab, mx, my, true);

        // Tab scroll arrows only when needed
        if (visible.size() > this.jmMaxVisibleTabs()) {
            this.jmDrawTabArrows(visible.size(), mx, my);
        }

        // Scissored 1:1 map viewport
        this.jmHoveredAch = null;
        if (tab != null) {
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            this.jmApplyScissor(this.jmMapLeft, this.jmMapTop, this.jmMapW, this.jmMapH);

            boolean scaryEyesBg = com.itlesports.nightmaremode.client.ScaryEvents.isAchievementSilhouetteActive();
            if (scaryEyesBg) {
                com.itlesports.nightmaremode.client.ScaryRenderer.renderAchievementEyesBackground(
                        this.mc, this.jmMapLeft, this.jmMapTop, this.jmMapW, this.jmMapH);
            } else {
                this.jmDrawTiledBackground(tab);

                int centerX = this.jmMapLeft + this.jmMapW / 2;
                int centerY = this.jmMapTop + this.jmMapH / 2;
                int camXi = MathHelper.floor_double(this.jmCamX);
                int camYi = MathHelper.floor_double(this.jmCamY);

                GL11.glPushMatrix();
                GL11.glTranslatef((float) (centerX - camXi), (float) (centerY - camYi), 0.0F);

                this.jmDrawConnections(tab);
                this.jmHoveredAch = this.jmDrawNodes(tab, mx, my, centerX - camXi, centerY - camYi);

                GL11.glPopMatrix();
            }

            // Classic subtle inner viewport shadow
            this.drawGradientRect(this.jmMapLeft, this.jmMapTop, this.jmMapLeft + this.jmMapW, this.jmMapTop + 8, 0x55000000, 0x00000000);
            this.drawGradientRect(this.jmMapLeft, this.jmMapTop + this.jmMapH - 8, this.jmMapLeft + this.jmMapW, this.jmMapTop + this.jmMapH, 0x00000000, 0x55000000);

            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        }

        String title = tab == null ? "Achievements" : JourneyAchievementGuiHelper.tabTitle(this.mc.thePlayer, tab);
        this.fontRenderer.drawString(title, this.jmGuiLeft + JM_BORDER, this.jmGuiTop + 6, 0x404040);

        // Tooltips (unclipped & screen-clamped)
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_LIGHTING);
        if (this.jmHoveredAch != null) {
            this.jmDrawNodeTooltip(this.jmHoveredAch, mx, my);
        } else if (this.jmHoveredTab != null) {
            this.jmDrawTabTooltip(this.jmHoveredTab, mx, my);
        }
        GL11.glEnable(GL11.GL_DEPTH_TEST);

        ci.cancel();
    }

    @Unique
    private void jmDrawClassicFrame() {
        int l = this.jmGuiLeft;
        int t = this.jmGuiTop;
        int r = l + this.jmPaneW;
        int b = t + this.jmPaneH;

        // Outer black outline
        drawRect(l - 1, t - 1, r + 1, b + 1, 0xFF000000);
        // Main #C6C6C6 panel face
        drawRect(l, t, r, b, 0xFFC6C6C6);
        // Top & left white bevel highlight
        drawRect(l, t, r - 1, t + 2, 0xFFFFFFFF);
        drawRect(l, t, l + 2, b - 1, 0xFFFFFFFF);
        // Bottom & right dark gray bevel shadow
        drawRect(l + 1, b - 2, r, b, 0xFF555555);
        drawRect(r - 2, t + 1, r, b, 0xFF555555);
        // Corner blend pixels
        drawRect(r - 2, t, r - 1, t + 1, 0xFFC6C6C6);
        drawRect(l, b - 2, l + 1, b - 1, 0xFFC6C6C6);

        // Inner recessed viewport border (top/left dark, bottom/right white)
        int ml = this.jmMapLeft;
        int mt = this.jmMapTop;
        int mr = ml + this.jmMapW;
        int mb = mt + this.jmMapH;
        drawRect(ml - 1, mt - 1, mr + 1, mb + 1, 0xFF373737);
        drawRect(ml, mb, mr + 1, mb + 1, 0xFFFFFFFF);
        drawRect(mr, mt, mr + 1, mb + 1, 0xFFFFFFFF);
        drawRect(ml, mt, mr, mb, 0xFF000000);
    }

    @Unique
    private void jmDrawTabs(List<AchievementTab> visible, AchievementTab active, int mx, int my, boolean onlyActive) {
        int maxTabs = this.jmMaxVisibleTabs();
        RenderItem renderItem = new RenderItem();
        for (int i = 0; i < visible.size(); i++) {
            AchievementTab t = visible.get(i);
            boolean isActive = t == active;
            if (isActive != onlyActive) continue;
            int slot = i - this.jmTabScroll;
            if (slot < 0 || slot >= maxTabs) continue;

            int tx = this.jmGuiLeft + slot * JM_TAB_W;
            int ty = this.jmGuiTop - 28;
            int u = 28;
            if (slot == 0) u = 0;
            else if (slot == maxTabs - 1) u = 140;
            int v = isActive ? 32 : 0;

            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            this.mc.renderEngine.bindTexture(JM_TABS_TEX);
            this.drawTexturedModalRect(tx, ty, u, v, JM_TAB_W, JM_TAB_H);

            Item iconItem = t.getIconItem();
            if (iconItem != null) {
                RenderHelper.enableGUIStandardItemLighting();
                GL11.glEnable(GL12.GL_RESCALE_NORMAL);
                renderItem.zLevel = 100.0F;
                renderItem.renderItemAndEffectIntoGUI(this.fontRenderer, this.mc.renderEngine, new ItemStack(iconItem), tx + 6, ty + 9);
                renderItem.zLevel = 0.0F;
                RenderHelper.disableStandardItemLighting();
                GL11.glDisable(GL11.GL_LIGHTING);
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            }

            if (mx >= tx && mx < tx + JM_TAB_W && my >= ty && my < this.jmGuiTop) {
                this.jmHoveredTab = t;
            }
        }
    }

    @Unique
    private void jmDrawTabArrows(int totalVisible, int mx, int my) {
        int maxTabs = this.jmMaxVisibleTabs();
        int arrowY = this.jmGuiTop - 18;
        int leftX = this.jmGuiLeft - 11;
        int rightX = this.jmGuiLeft + this.jmPaneW + 1;

        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.renderEngine.bindTexture(JM_TRADING_TEX);

        if (this.jmTabScroll > 0) {
            boolean hover = mx >= leftX && mx <= leftX + 10 && my >= arrowY && my <= arrowY + 15;
            this.drawTexturedModalRect(leftX, arrowY, hover ? 189 : 177, 21, 10, 15);
        }
        if (this.jmTabScroll + maxTabs < totalVisible) {
            boolean hover = mx >= rightX && mx <= rightX + 10 && my >= arrowY && my <= arrowY + 15;
            this.drawTexturedModalRect(rightX, arrowY, hover ? 189 : 177, 2, 10, 15);
        }
    }

    @Unique
    private void jmDrawTiledBackground(AchievementTab tab) {
        this.mc.renderEngine.bindTexture(TextureMap.locationBlocksTexture);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        int camXi = MathHelper.floor_double(this.jmCamX);
        int camYi = MathHelper.floor_double(this.jmCamY);
        // The Nether roof and floor follow the same map origin as the nodes.
        if (tab == JourneyAchievementTabs.TAB_NETHER) camYi -= this.jmMapH / 2;
        int offX = camXi & 15;
        int offY = camYi & 15;
        int gxBase = camXi >> 4;
        int gyBase = camYi >> 4;
        for (int ty = -16; ty < this.jmMapH + 16; ty += 16) {
            for (int tx = -16; tx < this.jmMapW + 16; tx += 16) {
                Icon icon = tab.genAchievementIcon(tx / 16, ty / 16, gxBase * 16, gyBase * 16);
                if (icon == null) icon = Block.stone.getIcon(0, 0);
                this.drawTexturedModelRectFromIcon(this.jmMapLeft + tx - offX, this.jmMapTop + ty - offY, icon, 16, 16);
            }
        }
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Unique
    private void jmDrawConnections(AchievementTab tab) {
        boolean blink = (Minecraft.getSystemTime() / 600L & 1L) == 0L;
        int frontierCol = blink ? 0xFF00D000 : 0xFF008800;
        int unlockedCol = 0xFF000000;

        for (Object o : tab.achievementList) {
            Achievement<?> child = (Achievement<?>) o;
            NodeState childSt = JourneyAchievementGuiHelper.getNodeState(this.mc.thePlayer, child, jmDevRevealAll);
            if (childSt == NodeState.HIDDEN || child.parentAchievements == null) continue;

            for (Achievement<?> parent : child.parentAchievements) {
                if (parent == null || parent.tab != tab) continue;
                NodeState parentSt = JourneyAchievementGuiHelper.getNodeState(this.mc.thePlayer, parent, jmDevRevealAll);
                if (parentSt == NodeState.HIDDEN) continue;

                int x1 = child.displayColumn * JM_GRID + 11;
                int y1 = child.displayRow * JM_GRID + 11;
                int x2 = parent.displayColumn * JM_GRID + 11;
                int y2 = parent.displayRow * JM_GRID + 11;

                int lineCol = (childSt == NodeState.UNLOCKED && parentSt == NodeState.UNLOCKED) ? unlockedCol : frontierCol;
                this.drawHorizontalLine(Math.min(x1, x2), Math.max(x1, x2), y1, lineCol);
                this.drawVerticalLine(x2, Math.min(y1, y2), Math.max(y1, y2), lineCol);
            }
        }
    }

    @Unique
    private Achievement<?> jmDrawNodes(AchievementTab tab, int mx, int my, int originX, int originY) {
        RenderItem renderItem = new RenderItem();
        Achievement<?> hovered = null;
        boolean inViewport = mx >= this.jmMapLeft && mx < this.jmMapLeft + this.jmMapW
                && my >= this.jmMapTop && my < this.jmMapTop + this.jmMapH;

        int worldMouseX = mx - originX;
        int worldMouseY = my - originY;

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        for (Object o : tab.achievementList) {
            Achievement<?> ach = (Achievement<?>) o;
            NodeState st = JourneyAchievementGuiHelper.getNodeState(this.mc.thePlayer, ach, jmDevRevealAll);
            if (st == NodeState.HIDDEN) continue;

            int x = ach.displayColumn * JM_GRID;
            int y = ach.displayRow * JM_GRID;

            // Bind BTW frame shape sprite (respecting frameSet / u / v)
            ResourceLocation shapeTex = (ach.frameSet == null || ach.frameSet.isEmpty() || "default".equals(ach.frameSet))
                    ? JM_DEFAULT_SHAPE
                    : new ResourceLocation("btw", String.format("textures/gui/achievement/shape/%s.png", ach.frameSet));
            GL11.glDisable(GL11.GL_LIGHTING);
            if (st == NodeState.UNLOCKED) {
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            } else {
                GL11.glColor4f(0.55F, 0.55F, 0.55F, 1.0F);
            }
            this.mc.renderEngine.bindTexture(shapeTex);
            this.drawTexturedModalRect(x - 2, y - 2, ach.u, ach.v, 26, 26);

            if (st == NodeState.UNLOCKED) {
                if (ach.theItemStack != null && ach.theItemStack.getItem() != null) {
                    GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                    RenderHelper.enableGUIStandardItemLighting();
                    GL11.glEnable(GL12.GL_RESCALE_NORMAL);
                    renderItem.zLevel = 100.0F;
                    renderItem.renderItemAndEffectIntoGUI(this.fontRenderer, this.mc.renderEngine, ach.theItemStack, x + 3, y + 3);
                    renderItem.zLevel = 0.0F;
                    RenderHelper.disableStandardItemLighting();
                    GL11.glDisable(GL11.GL_LIGHTING);
                }
            } else {
                // FRONTIER: draw ONLY the '?' glyph — zero item icon, zero silhouette!
                GL11.glColor4f(0.85F, 0.85F, 0.85F, 1.0F);
                this.mc.renderEngine.bindTexture(JM_SYMBOLS_TEX);
                this.drawTexturedModalRect(x + 3, y + 3, 0, 0, 16, 16);
            }

            if (inViewport && worldMouseX >= x - 2 && worldMouseX <= x + 24 && worldMouseY >= y - 2 && worldMouseY <= y + 24) {
                hovered = ach;
            }
        }
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        return hovered;
    }

    @Unique
    private void jmDrawNodeTooltip(Achievement<?> ach, int mx, int my) {
        NodeState st = JourneyAchievementGuiHelper.getNodeState(this.mc.thePlayer, ach, jmDevRevealAll);
        if (st == NodeState.HIDDEN) return;

        boolean unlocked = st == NodeState.UNLOCKED;
        String title = unlocked ? StatCollector.translateToLocal(ach.getName()) : "???";
        String desc = unlocked ? ach.getDescription() : (ach.getSpecial() ? "Major Milestone" : "Undiscovered");
        int titleCol = unlocked ? (ach.getSpecial() ? 0xFFFFD050 : 0xFFFFFFFF) : 0xFFBBBBBB;

        int wrapW = Math.max(120, Math.min(200, this.fontRenderer.getStringWidth(title) + 12));
        int descH = this.fontRenderer.splitStringWidth(desc, wrapW);
        int extraH = unlocked ? 11 : 0;
        int boxW = wrapW + 10;
        int boxH = 14 + descH + extraH + 6;

        int tx = mx + 12;
        int ty = my - 4;
        if (tx + boxW > this.width - 4) tx = mx - boxW - 8;
        if (tx < 4) tx = 4;
        if (ty + boxH > this.height - 4) ty = this.height - boxH - 4;
        if (ty < 4) ty = 4;

        // Classic neutral dark tooltip (no purple!)
        drawRect(tx - 1, ty - 1, tx + boxW + 1, ty + boxH + 1, 0xF0000000);
        drawRect(tx, ty, tx + boxW, ty + boxH, 0xFF555555);
        drawRect(tx + 1, ty + 1, tx + boxW - 1, ty + boxH - 1, 0xF0141414);

        this.fontRenderer.drawStringWithShadow(title, tx + 5, ty + 4, titleCol);
        this.fontRenderer.drawSplitString(desc, tx + 5, ty + 16, wrapW, unlocked ? 0xFFCCCCCC : 0xFF888888);
        if (unlocked) {
            boolean reallyDone = AchievementHandler.hasUnlocked(this.mc.thePlayer, ach);
            if (reallyDone) {
                this.fontRenderer.drawStringWithShadow(StatCollector.translateToLocal("achievement.taken"), tx + 5, ty + 18 + descH, 0xFF55FF55);
            }
        }
    }

    @Unique
    private void jmDrawTabTooltip(AchievementTab tab, int mx, int my) {
        String name = JourneyAchievementGuiHelper.tabTitle(this.mc.thePlayer, tab);
        int w = this.fontRenderer.getStringWidth(name) + 10;
        int h = 15;
        int tx = mx + 10;
        int ty = my + 10;
        if (tx + w > this.width - 4) tx = this.width - w - 4;
        if (tx < 4) tx = 4;
        if (ty + h > this.height - 4) ty = my - h - 6;
        if (ty < 4) ty = 4;
        drawRect(tx - 1, ty - 1, tx + w + 1, ty + h + 1, 0xF0000000);
        drawRect(tx, ty, tx + w, ty + h, 0xFF555555);
        drawRect(tx + 1, ty + 1, tx + w - 1, ty + h - 1, 0xF0141414);
        this.fontRenderer.drawStringWithShadow(name, tx + 5, ty + 3, 0xFFFFFFFF);
    }

    @Unique
    private void jmApplyScissor(int x, int y, int w, int h) {
        ScaledResolution sr = new ScaledResolution(this.mc.gameSettings, this.mc.displayWidth, this.mc.displayHeight);
        int scale = sr.getScaleFactor();
        GL11.glScissor(x * scale, this.mc.displayHeight - (y + h) * scale, w * scale, h * scale);
    }
}
