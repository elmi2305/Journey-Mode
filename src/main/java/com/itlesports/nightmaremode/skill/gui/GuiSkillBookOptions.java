package com.itlesports.nightmaremode.skill.gui;

import com.itlesports.nightmaremode.skill.layout.SkillBookSettings;
import net.minecraft.src.GuiButton;
import net.minecraft.src.GuiScreen;
import net.minecraft.src.I18n;
import org.lwjgl.input.Keyboard;

public class GuiSkillBookOptions extends GuiScreen {
    private static final int BUTTON_GUIDES = 1;
    private static final int BUTTON_PIPS = 2;
    private static final int BUTTON_DONE = 200;

    private final GuiScreen parentScreen;
    private final SkillBookSettings settings;
    private GuiButton guidesButton;
    private GuiButton pipsButton;

    public GuiSkillBookOptions(GuiScreen parentScreen) {
        this.parentScreen = parentScreen;
        this.settings = new SkillBookSettings();
    }

    @Override
    public void initGui() {
        this.buttonList.clear();
        int centerX = this.width / 2 - 100;
        int topY = this.height / 6 + 36;
        this.guidesButton = new GuiButton(BUTTON_GUIDES, centerX, topY, 200, 20, guidesLabel());
        this.pipsButton = new GuiButton(BUTTON_PIPS, centerX, topY + 28, 200, 20, pipsLabel());
        this.buttonList.add(this.guidesButton);
        this.buttonList.add(this.pipsButton);
        this.buttonList.add(new GuiButton(BUTTON_DONE, centerX, this.height / 6 + 168, 200, 20, I18n.getString("gui.done")));
    }

    private String guidesLabel() {
        return "Guides: " + (settings.showGuides ? "ON" : "OFF");
    }

    private String pipsLabel() {
        return "Cross-Branch Pips: " + (settings.showCrossBranchPips ? "ON" : "OFF");
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (!button.enabled) return;
        if (button.id == BUTTON_GUIDES) {
            settings.showGuides = !settings.showGuides;
            settings.save();
            this.guidesButton.displayString = guidesLabel();
        } else if (button.id == BUTTON_PIPS) {
            settings.showCrossBranchPips = !settings.showCrossBranchPips;
            settings.save();
            this.pipsButton.displayString = pipsLabel();
        } else if (button.id == BUTTON_DONE) {
            this.mc.displayGuiScreen(this.parentScreen);
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            this.mc.displayGuiScreen(this.parentScreen);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        this.drawCenteredString(this.fontRenderer, "Skill Book Settings", this.width / 2, 15, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
