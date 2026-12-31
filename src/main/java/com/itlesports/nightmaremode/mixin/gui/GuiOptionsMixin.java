package com.itlesports.nightmaremode.mixin.gui;

import com.itlesports.nightmaremode.skill.gui.GuiSkillBookOptions;
import com.itlesports.nightmaremode.world.BalanceProfile;
import net.minecraft.src.EnumOptions;
import net.minecraft.src.GuiButton;
import net.minecraft.src.GuiOptions;
import net.minecraft.src.GuiScreen;
import net.minecraft.src.GuiSmallButton;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(GuiOptions.class)
public abstract class GuiOptionsMixin extends GuiScreen {
    @Unique
    private static final int NM_SKILL_BOOK_OPTIONS_ID = 340;

    @Inject(method = "initGui", at = @At(value = "FIELD", target = "Lnet/minecraft/src/GuiSmallButton;displayString:Ljava/lang/String;", shift = At.Shift.AFTER, opcode = Opcodes.PUTFIELD), locals = LocalCapture.CAPTURE_FAILHARD)
    private void manageIngameDifficultyDisplay(CallbackInfo ci, int var1, EnumOptions[] var2, int var3, int var4, EnumOptions var5, GuiSmallButton var6) {
        var6.displayString = "Combat: " + BalanceProfile.name(BalanceProfile.combat(BalanceProfile.active()));
        var6.enabled = false;
    }

    @SuppressWarnings("unchecked")
    @Inject(method = "initGui", at = @At("TAIL"))
    private void nightmareMode$addSkillBookOptionsButton(CallbackInfo ci) {
        this.buttonList.add(new GuiButton(
                NM_SKILL_BOOK_OPTIONS_ID,
                this.width / 2 + 5,
                this.height / 6 - 12 + 72,
                150,
                20,
                "Skill Book..."
        ));
    }

    @Inject(method = "actionPerformed", at = @At("TAIL"))
    private void nightmareMode$openSkillBookOptions(GuiButton button, CallbackInfo ci) {
        if (button != null && button.enabled && button.id == NM_SKILL_BOOK_OPTIONS_ID) {
            this.mc.gameSettings.saveOptions();
            this.mc.displayGuiScreen(new GuiSkillBookOptions(this));
        }
    }
}
