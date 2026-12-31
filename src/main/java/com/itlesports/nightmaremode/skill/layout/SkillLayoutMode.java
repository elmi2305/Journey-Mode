package com.itlesports.nightmaremode.skill.layout;

public enum SkillLayoutMode {
    ORGANIC_SPINE("Organic Spine"),
    BRANCHING_TREE("Branching Tree"),
    RADIAL_RINGS("Radial Rings"),
    CLUSTERED_ISLANDS("Clustered Islands"),
    SPIRAL_GALAXY("Spiral Galaxy"),
    CLASSIC("Classic");

    public final String label;

    SkillLayoutMode(String label) {
        this.label = label;
    }

    public SkillLayoutMode next() {
        SkillLayoutMode[] modes = values();
        return modes[(ordinal() + 1) % modes.length];
    }
}
