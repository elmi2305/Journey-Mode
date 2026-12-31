package com.itlesports.nightmaremode.achievements;

import api.achievement.AchievementTab;
import api.achievement.AchievementTabList;
import btw.achievement.BTWAchievements;
import com.itlesports.nightmaremode.world.JourneyProfile;
import net.minecraft.src.Achievement;
import net.minecraft.src.AchievementList;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.List;

/**
 * Headless post-edit achievement layout verifier and visual report generator.
 * Runs after all achievement initializers and manipulations have completed.
 * Returns true iff zero hard errors were detected.
 */
public final class AchievementLayoutAudit {
    private static final int MAX_EDGE_MANHATTAN = 14;
    private static final int CELL_W = 104;
    private static final int CELL_H = 68;
    private static final int PAD_X = 64;
    private static final int PAD_TOP = 80;
    private static final int PAD_BOTTOM = 42;

    private AchievementLayoutAudit() {}

    public static boolean runDefault() {
        File repoRoot = new File(System.getProperty("jm.repoRoot", "."));
        File outDir = new File(repoRoot, "build/achievement-audit");
        boolean strict = Boolean.getBoolean("jm.verifyAchievements.strict");
        return run(outDir, strict);
    }

    public static boolean run(File outDir, boolean strict) {
        if (!outDir.exists() && !outDir.mkdirs()) {
            System.err.println("[AchievementAudit] ERROR: could not create output dir " + outDir.getAbsolutePath());
            return false;
        }
        Map<String, String> lang = loadMergedLang();
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        List<AchievementTab> tabs = AchievementTabList.tabList;
        if (tabs == null || tabs.isEmpty()) {
            errors.add("AchievementTabList.tabList is empty.");
        }

        Set<Achievement<?>> activeAll = new LinkedHashSet<>();
        Map<String, Achievement<?>> idToAch = new LinkedHashMap<>();
        Map<Achievement<?>, AchievementTab> achToTab = new IdentityHashMap<>();
        Map<AchievementTab, List<Edge>> tabEdges = new IdentityHashMap<>();
        Map<AchievementTab, List<EdgeCollision>> tabLineCollisions = new IdentityHashMap<>();
        Map<AchievementTab, List<EdgeCrossing>> tabCrossings = new IdentityHashMap<>();

        // 1. Validate tabs & collect active achievements
        for (int i = 0; i < tabs.size(); i++) {
            AchievementTab tab = tabs.get(i);
            if (tab == null) {
                errors.add("Tab index " + i + " is null.");
                continue;
            }
            if (tab.getIndex() != i) {
                errors.add("Tab '" + tab.getName() + "' has index=" + tab.getIndex() + " but is at tabList position " + i + ".");
            }
            if (tab.getIconItem() == null) {
                errors.add("Tab '" + tab.getName() + "' has null icon item (iconID=" + tab.getIconItemID() + ").");
            }
            String tabLabel = lang.get(tab.getName());
            if (tabLabel == null || tabLabel.trim().isEmpty()) {
                errors.add("Tab '" + tab.getName() + "' is missing or empty in en_US.lang.");
            }
            if (tab.achievementList == null || tab.achievementList.isEmpty()) {
                errors.add("Tab '" + tab.getName() + "' has zero achievements.");
                continue;
            }

            Map<Long, Achievement<?>> occ = new HashMap<>();
            int minC = Integer.MAX_VALUE, maxC = Integer.MIN_VALUE;
            int minR = Integer.MAX_VALUE, maxR = Integer.MIN_VALUE;

            for (Object raw : tab.achievementList) {
                Achievement<?> ach = (Achievement<?>) raw;
                if (ach == null) {
                    errors.add("Tab '" + tab.getName() + "' contains a null Achievement entry.");
                    continue;
                }
                if (ach.tab != tab) {
                    errors.add("Achievement '" + key(ach) + "' is listed in tab '" + tab.getName() + "' but ach.tab is " + (ach.tab == null ? "null" : "'" + ach.tab.getName() + "'") + ".");
                }
                if (activeAll.contains(ach)) {
                    errors.add("Achievement '" + key(ach) + "' is registered more than once (duplicate or multi-tab).");
                    continue;
                }
                activeAll.add(ach);
                achToTab.put(ach, tab);

                String idStr = ach.id == null ? null : ach.id.toString();
                if (idStr == null || idStr.trim().isEmpty()) {
                    errors.add("Achievement with null/empty id in tab '" + tab.getName() + "'.");
                } else if (idToAch.containsKey(idStr)) {
                    errors.add("Duplicate achievement id '" + idStr + "' in tabs '" + achToTab.get(idToAch.get(idStr)).getName() + "' and '" + tab.getName() + "'.");
                } else {
                    idToAch.put(idStr, ach);
                }

                // Coords overlap
                long pk = pack(ach.displayColumn, ach.displayRow);
                Achievement<?> prev = occ.putIfAbsent(pk, ach);
                if (prev != null) {
                    errors.add("OVERLAP in tab '" + tab.getName() + "' at (" + ach.displayColumn + "," + ach.displayRow + "): '" + key(prev) + "' and '" + key(ach) + "'.");
                }

                minC = Math.min(minC, ach.displayColumn);
                maxC = Math.max(maxC, ach.displayColumn);
                minR = Math.min(minR, ach.displayRow);
                maxR = Math.max(maxR, ach.displayRow);

                // Lang checks
                String titleKey = ach.name;
                String descKey = ach.name + ".desc";
                String title = lang.get(titleKey);
                String desc = lang.get(descKey);
                if (title == null || title.trim().isEmpty()) {
                    errors.add("MISSING TITLE in en_US.lang for '" + key(ach) + "' (key='" + titleKey + "').");
                }
                if (desc == null || desc.trim().isEmpty()) {
                    errors.add("MISSING/EMPTY DESC in en_US.lang for '" + key(ach) + "' (key='" + descKey + "').");
                }

                // Icon
                if (ach.theItemStack == null || ach.theItemStack.getItem() == null) {
                    errors.add("BROKEN ICON for '" + key(ach) + "' in tab '" + tab.getName() + "'.");
                }

                // Event registration
                if (ach.eventType == null) {
                    errors.add("NULL eventType for '" + key(ach) + "'.");
                } else {
                    Set<Achievement<?>> set = AchievementList.achievementsByEventType.get(ach.eventType);
                    if (set == null || !set.contains(ach)) {
                        errors.add("UNREGISTERED EVENT for '" + key(ach) + "' (eventType=" + ach.eventType.getSimpleName() + ").");
                    }
                }
                if (ach.predicate == null) {
                    errors.add("NULL predicate for '" + key(ach) + "'.");
                }

                // TAB_IRON_AGE completionist safety
                if (tab == BTWAchievements.TAB_IRON_AGE && ach.isSecret) {
                    errors.add("SECRET IN TAB_IRON_AGE: '" + key(ach) + "' is secret; NMSkillNodes.COMPLETE_IRON_AGE_ACHIEVEMENTS requires all TAB_IRON_AGE achievements.");
                }
            }

            if (minC != Integer.MAX_VALUE) {
                if (tab.minDisplayColumn != minC || tab.maxDisplayColumn != maxC || tab.minDisplayRow != minR || tab.maxDisplayRow != maxR) {
                    errors.add("STALE BOUNDS in tab '" + tab.getName() + "': stored=(" + tab.minDisplayColumn + ".." + tab.maxDisplayColumn + ", " + tab.minDisplayRow + ".." + tab.maxDisplayRow
                            + ") actual=(" + minC + ".." + maxC + ", " + minR + ".." + maxR + ").");
                }
            }
        }

        // 2. Ghost/killed achievements still registered in achievementsByEventType
        for (Map.Entry<Class<? extends api.achievement.AchievementEventDispatcher.AchievementEvent<?>>, Set<Achievement<?>>> entry : AchievementList.achievementsByEventType.entrySet()) {
            if (entry.getValue() == null) continue;
            for (Achievement<?> ach : entry.getValue()) {
                if (!activeAll.contains(ach)) {
                    errors.add("GHOST EVENT LISTENER: '" + key(ach) + "' (event=" + entry.getKey().getSimpleName() + ") is still in achievementsByEventType but not in any active tab.");
                }
            }
        }

        // 3. Parent graph checks, cycles, line-through-node collisions, crossings, anti-slop
        for (Achievement<?> ach : activeAll) {
            if (ach.parentAchievements == null) continue;
            for (Achievement<?> p : ach.parentAchievements) {
                if (p == null) {
                    errors.add("NULL PARENT entry on '" + key(ach) + "'.");
                } else if (!activeAll.contains(p)) {
                    errors.add("DEAD/UNREGISTERED PARENT on '" + key(ach) + "': parent '" + key(p) + "' is not in any active tab.");
                }
            }
        }
        detectCycles(activeAll, errors);

        for (AchievementTab tab : tabs) {
            if (tab == null || tab.achievementList == null || tab.achievementList.isEmpty()) continue;
            List<Achievement<?>> nodes = new ArrayList<>();
            for (Object o : tab.achievementList) {
                if (o != null) nodes.add((Achievement<?>) o);
            }
            List<Edge> edges = new ArrayList<>();
            List<EdgeCollision> collisions = new ArrayList<>();
            List<EdgeCrossing> crossings = new ArrayList<>();
            Set<Long> nodeCoords = new HashSet<>();
            Map<Long, Achievement<?>> nodeByCoord = new HashMap<>();
            Map<Achievement<?>, Set<Achievement<?>>> adj = new IdentityHashMap<>();
            for (Achievement<?> n : nodes) {
                nodeCoords.add(pack(n.displayColumn, n.displayRow));
                nodeByCoord.put(pack(n.displayColumn, n.displayRow), n);
                adj.put(n, Collections.newSetFromMap(new IdentityHashMap<>()));
            }

            for (Achievement<?> child : nodes) {
                if (child.parentAchievements == null) continue;
                for (Achievement<?> parent : child.parentAchievements) {
                    if (parent == null || parent.tab != tab) continue;
                    Edge e = new Edge(child, parent);
                    edges.add(e);
                    adj.get(child).add(parent);
                    adj.get(parent).add(child);

                    int dist = Math.abs(child.displayColumn - parent.displayColumn) + Math.abs(child.displayRow - parent.displayRow);
                    if (dist > MAX_EDGE_MANHATTAN) {
                        errors.add("EDGE TOO LONG in tab '" + tab.getName() + "': '" + key(parent) + "' (" + parent.displayColumn + "," + parent.displayRow + ") -> '" + key(child) + "' (" + child.displayColumn + "," + child.displayRow + ") manhattan=" + dist + " (max " + MAX_EDGE_MANHATTAN + ").");
                    }

                    // Orthogonal L-path: horizontal (child.col..parent.col, child.row), then vertical (parent.col, child.row..parent.row)
                    for (Achievement<?> mid : nodes) {
                        if (mid == child || mid == parent) continue;
                        if (pointOnLPath(mid.displayColumn, mid.displayRow, child.displayColumn, child.displayRow, parent.displayColumn, parent.displayRow)) {
                            collisions.add(new EdgeCollision(e, mid));
                            errors.add("LINE THROUGH NODE in tab '" + tab.getName() + "': edge '" + key(parent) + "'(" + parent.displayColumn + "," + parent.displayRow + ")->'" + key(child) + "'(" + child.displayColumn + "," + child.displayRow + ") passes through '" + key(mid) + "'(" + mid.displayColumn + "," + mid.displayRow + ").");
                        }
                    }
                }
            }

            // Detect edge crossings between unrelated pairs (warning)
            for (int a = 0; a < edges.size(); a++) {
                Edge e1 = edges.get(a);
                for (int b = a + 1; b < edges.size(); b++) {
                    Edge e2 = edges.get(b);
                    if (e1.child == e2.child || e1.child == e2.parent || e1.parent == e2.child || e1.parent == e2.parent) {
                        continue;
                    }
                    if (lPathsCrossProperly(e1, e2)) {
                        crossings.add(new EdgeCrossing(e1, e2));
                        warnings.add("CROSSING EDGES in tab '" + tab.getName() + "': (" + key(e1.parent) + "->" + key(e1.child) + ") x (" + key(e2.parent) + "->" + key(e2.child) + ").");
                    }
                }
            }

            // Anti-slop: flag 3x3 solid filled blocks where >= 5 nodes have no parent-child edge to orthogonal neighbors
            detectSolidGridDumps(tab, nodeCoords, nodeByCoord, adj, errors);

            // Warning: non-secret roots outside tab 0 and TAB_EXTRAS
            if (tab != BTWAchievements.TAB_GETTING_STARTED && tab != BTWAchievements.TAB_EXTRAS) {
                for (Achievement<?> n : nodes) {
                    if (n.isSecret) continue;
                    boolean hasActiveParent = false;
                    if (n.parentAchievements != null) {
                        for (Achievement<?> p : n.parentAchievements) {
                            if (p != null) { hasActiveParent = true; break; }
                        }
                    }
                    if (!hasActiveParent) {
                        warnings.add("ORPHAN ROOT in tab '" + tab.getName() + "': non-secret '" + key(n) + "' has no parents (attach a cross-tab parent so fog-of-war tab unlocking works cleanly).");
                    }
                }
            }

            tabEdges.put(tab, edges);
            tabLineCollisions.put(tab, collisions);
            tabCrossings.put(tab, crossings);
        }

        // 4. Required code-referenced achievements
        List<Achievement<?>> required = new ArrayList<>();
        for (Achievement<?> a : JourneyProfile.getProgressionAchievements()) required.add(a);
        for (Achievement<?> a : NMAchievements.JOURNEY_JOURNALS) required.add(a);
        required.add(NMAchievements.JOURNEY_MASTER_FISHERMAN);
        required.add(BTWAchievements.CRAFT_CAULDRON);
        required.add(BTWAchievements.CRAFT_SAW);
        required.add(BTWAchievements.KILLED_WITHER);
        required.add(BTWAchievements.MAX_LEVEL_FARMER);
        required.add(BTWAchievements.MAX_LEVEL_BUTCHER);
        required.add(BTWAchievements.MAX_LEVEL_PRIEST);
        required.add(BTWAchievements.MAX_LEVEL_BLACKSMITH);
        required.add(BTWAchievements.MAX_LEVEL_LIBRARIAN);
        required.add(BTWAchievements.ENTER_NETHER);
        required.add(BTWAchievements.KILLED_DRAGON);
        required.add(NMAchievements.GREED);
        required.add(NMAchievements.CRAFT_OVEN_FAST);
        for (Achievement<?> req : required) {
            if (req == null) {
                errors.add("REQUIRED CODE ACHIEVEMENT is null.");
            } else if (!activeAll.contains(req)) {
                errors.add("REQUIRED CODE ACHIEVEMENT missing/killed: '" + key(req) + "'.");
            }
        }

        // 5. Generate reports
        writeTextReport(new File(outDir, "report.txt"), tabs, lang, tabEdges, errors, warnings);
        writeJsonReport(new File(outDir, "layout.json"), tabs, lang, tabEdges, errors, warnings);
        List<String> pngFiles = new ArrayList<>();
        for (int i = 0; i < tabs.size(); i++) {
            AchievementTab tab = tabs.get(i);
            if (tab == null || tab.achievementList == null || tab.achievementList.isEmpty()) continue;
            String slug = slug(tab.getName());
            String fileName = String.format("tab_%d_%s.png", i, slug);
            try {
                renderTabPng(new File(outDir, fileName), tab, i, lang, tabEdges.getOrDefault(tab, Collections.emptyList()),
                        tabLineCollisions.getOrDefault(tab, Collections.emptyList()),
                        tabCrossings.getOrDefault(tab, Collections.emptyList()));
                pngFiles.add(fileName);
            } catch (Throwable t) {
                warnings.add("PNG render failed for tab '" + tab.getName() + "': " + t.getMessage());
            }
        }
        writeHtmlViewer(new File(outDir, "index.html"), tabs, lang, pngFiles, errors, warnings);

        boolean ok = errors.isEmpty() && (!strict || warnings.isEmpty());
        System.out.println("============================================================");
        System.out.println("[AchievementAudit] Tabs: " + tabs.size() + " | Active Achievements: " + activeAll.size());
        System.out.println("[AchievementAudit] Errors: " + errors.size() + " | Warnings: " + warnings.size() + (strict ? " (strict mode)" : ""));
        for (String e : errors) {
            System.out.println("  [ERROR] " + e);
        }
        for (String w : warnings) {
            System.out.println("  [WARN]  " + w);
        }
        System.out.println("[AchievementAudit] Reports written to: " + outDir.getAbsolutePath());
        System.out.println("[AchievementAudit] Result: " + (ok ? "PASS" : "FAIL"));
        System.out.println("============================================================");
        return ok;
    }

