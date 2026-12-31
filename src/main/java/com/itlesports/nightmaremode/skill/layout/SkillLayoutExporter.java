package com.itlesports.nightmaremode.skill.layout;

import com.itlesports.nightmaremode.skill.SkillBranch;
import com.itlesports.nightmaremode.skill.SkillNode;
import com.itlesports.nightmaremode.skill.SkillRegistry;
import com.itlesports.nightmaremode.skill.layout.SkillLayout.Point;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Render the initialized registry without opening a game window or loading GUI textures. */
public final class SkillLayoutExporter {
    private static final Color SLATE = new Color(0x161922), CYAN = new Color(0x4DE8FF);
    private static final Color ROOT = new Color(0x4EE091), HUB = new Color(0xFFD166), NODE = new Color(0xC5D7F2);
    private static final Color SHORT = new Color(0x7AA2D6), WARNING = new Color(0xF0B23A), LONG = new Color(0xFF4D5A);
    private static final int HEADER = 88, PAD = 54;

    private record Edge(Point a, Point b, double length) {}

    private final SkillBranch branch;
    private final SkillLayoutMode mode;
    private final SkillLayout layout;
    private final List<Edge> edges = new ArrayList<>();
    private final Map<SkillNode, Integer> degree = new HashMap<>();
    private final int width, height;
    private double mean, p95, max, spacing = Double.POSITIVE_INFINITY;
    private int over160, red, over220, full, zoomedOut;

    private SkillLayoutExporter(SkillBranch branch, SkillLayoutMode mode, SkillLayout layout) {
        this.branch = branch;
        this.mode = mode;
        this.layout = layout;
        width = (int) Math.ceil(layout.maxX - layout.minX + 22);
        height = (int) Math.ceil(layout.maxY - layout.minY + 22);
        for (SkillNode node : branch.getNodes()) {
            Point b = layout.points.get(node);
            double x = Math.abs(b.x() - layout.start.x()), y = Math.abs(b.y() - layout.start.y());
            if (x <= 146 && y <= 79.5) full++;
            if (x <= 324.5 && y <= 176.5) zoomedOut++;
            for (Point a : layout.points.values()) {
                if (a != b) spacing = Math.min(spacing, Math.hypot(a.x() - b.x(), a.y() - b.y()));
            }
            for (SkillNode parent : node.parents) {
                if (parent == null || parent.branch != branch) continue;
                Point a = layout.points.get(parent);
                double length = Math.hypot(a.x() - b.x(), a.y() - b.y());
                edges.add(new Edge(a, b, length));
                degree.merge(parent, 1, Integer::sum);
                degree.merge(node, 1, Integer::sum);
                if (length > 160) over160++;
                if (length > 210) red++;
                if (length > 220) over220++;
            }
        }
        double[] lengths = edges.stream().mapToDouble(Edge::length).sorted().toArray();
        if (lengths.length > 0) {
            mean = edges.stream().mapToDouble(Edge::length).average().orElseThrow();
            p95 = lengths[(int) Math.ceil(lengths.length * .95) - 1];
            max = lengths[lengths.length - 1];
        }
    }

    public static boolean runDefault() {
        try {
            Path out = Path.of(System.getProperty("jm.repoRoot", "."))
                    .resolve(System.getProperty("jm.skillOutDir", "build/skill-layout-previews"));
            String branchFilter = System.getProperty("jm.skillBranch", "").trim();
            String modeFilter = System.getProperty("jm.skillMode", "").trim().replace(' ', '_');
            Files.createDirectories(out);
            List<String> report = new ArrayList<>();
            report.add("MODE              BRANCH       N   E     BBOX    W/H    AVG    P95    MAX >160 >210 >220   MIN 100%  45%");
            SkillLayoutEngine engine = new SkillLayoutEngine();
            for (SkillLayoutMode mode : SkillLayoutMode.values()) {
                if (modeFilter.isEmpty() ? mode == SkillLayoutMode.CLASSIC : !mode.name().equalsIgnoreCase(modeFilter)) continue;
                for (SkillBranch branch : SkillRegistry.getBranches()) {
                    if (!branchFilter.isEmpty() && !branchFilter.equalsIgnoreCase(branch.getName())) continue;
                    SkillLayoutExporter page = new SkillLayoutExporter(branch, mode, engine.layout(branch, mode));
                    String file = (mode.name() + "_" + branch.getName()).toLowerCase(Locale.ROOT) + ".png";
                    page.render(out.resolve(file));
                    report.add(page.row());
                }
            }
            if (report.size() == 1) throw new IllegalArgumentException("No matching skill pages for "
                    + branchFilter + " / " + modeFilter);
            Files.write(out.resolve("report.txt"), report);
            report.forEach(System.out::println);
            return true;
        } catch (Exception error) {
            error.printStackTrace();
            return false;
        }
    }

    private String row() {
        return String.format(Locale.ROOT, "%-17s %-10s %3d %3d %9s %5.2f %6.1f %6.1f %6.1f %4d %4d %4d %5.1f %4d %4d",
                mode, branch.getName(), layout.points.size(), edges.size(), width + "x" + height, (double) width / height,
                mean, p95, max, over160, red, over220, spacing, full, zoomedOut);
    }

