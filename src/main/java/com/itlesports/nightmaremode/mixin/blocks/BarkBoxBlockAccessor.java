package com.itlesports.nightmaremode.mixin.blocks;

import btw.block.blocks.BarkBoxBlock;
import net.minecraft.src.Icon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BarkBoxBlock.class)
public interface BarkBoxBlockAccessor {
    @Accessor("iconBaseOpenTop")
    void nm$setIconBaseOpenTop(Icon icon);
}