    private static void detectSolidGridDumps(AchievementTab tab, Set<Long> coords, Map<Long, Achievement<?>> byCoord,
                                             Map<Achievement<?>, Set<Achievement<?>>> adj, List<String> errors) {
        if (coords.size() < 9) return;
        int[] dx = {1, -1, 0, 0};
        int[] dy = {0, 0, 1, -1};
        for (long pk : coords) {
            int cx = unpackX(pk);
            int cy = unpackY(pk);
            boolean full = true;
            for (int ox = 0; ox < 3 && full; ox++) {
                for (int oy = 0; oy < 3; oy++) {
                    if (!coords.contains(pack(cx + ox, cy + oy))) {
                        full = false;
                        break;
                    }
                }
            }
            if (!full) continue;
            int disconnected = 0;
            for (int ox = 0; ox < 3; ox++) {
                for (int oy = 0; oy < 3; oy++) {
                    Achievement<?> n = byCoord.get(pack(cx + ox, cy + oy));
                    boolean linked = false;
                    for (int d = 0; d < 4; d++) {
                        Achievement<?> nb = byCoord.get(pack(cx + ox + dx[d], cy + oy + dy[d]));
                        if (nb != null && adj.get(n).contains(nb)) {
                            linked = true;
                            break;
                        }
                    }
                    if (!linked) disconnected++;
                }
            }
            if (disconnected >= 5) {
                errors.add("SOLID GRID DUMP in tab '" + tab.getName() + "' at (" + cx + ".." + (cx + 2) + ", " + cy + ".." + (cy + 2) + "): " + disconnected + "/9 nodes lack orthogonal parent-child edges.");
            }
        }
    }