    private void render(Path file) throws IOException {
        Point start = layout.start;
        double left = Math.min(layout.minX - 13, start.x() - 324.5);
        double top = Math.min(layout.minY - 13, start.y() - 176.5);
        double w = Math.max(layout.maxX + 13, start.x() + 324.5) - left;
        double h = Math.max(layout.maxY + 13, start.y() + 176.5) - top;
        double scale = Math.min((1780 - 2 * PAD) / w, (1780 - 2 * PAD - HEADER) / h);
        int px = Math.max(1280, (int) Math.ceil(w * scale) + 2 * PAD);
        int py = (int) Math.ceil(h * scale) + 2 * PAD + HEADER;
        BufferedImage image = new BufferedImage(px, py, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.setColor(SLATE);
            g.fillRect(0, 0, px, py);
            g.setColor(new Color(0x222937));
            g.fillRect(0, 0, px, HEADER);
            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 25));
            g.drawString(branch.getName() + "   /   " + mode.label, 24, 33);
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 19));
            g.setColor(NODE);
            g.drawString(String.format(Locale.ROOT, "%d nodes   %d edges   %dx%d (%.2f)   min centers %.1f",
                    layout.points.size(), edges.size(), width, height, (double) width / height, spacing), 510, 33);
            g.drawString(String.format(Locale.ROOT, "avg / p95 / max   %.1f / %.1f / %.1f     >160  %d    >210  %d    >220  %d",
                    mean, p95, max, over160, red, over220), 24, 67);
            g.setColor(CYAN);
            g.drawString("100%  " + full + "     45%  " + zoomedOut, px - 300, 67);

            g.translate((px - w * scale) / 2 - left * scale, HEADER + PAD - top * scale);
            g.scale(scale, scale);
            for (Edge edge : edges) {
                g.setColor(edge.length > 210 ? LONG : edge.length > 115 ? WARNING : SHORT);
                g.setStroke(new BasicStroke(edge.length > 210 ? 2.3f : edge.length > 115 ? 1.8f : 1.4f));
                g.draw(new Line2D.Double(edge.a.x(), edge.a.y(), edge.b.x(), edge.b.y()));
            }
            g.setStroke(new BasicStroke(2));
            for (SkillNode node : branch.getNodes()) {
                Point p = layout.points.get(node);
                boolean root = true, external = false;
                for (SkillNode parent : node.parents) {
                    if (parent == null) continue;
                    if (parent.branch == branch) root = false;
                    else external = true;
                }
                g.setColor(new Color(0x0C101A));
                g.fill(new Rectangle2D.Double(p.x() - 11, p.y() - 11, 22, 22));
                g.setColor(root ? ROOT : degree.getOrDefault(node, 0) >= 4 ? HUB : NODE);
                g.draw(new Rectangle2D.Double(p.x() - 12, p.y() - 12, 24, 24));
                if (external) {
                    g.setColor(new Color(0xDE9AFB));
                    g.fill(new Rectangle2D.Double(p.x() + 5, p.y() - 9, 4, 4));
                }
            }
            g.translate(start.x(), start.y());
            g.setColor(new Color(77, 232, 255, 155));
            g.setStroke(new BasicStroke(1));
            g.drawLine(-18, 0, 18, 0);
            g.drawLine(0, -18, 0, 18);
            viewport(g, 649, 353, true, scale);
            viewport(g, 292, 159, false, scale);
        } finally {
            g.dispose();
        }
        ImageIO.write(image, "png", file.toFile());
    }

    private void viewport(Graphics2D g, int w, int h, boolean dashed, double scale) {
        double x = -w / 2.0, y = -h / 2.0;
        g.setColor(CYAN);
        g.setStroke(dashed ? new BasicStroke(1.35f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                10, new float[]{6, 4}, 0) : new BasicStroke(1.6f));
        g.draw(new Rectangle2D.Double(x, y, w, h));
        String label = "Basic Book " + (dashed ? "45%" : "100%") + " (" + w + "x" + h + ")";
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18).deriveFont((float) (18 / scale)));
        double width = g.getFontMetrics().stringWidth(label) + 8 / scale;
        // Pick the least crowded label position along either horizontal edge.
        Rectangle2D best = null;
        int fewest = Integer.MAX_VALUE;
        for (int side : new int[]{-1, 1}) {
            for (int i = 0; i <= 10; i++) {
                Rectangle2D box = new Rectangle2D.Double(x + (w - width) * i / 10,
                        side < 0 ? y - 26 / scale : -y + 1 / scale, width, 25 / scale);
                int hits = 0;
                for (Point p : layout.points.values()) {
                    if (box.intersects(p.x() - layout.start.x() - 13, p.y() - layout.start.y() - 13, 26, 26)) hits++;
                }
                if (hits < fewest) {
                    best = box;
                    fewest = hits;
                }
            }
        }
        g.setColor(new Color(0xDF161922, true));
        g.fill(best);
        g.setColor(CYAN);
        g.drawString(label, (float) (best.getX() + 4 / scale), (float) (best.getY() + 19 / scale));
    }
}
