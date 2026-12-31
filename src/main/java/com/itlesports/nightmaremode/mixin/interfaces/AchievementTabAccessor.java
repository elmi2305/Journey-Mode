package com.itlesports.nightmaremode.mixin.interfaces;

import api.achievement.AchievementTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = AchievementTab.class, remap = false)
public interface AchievementTabAccessor {
    @Accessor("index")
    void setIndex(int index);

    @Accessor("name")
    void setName(String name);
}