    private static void detectCycles(Set<Achievement<?>> activeAll, List<String> errors) {
        Map<Achievement<?>, Integer> state = new IdentityHashMap<>();
        Deque<Achievement<?>> stack = new ArrayDeque<>();
        for (Achievement<?> start : activeAll) {
            if (state.getOrDefault(start, 0) == 0) {
                dfsCycle(start, activeAll, state, stack, errors);
            }
        }
    }

    private static void dfsCycle(Achievement<?> node, Set<Achievement<?>> activeAll,
                                 Map<Achievement<?>, Integer> state, Deque<Achievement<?>> stack, List<String> errors) {
        state.put(node, 1);
        stack.push(node);
        if (node.parentAchievements != null) {
            for (Achievement<?> p : node.parentAchievements) {
                if (p == null || !activeAll.contains(p)) continue;
                int st = state.getOrDefault(p, 0);
                if (st == 1) {
                    errors.add("PARENT CYCLE detected involving '" + key(node) + "' -> '" + key(p) + "'.");
                } else if (st == 0) {
                    dfsCycle(p, activeAll, state, stack, errors);
                }
            }
        }
        stack.pop();
        state.put(node, 2);
    }

    private static boolean pointOnLPath(int px, int py, int x1, int y1, int x2, int y2) {
        // Horizontal segment: y == y1, x between x1 and x2 (inclusive of corner (x2, y1) when x1!=x2 && y1!=y2)
        if (py == y1 && px >= Math.min(x1, x2) && px <= Math.max(x1, x2)) {
            if (!(px == x1 && py == y1) && !(px == x2 && py == y2)) {
                return true;
            }
        }
        // Vertical segment: x == x2, y between y1 and y2
        if (px == x2 && py >= Math.min(y1, y2) && py <= Math.max(y1, y2)) {
            if (!(px == x1 && py == y1) && !(px == x2 && py == y2)) {
                return true;
            }
        }
        return false;
    }

