package com.itlesports.nightmaremode.skill.layout;

import com.itlesports.nightmaremode.skill.item.SkillBookTier;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class SkillBookSettings {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("nightmare-skillbook.properties");
    public SkillLayoutMode mode = SkillLayoutMode.CLUSTERED_ISLANDS;
    public boolean showGuides = true;
    public boolean showCrossBranchPips = true;

    private SkillBookTheme preferredTheme;

    public SkillLayoutMode modeFor(SkillBookTier tier) {
        return tier == SkillBookTier.BASIC ? SkillLayoutMode.CLUSTERED_ISLANDS : mode;
    }

    public SkillBookTheme themeFor(SkillBookTier tier) {
        return preferredTheme != null && preferredTheme.unlockedBy(tier)
                ? preferredTheme : SkillBookTheme.signature(tier);
    }

    public SkillBookTheme cycleTheme(SkillBookTier tier) {
        preferredTheme = themeFor(tier).next(tier);
        return preferredTheme;
    }

    public SkillBookSettings() {
        if (!Files.exists(FILE)) return;
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(FILE)) {
            properties.load(reader);
            showGuides = !"false".equalsIgnoreCase(properties.getProperty("showGuides",
                    properties.getProperty("showEraBands")));
            showCrossBranchPips = !"false".equalsIgnoreCase(properties.getProperty("showCrossBranchPips"));
            String savedMode = properties.getProperty("layoutMode");
            if (savedMode != null) {
                try {
                    mode = SkillLayoutMode.valueOf(savedMode);
                } catch (IllegalArgumentException ignored) {
                    mode = SkillLayoutMode.CLUSTERED_ISLANDS;
                }
            }
            String theme = properties.getProperty("theme");
            if (theme != null) {
                try {
                    preferredTheme = SkillBookTheme.valueOf(theme);
                } catch (IllegalArgumentException ignored) {
                    preferredTheme = null;
                }
            }
        } catch (IOException exception) {
            System.err.println("Could not load Skill Book settings: " + exception.getMessage());
        }
    }

    public void save() {
        Properties properties = new Properties();
        properties.setProperty("layoutMode", mode.name());
        if (preferredTheme != null) properties.setProperty("theme", preferredTheme.name());
        properties.setProperty("showGuides", Boolean.toString(showGuides));
        properties.setProperty("showCrossBranchPips", Boolean.toString(showCrossBranchPips));
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                properties.store(writer, "Journey Mode Skill Book");
            }
        } catch (IOException exception) {
            System.err.println("Could not save Skill Book settings: " + exception.getMessage());
        }
    }
}
