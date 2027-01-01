package com.itlesports.nightmaremode.skill.gui;

import btw.community.nightmaremode.NightmareMode;
import com.itlesports.nightmaremode.item.NMItems;
import com.itlesports.nightmaremode.skill.SkillBranch;
import com.itlesports.nightmaremode.skill.SkillHandler;
import com.itlesports.nightmaremode.skill.SkillNet;
import com.itlesports.nightmaremode.skill.SkillNode;
import com.itlesports.nightmaremode.skill.SkillRegistry;
import com.itlesports.nightmaremode.skill.item.SkillBookTier;
import com.itlesports.nightmaremode.skill.layout.SkillBookSettings;
import com.itlesports.nightmaremode.skill.layout.SkillBookTheme;
import com.itlesports.nightmaremode.skill.layout.SkillCamera;
import com.itlesports.nightmaremode.skill.layout.SkillLayout;
import com.itlesports.nightmaremode.skill.layout.SkillLayoutEngine;
import com.itlesports.nightmaremode.skill.layout.SkillLayoutMode;
import com.itlesports.nightmaremode.util.JourneyJournals;
import net.minecraft.src.Gui;
import net.minecraft.src.GuiScreen;
import net.minecraft.src.Minecraft;
import net.minecraft.src.RenderHelper;
import net.minecraft.src.RenderItem;
import net.minecraft.src.ScaledResolution;
import emi.shims.java.com.unascribed.retroemi.RetroEMI;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class GuiSkillTree extends GuiSkillBook {
    private static final int BASIC_FOOTER = 14;
    private static final int UPGRADED_FOOTER = 25;
    private static final int HALF_NODE = 11;
    private static final int UNIFIED_TAB = -1;
    private static final int[] BRANCH_COLORS = {0xFF74C9FA, 0xFF8CDF75, 0xFFD091FA, 0xFFFFD269, 0xFFFF827B};
    private int viewWidth, viewHeight;
    private static int lastBranchIndex;
    private static SkillCamera lastCamera;
    private static SkillLayoutMode lastMode;
    private final SkillLayoutEngine layouts = new SkillLayoutEngine();
    private final SkillBookSettings settings = new SkillBookSettings();
    private final SkillCamera camera;
    private List<SkillNode> unifiedNodes;
    private int branchIndex;
    private long lastFrame;
    private boolean editingSearch;
    private Control pressedControl;
    private SkillNode pressedNode;
    private int lastMouseX;
    private int lastMouseY;
    private boolean dragging;
    private boolean movedWhileDragging;
    private SkillBranch hoveredBranch;
    private boolean hoveredUnified;
    private boolean hoveredStats;
    private int hoveredJournal = -1;
    private SkillNode hoveredNode;
    private SkillNode focusedNode;
    private final Map<SkillNode, Long> bursts = new HashMap<>();
    private final boolean[] keysHeldWhenOpened = new boolean[Keyboard.KEYBOARD_SIZE];
    private String searchText = "";
    private int searchResultIndex;
    private final GuiScreen parentScreen;
    private boolean ignoreOpeningMouseRelease;

    public GuiSkillTree() {
        this(SkillBookTier.BASIC);
    }

    public GuiSkillTree(GuiScreen parentScreen, SkillNode node) {
        this(parentScreen, node, SkillBookTier.BASIC);
    }

    public GuiSkillTree(SkillBookTier tier) {
        this(null, null, tier);
    }

    public GuiSkillTree(GuiScreen parentScreen, SkillNode node, SkillBookTier tier) {
        super(tier);
        theme = settings.themeFor(tier);
        this.parentScreen = parentScreen;
        this.ignoreOpeningMouseRelease = parentScreen != null;
        this.branchIndex = lastBranchIndex == UNIFIED_TAB && !hasUnifiedTab() ? 0 : lastBranchIndex;
        boolean restore = lastCamera != null && lastMode == effectiveMode()
                && (lastBranchIndex != UNIFIED_TAB || hasUnifiedTab());
        camera = restore ? lastCamera.snapshot() : new SkillCamera();
        if (!restore && hasActiveMap()) camera.reset(layout());
        if (node != null) {
            this.focusNode(node);
        }
    }

    private boolean hasUnifiedTab() {
        return tier == SkillBookTier.PHASE;
    }

    private boolean isUnifiedTab() {
        return hasUnifiedTab() && branchIndex == UNIFIED_TAB;
    }

    private boolean hasActiveMap() {
        return isUnifiedTab() || getBranch() != null;
    }

    private List<SkillNode> activeNodes() {
        if (isUnifiedTab()) {
            if (unifiedNodes == null) {
                unifiedNodes = new ArrayList<>();
                for (SkillBranch branch : SkillRegistry.getBranches()) {
                    unifiedNodes.addAll(branch.getNodes());
                }
            }
            return unifiedNodes;
        }
        SkillBranch branch = getBranch();
        return branch == null ? List.of() : branch.getNodes();
    }

    private int footerHeight() {
        return tier == SkillBookTier.BASIC ? BASIC_FOOTER : UPGRADED_FOOTER;
    }

    private SkillLayoutMode effectiveMode() {
        return settings.modeFor(tier);
    }

    @Override
    public void initGui() {
        super.initGui();
        viewWidth = Math.min(paneWidth - 2 * VIEW_INSET, journalX() - viewLeft() - 3);
        viewHeight = paneHeight - VIEW_TOP - footerHeight();
        for (int keyCode = 0; keyCode < Keyboard.KEYBOARD_SIZE; keyCode++) {
            this.keysHeldWhenOpened[keyCode] = Keyboard.isKeyDown(keyCode);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.hoveredBranch = null;
        this.hoveredUnified = false;
        this.hoveredStats = false;
        this.hoveredJournal = -1;
        this.hoveredNode = null;
        this.drawDefaultBackground();
        long now = System.nanoTime();
        SkillLayout activeLayout = null;
        if (hasActiveMap()) {
            activeLayout = layout();
            camera.advance(activeLayout, Math.min(0.05, (now - lastFrame) * 1e-9));
            handleDragging(mouseX, mouseY);
        }
        lastFrame = now;
        int left = paneLeft, top = paneTop;
        if (activeLayout != null) {
            drawBookFrame(footerHeight(), camera.x(), camera.y(), activeLayout.minY, activeLayout.maxY);
        } else {
            drawBookFrame(footerHeight());
        }
        this.drawSearchBar(left, top);
        this.drawTabs(left, top, mouseX, mouseY);
        this.drawJournalTabs(top, mouseX, mouseY);
        this.drawMap(left + VIEW_INSET, top + VIEW_TOP, mouseX, mouseY);
        GL11.glDisable(2929);
        GL11.glDisable(2896);
        Control hoveredControl = drawControls(mouseX, mouseY);
        if (hoveredControl == null) {
            if (this.hoveredNode != null) {
                NodeVisualState state = this.getNodeVisualState(this.hoveredNode);
                this.drawNodeTooltip(this.hoveredNode, state, mouseX, mouseY);
            } else if (this.hoveredJournal >= 0) {
                this.drawTooltip(JourneyJournals.title(this.hoveredJournal), mouseX, mouseY);
            } else if (this.hoveredBranch != null) {
                this.drawTooltip(this.hoveredBranch.getName(), mouseX, mouseY);
            } else if (this.hoveredUnified) {
                this.drawTooltip("All Skills", mouseX, mouseY);
            } else if (this.hoveredStats) {
                this.drawTooltip("Statistics", mouseX, mouseY);
            }
        }
        GL11.glEnable(2929);
    }

    private SkillLayout layout() {
        return isUnifiedTab()
                ? layouts.layoutAll(activeNodes(), effectiveMode())
                : layouts.layout(getBranch(), effectiveMode());
    }

    private int viewLeft() { return paneLeft + VIEW_INSET; }
    private int viewTop() { return paneTop + VIEW_TOP; }

    private boolean inView(int x, int y) {
        return x >= viewLeft() && x < viewLeft() + viewWidth && y >= viewTop() && y < viewTop() + viewHeight;
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0 || !hasActiveMap()) return;
        int x = Mouse.getEventX() * width / mc.displayWidth;
        int y = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        if (inView(x, y)) {
            camera.wheel(x - viewLeft() - viewWidth * 0.5, y - viewTop() - viewHeight * 0.5, wheel);
        }
    }

    private void handleDragging(int mouseX, int mouseY) {
        if (!dragging) return;
        int dx = mouseX - lastMouseX;
        int dy = mouseY - lastMouseY;
        if (!movedWhileDragging && Math.abs(dx) + Math.abs(dy) < 2) return;
        camera.pan(layout(), dx, dy);
        movedWhileDragging = true;
        lastMouseX = mouseX;
        lastMouseY = mouseY;
    }

    private int unifiedTabX(int left) {
        return left + 12 + SkillRegistry.getBranches().size() * 30;
    }

    private int statsTabX(int left) {
        return left + 12 + (SkillRegistry.getBranches().size() + (hasUnifiedTab() ? 1 : 0)) * 30;
    }

    private void drawTabs(int left, int top, int mouseX, int mouseY) {
        RenderItem renderItem = new RenderItem();
        for (SkillBranch branch : SkillRegistry.getBranches()) {
            int x = left + 12 + branch.getIndex() * 30;
            int y = top - 7;
            boolean selected = !isUnifiedTab() && branch.getIndex() == this.branchIndex;
            drawTab(x, y, selected, false);
            RenderHelper.enableGUIStandardItemLighting();
            renderItem.renderItemAndEffectIntoGUI(this.fontRenderer, this.mc.renderEngine, branch.getIcon(), x + 5, y + 5);
            RenderHelper.disableStandardItemLighting();
            if (settings.showCrossBranchPips) {
                GL11.glDisable(GL11.GL_DEPTH_TEST);
                drawRect(x + 8, y + 21, x + 18, y + 23, BRANCH_COLORS[branch.getIndex() % BRANCH_COLORS.length]);
                GL11.glEnable(GL11.GL_DEPTH_TEST);
            }
            if (mouseX >= x && mouseX <= x + 26 && mouseY >= y && mouseY <= y + 26) {
                this.hoveredBranch = branch;
            }
        }
        int y = top - 7;
        if (hasUnifiedTab()) {
            int ux = unifiedTabX(left);
            drawTab(ux, y, isUnifiedTab(), false);
            RenderHelper.enableGUIStandardItemLighting();
            renderItem.renderItemAndEffectIntoGUI(this.fontRenderer, this.mc.renderEngine,
                    new net.minecraft.src.ItemStack(NMItems.phaseSteelIngot), ux + 5, y + 5);
            RenderHelper.disableStandardItemLighting();
            if (settings.showCrossBranchPips) {
                GL11.glDisable(GL11.GL_DEPTH_TEST);
                for (int i = 0; i < BRANCH_COLORS.length; i++) {
                    drawRect(ux + 8 + i * 2, y + 21, ux + 10 + i * 2, y + 23, BRANCH_COLORS[i]);
                }
                GL11.glEnable(GL11.GL_DEPTH_TEST);
            }
            this.hoveredUnified = mouseX >= ux && mouseX < ux + 26 && mouseY >= y && mouseY < y + 26;
        }
        int x = statsTabX(left);
        drawTab(x, y, false, false);
        RenderHelper.enableGUIStandardItemLighting();
        renderItem.renderItemAndEffectIntoGUI(this.fontRenderer, this.mc.renderEngine,
                new net.minecraft.src.ItemStack(net.minecraft.src.Item.paper), x + 5, y + 5);
        RenderHelper.disableStandardItemLighting();
        this.hoveredStats = mouseX >= x && mouseX < x + 26 && mouseY >= y && mouseY < y + 26;
    }

    private void drawJournalTabs(int top, int mouseX, int mouseY) {
        RenderItem renderItem = new RenderItem();
        for (int index = 0; index < JourneyJournals.COUNT; ++index) {
            if (!JourneyJournals.isUnlocked(this.mc.thePlayer, index)) continue;
            int x = journalX();
            int y = top + VIEW_TOP + index * 30;
            drawTab(x, y, false, true);
            RenderHelper.enableGUIStandardItemLighting();
            renderItem.renderItemAndEffectIntoGUI(this.fontRenderer, this.mc.renderEngine,
                    new net.minecraft.src.ItemStack(JourneyJournals.item(index)), x + 5, y + 5);
            RenderHelper.disableStandardItemLighting();
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            drawRect(x + 12, y + 16, x + 26, y + 26, 0xCC202020);
            this.fontRenderer.drawStringWithShadow("#" + (index + 1), x + 13, y + 17, 0xFFFFFF);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            if (mouseX >= x && mouseX < x + 26 && mouseY >= y && mouseY < y + 26) this.hoveredJournal = index;
        }
    }

    private void drawMap(int left, int top, int mouseX, int mouseY) {
        if (!hasActiveMap()) return;
        List<SkillNode> nodes = activeNodes();
        SkillLayout layout = layout();
        hoveredNode = getNodeAt(mouseX, mouseY);
        GL11.glPushAttrib(GL11.GL_SCISSOR_BIT | GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_LINE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        applyScissor(left, top, viewWidth, viewHeight);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(left + viewWidth * 0.5, top + viewHeight * 0.5, 0);
            GL11.glScaled(camera.zoom(), camera.zoom(), 1);
            GL11.glTranslated(-camera.x(), -camera.y(), 0);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            if (settings.showGuides && (isUnifiedTab() || effectiveMode() != SkillLayoutMode.CLASSIC) && !layout.guides.isEmpty()) drawGuides(layout);
            drawEdges(nodes, layout);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glColor4f(1, 1, 1, 1);
            drawNodes(nodes, layout);
            drawBursts(layout);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private void drawGuides(SkillLayout layout) {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LINE_BIT);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glLineWidth(1);
        int index = 0;
        for (SkillLayout.Guide guide : layout.guides) {
            int color = theme.guideColor(index++);
            if (guide.closed()) {
                tint(color, 0.055F);
                GL11.glBegin(GL11.GL_TRIANGLE_FAN);
                for (SkillLayout.Point p : guide.path()) GL11.glVertex2d(p.x(), p.y());
                GL11.glEnd();
            }
            tint(color, 0.22F);
            GL11.glBegin(guide.closed() ? GL11.GL_LINE_LOOP : GL11.GL_LINE_STRIP);
            for (SkillLayout.Point p : guide.path()) GL11.glVertex2d(p.x(), p.y());
            GL11.glEnd();
        }
        GL11.glPopAttrib();
    }

    private void drawEdges(List<SkillNode> nodes, SkillLayout layout) {
        boolean classic = !isUnifiedTab() && effectiveMode() == SkillLayoutMode.CLASSIC;
        if (!classic) GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glLineWidth(1.5F);
        GL11.glBegin(GL11.GL_LINES);
        for (SkillNode node : nodes) {
            SkillLayout.Point child = layout.points.get(node);
            if (child == null) continue;
            boolean unlocked = SkillHandler.isUnlocked(mc.thePlayer, node);
            boolean locked = !unlocked && !SkillHandler.hasUnlockedAllParents(mc.thePlayer, node);
            tint(unlocked ? theme.graph.unlockedEdge()
                    : locked ? theme.graph.lockedEdge() : theme.graph.availableEdge(), 1);
            for (SkillNode parent : node.parents) {
                if (parent == null) continue;
                SkillLayout.Point p = layout.points.get(parent);
                if (p == null) continue;
                GL11.glVertex2d(p.x(), p.y());
                if (classic) {
                    GL11.glVertex2d(p.x(), child.y());
                    GL11.glVertex2d(p.x(), child.y());
                }
                GL11.glVertex2d(child.x(), child.y());
            }
        }
        GL11.glEnd();
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
    }

    public void celebrate(SkillNode node) {
        bursts.put(node, Minecraft.getSystemTime());
    }

    private void drawBursts(SkillLayout layout) {
        if (bursts.isEmpty()) return;
        long now = Minecraft.getSystemTime();
        bursts.values().removeIf(start -> now - start >= SkillBurst.DURATION_MS);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        bursts.forEach((node, start) -> {
            SkillLayout.Point point = layout.points.get(node);
            if (point != null) {
                GL11.glPushMatrix();
                GL11.glTranslated(point.x(), point.y(), 0);
                SkillBurst.draw(0, 0, now - start, Gui::drawRect);
                GL11.glPopMatrix();
            }
        });
    }

    private void drawNodes(List<SkillNode> nodes, SkillLayout layout) {
        RenderItem renderItem = new RenderItem();
        double hw = viewWidth * 0.5 / camera.zoom() + 17;
        double hh = viewHeight * 0.5 / camera.zoom() + 17;
        for (SkillNode node : nodes) {
            SkillLayout.Point point = layout.points.get(node);
            if (point == null || Math.abs(point.x() - camera.x()) > hw || Math.abs(point.y() - camera.y()) > hh) continue;
            GL11.glPushMatrix();
            GL11.glTranslated(point.x() - HALF_NODE, point.y() - HALF_NODE, 0);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            NodeVisualState state = getNodeVisualState(node);
            int color = switch (state) {
                case UNLOCKED -> theme.graph.unlocked();
                case READY -> theme.graph.ready();
                case AVAILABLE -> theme.graph.available();
                case PARENT_LOCKED -> theme.graph.locked();
            };
            if (isSearchMatch(node)) drawRect(-4, -4, 26, 26, theme.controls.search());
            if (node == focusedNode) drawRect(-6, -6, 28, 28, theme.graph.focus());
            drawRect(-2, -2, 24, 24, color);
            drawRect(0, 0, 22, 22, state == NodeVisualState.PARENT_LOCKED ? 0xFF080808 : theme.graph.fill());
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            RenderHelper.enableGUIStandardItemLighting();
            renderItem.renderItemAndEffectIntoGUI(fontRenderer, mc.renderEngine, node.icon, 3, 3);
            RenderHelper.disableStandardItemLighting();
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            if (state == NodeVisualState.PARENT_LOCKED) {
                drawRect(0, 0, 22, 22, 0xA8000000);
                drawParentLockBadge(0, 0);
            }
            if (settings.showCrossBranchPips) {
                if (isUnifiedTab()) drawBranchPip(node);
                else drawPips(node);
            }
            GL11.glPopMatrix();
        }
    }

    private void drawBranchPip(SkillNode node) {
        if (node.branch == null) return;
        int index = node.branch.getIndex();
        drawRect(-1, -3, 4, 2, 0xFF141414);
        drawRect(0, -2, 3, 1, BRANCH_COLORS[index % BRANCH_COLORS.length]);
    }

    private void drawPips(SkillNode node) {
        int seen = 0, x = 0;
        for (SkillNode parent : node.parents) {
            if (parent == null || parent.branch == null || parent.branch == node.branch) continue;
            int index = parent.branch.getIndex();
            if ((seen & (1 << index)) != 0) continue;
            seen |= 1 << index;
            drawRect(x - 1, -3, x + 4, 2, 0xFF141414);
            drawRect(x, -2, x + 3, 1, BRANCH_COLORS[index % BRANCH_COLORS.length]);
            x += 5;
        }
    }

    private void drawNodeTooltip(SkillNode node, NodeVisualState state, int mouseX, int mouseY) {
        String status = switch (state) {
            case UNLOCKED -> "Unlocked";
            case READY -> "Click to unlock";
            case AVAILABLE -> null;
            case PARENT_LOCKED -> "Unlock parent skills first";
        };
        String reward = (state == NodeVisualState.UNLOCKED || NightmareMode.alwaysShowRewards) ? node.reward.getText() : "?";
        String body = (status == null ? "" : (status + "\n")) + (state != NodeVisualState.PARENT_LOCKED ? (node.requirementText + "\n" + "Reward: " + reward) : "");
        if (com.itlesports.nightmaremode.integration.emi.SkillRecipeBrowser.hasRecipes(node)) {
            body += "\nRight-click: view unlocked recipes";
        }
        String parents = this.getMissingParentNames(node);
        if (!parents.isEmpty()) {
            body += (body.isEmpty() || body.endsWith("\n") ? "" : "\n") + parents;
        }
        int width = Math.min(this.width - 12, Math.max(166, this.fontRenderer.getStringWidth(node.name)));
        int height = 24 + this.fontRenderer.splitStringWidth(body, width);
        int x = tooltipX(mouseX, width);
        int y = Math.max(5, Math.min(mouseY - 4, this.height - height - 5));
        this.drawGradientRect(x - 3, y - 3, x + width + 3, y + height + 3, 0xE0000000, 0xE0000000);
        int titleColor = switch (state) {
            case UNLOCKED -> 0x70FF83;
            case READY -> 0xFFE07A;
            case AVAILABLE -> 0x9FC5E8;
            case PARENT_LOCKED -> 0x777777;
        };
        this.fontRenderer.drawStringWithShadow(node.name, x, y, titleColor);
        this.fontRenderer.drawSplitString(body, x, y + 14, width, 0xD0D0D0);
    }

    private NodeVisualState getNodeVisualState(SkillNode node) {
        if (SkillHandler.isUnlocked(this.mc.thePlayer, node)) {
            return NodeVisualState.UNLOCKED;
        }
        if (!SkillHandler.hasUnlockedAllParents(this.mc.thePlayer, node)) {
            return NodeVisualState.PARENT_LOCKED;
        }
        return SkillHandler.isEligible(this.mc.thePlayer, node) ? NodeVisualState.READY : NodeVisualState.AVAILABLE;
    }

    private String getMissingParentNames(SkillNode node) {
        StringBuilder names = new StringBuilder();
        for (SkillNode parent : node.parents) {
            if (parent == null || SkillHandler.isUnlocked(this.mc.thePlayer, parent)) {
                continue;
            }
            if (names.length() > 0) {
                names.append("\n");
            }
            names.append("- ").append(parent.name);
        }
        return names.toString();
    }

    private void drawParentLockBadge(int x, int y) {
        int color = 0xFF777777;
        drawRect(x + 16, y + 7, x + 20, y + 8, color);
        drawRect(x + 15, y + 8, x + 16, y + 11, color);
        drawRect(x + 20, y + 8, x + 21, y + 11, color);
        drawRect(x + 15, y + 10, x + 21, y + 16, color);
        drawRect(x + 17, y + 12, x + 19, y + 15, 0xFF202020);
    }

    private int tooltipX(int mouseX, int width) {
        return mouseX + width + 17 <= this.width ? mouseX + 12 : Math.max(5, mouseX - width - 12);
    }

    private void drawTooltip(String text, int mouseX, int mouseY) {
        int width = fontRenderer.getStringWidth(text);
        int x = tooltipX(mouseX, width);
        int y = Math.max(5, Math.min(mouseY - 4, height - 18));
        this.drawGradientRect(x - 3, y - 3, x + width + 3, y + 12, 0xE0000000, 0xE0000000);
        this.fontRenderer.drawStringWithShadow(text, x, y, 0xFFFFFF);
    }

    private enum Control {
        LAYOUT("Switch Layout", 86),
        THEME("Switch Theme", 86);

        final String text;
        final int width;

        Control(String text, int width) {
            this.text = text;
            this.width = width;
        }
    }

    private boolean hasUpgradedControls() {
        return tier != SkillBookTier.BASIC;
    }

    private int controlGap() {
        return 6;
    }

    private int controlTop() {
        return viewTop() + viewHeight + 4;
    }

    private int controlWidth(Control control) {
        return hasUpgradedControls() ? control.width : 0;
    }

    private int controlX(Control control) {
        int totalWidth = Control.LAYOUT.width + controlGap() + Control.THEME.width;
        int startX = viewLeft() + (viewWidth - totalWidth) / 2;
        return control == Control.LAYOUT ? startX : startX + Control.LAYOUT.width + controlGap();
    }

    private Control controlAt(int x, int y) {
        if (!hasUpgradedControls()) return null;
        int top = controlTop();
        if (y < top || y >= top + 15) return null;
        for (Control control : Control.values()) {
            int left = controlX(control);
            if (x >= left && x < left + controlWidth(control)) return control;
        }
        return null;
    }

    private Control drawControls(int mouseX, int mouseY) {
        if (!hasUpgradedControls()) return null;
        Control hovered = controlAt(mouseX, mouseY);
        int y = controlTop();
        for (Control control : Control.values()) {
            int size = controlWidth(control);
            if (size == 0) continue;
            int x = controlX(control);
            boolean isHovered = hovered == control;
            if (theme.classicFrame) {
                int fill = isHovered ? 0xFFB0B0B0 : 0xFF9C9C9C;
                int topBevel = isHovered ? 0xFFEAEAEA : 0xFFD4D4D4;
                int botBevel = isHovered ? 0xFF666666 : 0xFF565656;
                drawRect(x, y, x + size, y + 15, 0xFF2B2B2B);
                drawRect(x + 1, y + 1, x + size - 1, y + 14, fill);
                drawRect(x + 1, y + 1, x + size - 1, y + 2, topBevel);
                drawRect(x + 1, y + 1, x + 2, y + 14, topBevel);
                drawRect(x + 1, y + 13, x + size - 1, y + 14, botBevel);
                drawRect(x + size - 2, y + 1, x + size - 1, y + 14, botBevel);
                drawCenteredString(fontRenderer, control.text, x + size / 2, y + 4, isHovered ? 0xFFFFA0 : 0xFFFFFF);
            } else {
                int border = isHovered ? theme.frame.highlight() : theme.frame.rim();
                int fill = isHovered ? theme.controls.active() : theme.frame.surface();
                drawRect(x, y + 1, x + size, y + 14, border);
                drawRect(x + 1, y, x + size - 1, y + 15, border);
                drawRect(x + 1, y + 1, x + size - 1, y + 14, fill);
                drawCenteredString(fontRenderer, control.text, x + size / 2, y + 4,
                        isHovered ? theme.controls.activeText() : theme.controls.text());
            }
        }
        return hovered;
    }

    private void activate(Control control) {
        if (!hasUpgradedControls()) return;
        switch (control) {
            case LAYOUT -> {
                settings.mode = settings.mode.next();
                if (hasActiveMap()) {
                    if (focusedNode != null && (isUnifiedTab() || focusedNode.branch == getBranch())) focusNode(focusedNode);
                    else camera.focus(layout().start);
                }
            }
            case THEME -> theme = settings.cycleTheme(tier);
        }
        settings.save();
    }

    private void resetCamera() {
        focusedNode = null;
        if (hasActiveMap()) camera.reset(layout());
    }

    private int searchLeft(int left) {
        return statsTabX(left) + 30 + 6;
    }

    private void drawSearchBar(int left, int top) {
        int x = searchLeft(left);
        int y = top + 3;
        int width = left + paneWidth - VIEW_INSET - x;
        drawRect(x, y, x + width, y + 15, editingSearch ? theme.controls.search() : theme.frame.rim());
        drawRect(x + 1, y + 1, x + width - 1, y + 14, theme.controls.input());
        String text = searchText.isEmpty() && !editingSearch ? "Search..." : searchText + (editingSearch ? "_" : "");
        fontRenderer.drawStringWithShadow(fontRenderer.trimStringToWidth(text, width - 6), x + 3, y + 4, theme.controls.text());
    }

    private boolean isSearchMatch(SkillNode node) {
        if (this.searchText.isEmpty()) {
            return false;
        }
        String query = this.searchText.toLowerCase(Locale.ROOT);
        return node.name.toLowerCase(Locale.ROOT).contains(query)
                || node.requirementText.toLowerCase(Locale.ROOT).contains(query);
    }

    private void focusNextSearchResult() {
        int matchCount = 0;
        for (SkillBranch branch : SkillRegistry.getBranches()) {
            for (SkillNode node : branch.getNodes()) {
                if (!this.isSearchMatch(node)) {
                    continue;
                }
                if (matchCount == this.searchResultIndex) {
                    this.focusNode(node);
                    this.searchResultIndex = (this.searchResultIndex + 1) % this.getSearchResultCount();
                    return;
                }
                matchCount++;
            }
        }
    }

    private int getSearchResultCount() {
        int count = 0;
        for (SkillBranch branch : SkillRegistry.getBranches()) {
            for (SkillNode node : branch.getNodes()) {
                if (this.isSearchMatch(node)) {
                    count++;
                }
            }
        }
        return count;
    }

    @Override
    public void handleKeyboardInput() {
        int keyCode = Keyboard.getEventKey();
        char character = Keyboard.getEventCharacter();
        boolean keyPressed = Keyboard.getEventKeyState();

        if (!keyPressed) {
            if (keyCode >= 0 && keyCode < this.keysHeldWhenOpened.length) {
                this.keysHeldWhenOpened[keyCode] = false;
            }
            return;
        }
        if (keyCode >= 0 && keyCode < this.keysHeldWhenOpened.length && this.keysHeldWhenOpened[keyCode]) {
            return;
        }
        if (keyCode == Keyboard.KEY_F11) {
            this.mc.toggleFullscreen();
            return;
        }
        RetroEMI.handleKeyboardInput();
        this.keyTyped(character, keyCode);
    }

    @Override
    protected void keyTyped(char character, int keyCode) {
        if (keyCode == Keyboard.KEY_R && !editingSearch) {
            resetCamera();
            return;
        }
        if (keyCode == Keyboard.KEY_ESCAPE && editingSearch) {
            editingSearch = false;
            return;
        }
        if (keyCode == Keyboard.KEY_ESCAPE && this.parentScreen != null) {
            this.mc.displayGuiScreen(this.parentScreen);
            return;
        }
        if (keyCode == Keyboard.KEY_BACK) {
            if (!this.searchText.isEmpty()) {
                this.searchText = Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL)
                        ? "" : this.searchText.substring(0, this.searchText.length() - 1);
                this.searchResultIndex = 0;
            }
            return;
        }
        if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
            editingSearch = false;
            if (!this.searchText.isEmpty()) {
                this.focusNextSearchResult();
            }
            return;
        }
        if (character >= ' ' && character <= '~') {
            if (this.searchText.length() < 15) {
                editingSearch = true;
                this.searchText += character;
                this.searchResultIndex = 0;
            }
            return;
        }
        super.keyTyped(character, keyCode);
    }

    @Override
    public void onGuiClosed() {
        lastBranchIndex = this.branchIndex;
        lastCamera = camera.snapshot();
        lastMode = effectiveMode();
        dragging = false;
        editingSearch = false;
        this.searchText = "";
        this.searchResultIndex = 0;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button == 1) {
            SkillNode clicked = this.getNodeAt(mouseX, mouseY);
            if (clicked != null) {
                com.itlesports.nightmaremode.integration.emi.SkillRecipeBrowser.open(clicked);
                return;
            }
        }
        if (button == 0) {
            this.ignoreOpeningMouseRelease = false;
            int left = paneLeft, top = paneTop;
            editingSearch = mouseX >= searchLeft(left) && mouseX < left + paneWidth - VIEW_INSET
                    && mouseY >= top + 3 && mouseY < top + 18;
            pressedControl = controlAt(mouseX, mouseY);
            dragging = inView(mouseX, mouseY) && hasActiveMap();
            movedWhileDragging = false;
            pressedNode = getNodeAt(mouseX, mouseY);
            lastMouseX = mouseX;
            lastMouseY = mouseY;
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void mouseMovedOrUp(int mouseX, int mouseY, int state) {
        if (state == 0) {
            if (this.ignoreOpeningMouseRelease) {
                this.ignoreOpeningMouseRelease = false;
                this.dragging = false;
                return;
            }
            int left = paneLeft;
            int top = paneTop;
            if (pressedControl != null) {
                Control pressed = pressedControl;
                pressedControl = null;
                if (pressed == controlAt(mouseX, mouseY)) activate(pressed);
                return;
            }
            if (dragging) {
                handleDragging(mouseX, mouseY);
                dragging = false;
                SkillNode clicked = getNodeAt(mouseX, mouseY);
                if (movedWhileDragging || clicked == null || clicked != pressedNode) return;
                if (getNodeVisualState(clicked) == NodeVisualState.PARENT_LOCKED) {
                    focusFirstLockedParent(clicked);
                } else if (!SkillHandler.isUnlocked(mc.thePlayer, clicked)) {
                    SkillNet.sendUnlockRequest(clicked.id.toString());
                }
                return;
            }
            if (hasUnifiedTab()) {
                int ux = unifiedTabX(left);
                if (mouseX >= ux && mouseX < ux + 26 && mouseY >= top - 7 && mouseY < top + 19) {
                    selectUnified();
                    return;
                }
            }
            int statsX = statsTabX(left);
            if (mouseX >= statsX && mouseX < statsX + 26
                    && mouseY >= top - 7 && mouseY < top + 19) {
                this.mc.displayGuiScreen(new GuiSkillStats(this));
                return;
            }
            for (int index = 0; index < JourneyJournals.COUNT; ++index) {
                int x = journalX();
                int y = top + VIEW_TOP + index * 30;
                if (JourneyJournals.isUnlocked(this.mc.thePlayer, index)
                        && mouseX >= x && mouseX < x + 26 && mouseY >= y && mouseY < y + 26) {
                    this.mc.displayGuiScreen(new GuiJourneyJournal(this.mc.thePlayer, index, this));
                    return;
                }
            }
            for (SkillBranch branch : SkillRegistry.getBranches()) {
                int x = left + 12 + branch.getIndex() * 30;
                int y = top - 7;
                if (mouseX >= x && mouseX <= x + 26 && mouseY >= y && mouseY <= y + 26) {
                    selectBranch(branch.getIndex());
                    return;
                }
            }
        }
        super.mouseMovedOrUp(mouseX, mouseY, state);
    }

    void selectBranch(int index) {
        branchIndex = index;
        focusedNode = null;
        if (hasActiveMap()) camera.focus(layout().start);
    }

    void selectUnified() {
        if (!hasUnifiedTab()) return;
        branchIndex = UNIFIED_TAB;
        focusedNode = null;
        camera.reset(layout());
    }

    private SkillNode getNodeAt(int mouseX, int mouseY) {
        if (!hasActiveMap() || !inView(mouseX, mouseY)) return null;
        double x = camera.worldX(mouseX - viewLeft() - viewWidth * 0.5);
        double y = camera.worldY(mouseY - viewTop() - viewHeight * 0.5);
        SkillLayout layout = layout();
        List<SkillNode> nodes = activeNodes();
        // Reverse draw order also selects the visible node at duplicate Classic positions.
        for (int i = nodes.size() - 1; i >= 0; i--) {
            SkillNode node = nodes.get(i);
            SkillLayout.Point p = layout.points.get(node);
            if (p != null && Math.abs(x - p.x()) <= HALF_NODE && Math.abs(y - p.y()) <= HALF_NODE) return node;
        }
        return null;
    }

    private void focusFirstLockedParent(SkillNode node) {
        for (SkillNode parent : node.parents) {
            if (parent != null && !SkillHandler.isUnlocked(this.mc.thePlayer, parent)) {
                this.focusNode(parent);
                return;
            }
        }
    }

    private void focusNode(SkillNode node) {
        this.focusedNode = node;
        if (!isUnifiedTab() && node.branch != null) {
            this.branchIndex = node.branch.getIndex();
        }
        SkillLayout.Point target = layout().points.get(node);
        if (target != null) camera.focus(target);
    }

    private SkillBranch getBranch() {
        if (SkillRegistry.getBranches().isEmpty()) {
            return null;
        }
        return SkillRegistry.getBranches().get(Math.max(0, Math.min(this.branchIndex, SkillRegistry.getBranches().size() - 1)));
    }

    private void applyScissor(int x, int y, int width, int height) {
        ScaledResolution sr = new ScaledResolution(this.mc.gameSettings, this.mc.displayWidth, this.mc.displayHeight);
        int scale = sr.getScaleFactor();
        GL11.glScissor(x * scale, this.mc.displayHeight - (y + height) * scale, width * scale, height * scale);
    }

    private enum NodeVisualState {
        UNLOCKED,
        READY,
        AVAILABLE,
        PARENT_LOCKED
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