    private static boolean lPathsCrossProperly(Edge e1, Edge e2) {
        int[][] s1 = segments(e1);
        int[][] s2 = segments(e2);
        for (int[] a : s1) {
            for (int[] b : s2) {
                if (segsCross(a, b)) return true;
            }
        }
        return false;
    }

    private static int[][] segments(Edge e) {
        int x1 = e.child.displayColumn, y1 = e.child.displayRow;
        int x2 = e.parent.displayColumn, y2 = e.parent.displayRow;
        if (x1 == x2) return new int[][]{{x1, Math.min(y1, y2), x2, Math.max(y1, y2)}};
        if (y1 == y2) return new int[][]{{Math.min(x1, x2), y1, Math.max(x1, x2), y2}};
        return new int[][]{
                {Math.min(x1, x2), y1, Math.max(x1, x2), y1},
                {x2, Math.min(y1, y2), x2, Math.max(y1, y2)}
        };
    }

    private static boolean segsCross(int[] a, int[] b) {
        boolean aHoriz = a[1] == a[3];
        boolean bHoriz = b[1] == b[3];
        if (aHoriz == bHoriz) return false;
        int[] h = aHoriz ? a : b;
        int[] v = aHoriz ? b : a;
        return v[0] > h[0] && v[0] < h[2] && h[1] > v[1] && h[1] < v[3];
    }

