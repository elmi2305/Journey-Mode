package com.itlesports.nightmaremode.skill.item;

public enum SkillBookTier {
    BASIC(0, "Compact", 320, 220),
    MASTERY(1, "Large", 396, 256),
    DEADZONE(2, "Expanded", 468, 296),
    PHASE(3, "Near fullscreen", 1600, 1000);

    public final int level;
    public final String size;
    public final int maxWidth;
    public final int maxHeight;

    SkillBookTier(int level, String size, int maxWidth, int maxHeight) {
        this.level = level;
        this.size = size;
        this.maxWidth = maxWidth;
        this.maxHeight = maxHeight;
    }
}
