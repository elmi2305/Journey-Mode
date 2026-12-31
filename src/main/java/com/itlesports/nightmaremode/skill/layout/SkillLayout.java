package com.itlesports.nightmaremode.skill.layout;

import com.itlesports.nightmaremode.skill.SkillNode;

import java.util.List;
import java.util.Map;

/** Coordinates are unscaled pixels. The camera, edges and artwork share the same node anchor. */
public final class SkillLayout {
    public record Point(double x, double y) {}
    /** Open progression lines and curves, or closed island frames. */
    public record Guide(List<Point> path, boolean closed) {
        public Guide { path = List.copyOf(path); }
    }

    public final Map<SkillNode, Point> points;
    public final List<Guide> guides;
    public final Point start;
    public final double minX, maxX, minY, maxY;

    SkillLayout(Map<SkillNode, Point> points, List<Guide> guides, SkillNode root) {
        this.points = Map.copyOf(points);
        this.guides = List.copyOf(guides);
        this.start = points.getOrDefault(root, new Point(0, 0));
        double left = start.x, right = left, top = start.y, bottom = top;
        for (Point point : points.values()) {
            left = Math.min(left, point.x);
            right = Math.max(right, point.x);
            top = Math.min(top, point.y);
            bottom = Math.max(bottom, point.y);
        }
        minX = left;
        maxX = right;
        minY = top;
        maxY = bottom;
    }
}