    private static Map<String, String> loadMergedLang() {
        Map<String, String> map = new LinkedHashMap<>();
        loadLangResource(map, "/assets/minecraft/lang/en_US.lang");
        loadLangResource(map, "/assets/btw/lang/en_US.lang");
        File repoRoot = new File(System.getProperty("jm.repoRoot", "."));
        File srcLang = new File(repoRoot, "src/main/resources/assets/nightmare/lang/en_US.lang");
        if (srcLang.isFile()) {
            try (InputStream in = new FileInputStream(srcLang)) {
                parseLangStream(map, in);
            } catch (IOException e) {
                System.err.println("[AchievementAudit] Failed reading " + srcLang + ": " + e.getMessage());
            }
        } else {
            loadLangResource(map, "/assets/nightmare/lang/en_US.lang");
        }
        return map;
    }

    private static void loadLangResource(Map<String, String> map, String path) {
        try (InputStream in = AchievementLayoutAudit.class.getResourceAsStream(path)) {
            if (in != null) parseLangStream(map, in);
        } catch (IOException ignored) {
        }
    }

    private static void parseLangStream(Map<String, String> map, InputStream in) throws IOException {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                int eq = line.indexOf('=');
                if (eq <= 0) continue;
                String k = line.substring(0, eq).trim();
                String v = line.substring(eq + 1);
                map.put(k, v);
            }
        }
    }

    private static void renderTabPng(File file, AchievementTab tab, int tabIndex, Map<String, String> lang,
                                     List<Edge> edges, List<EdgeCollision> collisions, List<EdgeCrossing> crossings) throws IOException {
        List<Achievement<?>> nodes = new ArrayList<>();
        for (Object o : tab.achievementList) if (o != null) nodes.add((Achievement<?>) o);
        int minC = Integer.MAX_VALUE, maxC = Integer.MIN_VALUE;
        int minR = Integer.MAX_VALUE, maxR = Integer.MIN_VALUE;
        for (Achievement<?> n : nodes) {
            minC = Math.min(minC, n.displayColumn);
            maxC = Math.max(maxC, n.displayColumn);
            minR = Math.min(minR, n.displayRow);
            maxR = Math.max(maxR, n.displayRow);
        }
        int cols = Math.max(1, maxC - minC + 1);
        int rows = Math.max(1, maxR - minR + 1);
        int width = Math.max(920, PAD_X * 2 + cols * CELL_W);
        int height = Math.max(520, PAD_TOP + PAD_BOTTOM + rows * CELL_H);

        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Background
        g.setColor(new Color(0x12, 0x11, 0x18));
        g.fillRect(0, 0, width, height);

        // Subtle grid & axis labels
        g.setFont(new Font("SansSerif", Font.PLAIN, 11));
        for (int c = minC; c <= maxC; c++) {
            int cx = PAD_X + (c - minC) * CELL_W + CELL_W / 2;
            g.setColor(c == 0 ? new Color(0x3D, 0x35, 0x52) : new Color(0x1E, 0x1C, 0x28));
            g.drawLine(cx, PAD_TOP - 16, cx, height - PAD_BOTTOM + 12);
            g.setColor(new Color(0x7B, 0x76, 0x8C));
            String lbl = String.valueOf(c);
            int sw = g.getFontMetrics().stringWidth(lbl);
            g.drawString(lbl, cx - sw / 2, PAD_TOP - 22);
        }
        for (int r = minR; r <= maxR; r++) {
            int cy = PAD_TOP + (r - minR) * CELL_H + CELL_H / 2;
            g.setColor(r == 0 ? new Color(0x3D, 0x35, 0x52) : new Color(0x1E, 0x1C, 0x28));
            g.drawLine(PAD_X - 18, cy, width - PAD_X + 18, cy);
            g.setColor(new Color(0x7B, 0x76, 0x8C));
            String lbl = String.valueOf(r);
            int sw = g.getFontMetrics().stringWidth(lbl);
            g.drawString(lbl, PAD_X - 24 - sw, cy + 4);
        }

        // Header bar
        g.setColor(new Color(0x1C, 0x19, 0x26));
        g.fillRect(0, 0, width, 54);
        g.setColor(new Color(0x46, 0x3E, 0x58));
        g.drawLine(0, 54, width, 54);
        String tabTitle = lang.getOrDefault(tab.getName(), tab.getName());
        g.setFont(new Font("SansSerif", Font.BOLD, 20));
        g.setColor(new Color(0xF0, 0xE6, 0xD2));
        g.drawString("Tab " + tabIndex + ": " + tabTitle, 24, 34);

        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g.setColor(new Color(0xA6, 0xA0, 0xB8));
        String meta = nodes.size() + " nodes | bounds col [" + minC + ".." + maxC + "] row [" + minR + ".." + maxR + "] | "
                + collisions.size() + " collisions | " + crossings.size() + " crossings";
        int mw = g.getFontMetrics().stringWidth(meta);
        g.drawString(meta, width - mw - 24, 33);

        Set<Edge> badEdges = Collections.newSetFromMap(new IdentityHashMap<>());
        for (EdgeCollision col : collisions) badEdges.add(col.edge);
        Set<Edge> crossEdges = Collections.newSetFromMap(new IdentityHashMap<>());
        for (EdgeCrossing cr : crossings) { crossEdges.add(cr.a); crossEdges.add(cr.b); }

        // Connections
        for (Edge e : edges) {
            int x1 = PAD_X + (e.child.displayColumn - minC) * CELL_W + CELL_W / 2;
            int y1 = PAD_TOP + (e.child.displayRow - minR) * CELL_H + CELL_H / 2 - 8;
            int x2 = PAD_X + (e.parent.displayColumn - minC) * CELL_W + CELL_W / 2;
            int y2 = PAD_TOP + (e.parent.displayRow - minR) * CELL_H + CELL_H / 2 - 8;

            Color lineCol = new Color(0xC9, 0xA7, 0x5B);
            float lw = 2.6f;
            if (badEdges.contains(e)) { lineCol = new Color(0xFF, 0x45, 0x45); lw = 3.8f; }
            else if (crossEdges.contains(e)) { lineCol = new Color(0xFF, 0x9F, 0x40); lw = 3.0f; }

            g.setColor(new Color(0x0A, 0x09, 0x0E, 220));
            g.setStroke(new BasicStroke(lw + 3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(x1, y1, x2, y1);
            g.drawLine(x2, y1, x2, y2);

            g.setColor(lineCol);
            g.setStroke(new BasicStroke(lw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(x1, y1, x2, y1);
            g.drawLine(x2, y1, x2, y2);
        }

        // Cross-tab parent links badge
        g.setStroke(new BasicStroke(1.8f));
        for (Achievement<?> n : nodes) {
            int cx = PAD_X + (n.displayColumn - minC) * CELL_W + CELL_W / 2;
            int cy = PAD_TOP + (n.displayRow - minR) * CELL_H + CELL_H / 2 - 8;
            List<String> crossParents = new ArrayList<>();
            if (n.parentAchievements != null) {
                for (Achievement<?> p : n.parentAchievements) {
                    if (p != null && p.tab != tab) crossParents.add(shortId(p));
                }
            }

            boolean special = n.getSpecial();
            boolean secret = n.isSecret;
            int boxW = 38, boxH = 38;
            int bx = cx - boxW / 2, by = cy - boxH / 2;

            // Shadow
            g.setColor(new Color(0, 0, 0, 150));
            g.fillRoundRect(bx + 2, by + 3, boxW, boxH, 8, 8);

            // Fill
            Color fill = secret ? new Color(0x2D, 0x1D, 0x3A) : (special ? new Color(0x3B, 0x30, 0x19) : new Color(0x26, 0x24, 0x33));
            Color border = secret ? new Color(0xB3, 0x6F, 0xE6) : (special ? new Color(0xF0, 0xC6, 0x5B) : new Color(0x88, 0x99, 0xAA));
            g.setColor(fill);
            g.fill(new RoundRectangle2D.Float(bx, by, boxW, boxH, special ? 4 : 9, special ? 4 : 9));

            if (secret) {
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{4f, 3f}, 0f));
            } else {
                g.setStroke(new BasicStroke(special ? 2.8f : 1.8f));
            }
            g.setColor(border);
            g.draw(new RoundRectangle2D.Float(bx, by, boxW, boxH, special ? 4 : 9, special ? 4 : 9));
            if (special) {
                g.setStroke(new BasicStroke(1.2f));
                g.setColor(new Color(0xFF, 0xE7, 0x9E, 180));
                g.drawRect(bx - 3, by - 3, boxW + 6, boxH + 6);
            }
            g.setStroke(new BasicStroke(1.5f));

            // Short glyph inside box
            String badge = secret ? "?" : (special ? "★" : "◆");
            g.setFont(new Font("SansSerif", Font.BOLD, 14));
            g.setColor(border);
            int bw = g.getFontMetrics().stringWidth(badge);
            g.drawString(badge, cx - bw / 2, cy + 5);

            // Cross-tab badge above node
            if (!crossParents.isEmpty()) {
                String tag = "← " + String.join(",", crossParents);
                g.setFont(new Font("SansSerif", Font.BOLD, 9));
                int tw = g.getFontMetrics().stringWidth(tag);
                g.setColor(new Color(0x14, 0x35, 0x42));
                g.fillRoundRect(cx - tw / 2 - 4, by - 16, tw + 8, 13, 6, 6);
                g.setColor(new Color(0x6D, 0xDA, 0xF0));
                g.drawString(tag, cx - tw / 2, by - 6);
            }

            // Title label below
            String title = lang.getOrDefault(n.name, shortId(n));
            if (title.length() > 19) title = title.substring(0, 17) + "..";
            g.setFont(new Font("SansSerif", Font.BOLD, 10));
            g.setColor(new Color(0xE8, 0xE3, 0xDC));
            int tw = g.getFontMetrics().stringWidth(title);
            g.drawString(title, cx - tw / 2, by + boxH + 13);

            // Coord subtitle
            String sub = shortId(n) + " (" + n.displayColumn + "," + n.displayRow + ")";
            if (sub.length() > 22) sub = "(" + n.displayColumn + "," + n.displayRow + ")";
            g.setFont(new Font("SansSerif", Font.PLAIN, 9));
            g.setColor(new Color(0x8D, 0x87, 0xA0));
            int sw = g.getFontMetrics().stringWidth(sub);
            g.drawString(sub, cx - sw / 2, by + boxH + 24);
        }

        // Legend
        g.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g.setColor(new Color(0x9C, 0x96, 0xAE));
        g.drawString("◆ Standard   ★ Special Milestone   ? Secret   ← Cross-Tab Parent   Red Line = Node Collision   Orange Line = Edge Crossing", 24, height - 16);

        g.dispose();
        ImageIO.write(img, "PNG", file);
    }

    private static void writeTextReport(File file, List<AchievementTab> tabs, Map<String, String> lang,
                                        Map<AchievementTab, List<Edge>> tabEdges,
                                        List<String> errors, List<String> warnings) {
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            pw.println("Journey Mode Achievement Layout Audit");
            pw.println("Errors: " + errors.size() + " | Warnings: " + warnings.size());
            pw.println();
            if (!errors.isEmpty()) {
                pw.println("=== ERRORS ===");
                for (String e : errors) pw.println("  [ERROR] " + e);
                pw.println();
            }
            if (!warnings.isEmpty()) {
                pw.println("=== WARNINGS ===");
                for (String w : warnings) pw.println("  [WARN]  " + w);
                pw.println();
            }
            for (int i = 0; i < tabs.size(); i++) {
                AchievementTab tab = tabs.get(i);
                if (tab == null) continue;
                String label = lang.getOrDefault(tab.getName(), tab.getName());
                pw.println("=== TAB " + i + ": " + label + " (" + tab.getName() + ") — " + tab.achievementList.size() + " achievements ===");
                pw.println("Bounds: col [" + tab.minDisplayColumn + ".." + tab.maxDisplayColumn + "], row [" + tab.minDisplayRow + ".." + tab.maxDisplayRow + "]");
                pw.println("Same-tab edges: " + tabEdges.getOrDefault(tab, Collections.emptyList()).size());
                for (Object o : tab.achievementList) {
                    Achievement<?> a = (Achievement<?>) o;
                    if (a == null) continue;
                    String flags = (a.getSpecial() ? "S" : "") + (a.isSecret ? "X" : "") + (a.isHidden ? "H" : "");
                    List<String> ps = new ArrayList<>();
                    if (a.parentAchievements != null) {
                        for (Achievement<?> p : a.parentAchievements) {
                            if (p != null) ps.add(key(p) + (p.tab != tab ? "[cross]" : ""));
                        }
                    }
                    pw.printf("  (%3d,%3d) [%-3s] %-36s | %-28s | parents=%s%n",
                            a.displayColumn, a.displayRow, flags, key(a), lang.getOrDefault(a.name, "<MISSING>"), ps);
                }
                pw.println();
            }
        } catch (IOException e) {
            System.err.println("[AchievementAudit] Failed writing report.txt: " + e.getMessage());
        }
    }

    private static void writeJsonReport(File file, List<AchievementTab> tabs, Map<String, String> lang,
                                        Map<AchievementTab, List<Edge>> tabEdges,
                                        List<String> errors, List<String> warnings) {
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            pw.println("{");
            pw.println("  \"errors\": " + jsonArray(errors) + ",");
            pw.println("  \"warnings\": " + jsonArray(warnings) + ",");
            pw.println("  \"tabs\": [");
            for (int i = 0; i < tabs.size(); i++) {
                AchievementTab tab = tabs.get(i);
                if (tab == null) continue;
                pw.println("    {");
                pw.println("      \"index\": " + i + ",");
                pw.println("      \"name\": " + jsonStr(tab.getName()) + ",");
                pw.println("      \"title\": " + jsonStr(lang.getOrDefault(tab.getName(), "")) + ",");
                pw.println("      \"bounds\": {\"minCol\":" + tab.minDisplayColumn + ",\"maxCol\":" + tab.maxDisplayColumn + ",\"minRow\":" + tab.minDisplayRow + ",\"maxRow\":" + tab.maxDisplayRow + "},");
                pw.println("      \"nodes\": [");
                for (int j = 0; j < tab.achievementList.size(); j++) {
                    Achievement<?> a = (Achievement<?>) tab.achievementList.get(j);
                    List<String> ps = new ArrayList<>();
                    if (a.parentAchievements != null) {
                        for (Achievement<?> p : a.parentAchievements) if (p != null) ps.add(key(p));
                    }
                    pw.print("        {\"id\":" + jsonStr(key(a))
                            + ",\"title\":" + jsonStr(lang.getOrDefault(a.name, ""))
                            + ",\"desc\":" + jsonStr(lang.getOrDefault(a.name + ".desc", ""))
                            + ",\"col\":" + a.displayColumn + ",\"row\":" + a.displayRow
                            + ",\"special\":" + a.getSpecial() + ",\"secret\":" + a.isSecret
                            + ",\"hidden\":" + a.isHidden
                            + ",\"parents\":" + jsonArray(ps) + "}");
                    pw.println(j + 1 < tab.achievementList.size() ? "," : "");
                }
                pw.println("      ]");
                pw.println("    }" + (i + 1 < tabs.size() ? "," : ""));
            }
            pw.println("  ]");
            pw.println("}");
        } catch (IOException e) {
            System.err.println("[AchievementAudit] Failed writing layout.json: " + e.getMessage());
        }
    }

    private static void writeHtmlViewer(File file, List<AchievementTab> tabs, Map<String, String> lang,
                                        List<String> pngFiles, List<String> errors, List<String> warnings) {
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            pw.println("<!doctype html><html><head><meta charset='utf-8'><title>Journey Mode Achievement Audit</title>");
            pw.println("<style>body{background:#121118;color:#e8e3dc;font-family:system-ui,sans-serif;margin:20px}h1,h2{color:#f0e6d2}.err{color:#ff6b6b}.warn{color:#ffb347}img{max-width:100%;border:1px solid #3d3552;border-radius:6px;margin:8px 0 24px}pre{background:#1c1926;padding:12px;border-radius:6px;overflow:auto}</style></head><body>");
            pw.println("<h1>Journey Mode Achievement Layout Audit</h1>");
            pw.println("<p>Errors: <strong class='" + (errors.isEmpty() ? "" : "err") + "'>" + errors.size() + "</strong> | Warnings: <strong class='" + (warnings.isEmpty() ? "" : "warn") + "'>" + warnings.size() + "</strong></p>");
            if (!errors.isEmpty()) {
                pw.println("<h2>Errors</h2><pre class='err'>");
                for (String e : errors) pw.println(escHtml(e));
                pw.println("</pre>");
            }
            if (!warnings.isEmpty()) {
                pw.println("<h2>Warnings</h2><pre class='warn'>");
                for (String w : warnings) pw.println(escHtml(w));
                pw.println("</pre>");
            }
            for (String png : pngFiles) {
                pw.println("<h2>" + escHtml(png) + "</h2><img src='" + escHtml(png) + "'/>");
            }
            pw.println("</body></html>");
        } catch (IOException e) {
            System.err.println("[AchievementAudit] Failed writing index.html: " + e.getMessage());
        }
    }

    private static String key(Achievement<?> a) { return a.id != null ? a.id.toString() : a.name; }
    private static String shortId(Achievement<?> a) {
        if (a.id != null) return a.id.getResourcePath();
        return a.name;
    }
    private static String slug(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
    }
    private static long pack(int x, int y) { return (((long) x) << 32) | (y & 0xFFFFFFFFL); }
    private static int unpackX(long k) { return (int) (k >> 32); }
    private static int unpackY(long k) { return (int) k; }
    private static String jsonStr(String s) {
        if (s == null) return "null";
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "") + "\"";
    }
    private static String jsonArray(List<String> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(jsonStr(list.get(i)));
        }
        return sb.append("]").toString();
    }
    private static String escHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private record Edge(Achievement<?> child, Achievement<?> parent) {}
    private record EdgeCollision(Edge edge, Achievement<?> node) {}
    private record EdgeCrossing(Edge a, Edge b) {}
}
