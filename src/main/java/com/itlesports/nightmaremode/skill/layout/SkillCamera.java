package com.itlesports.nightmaremode.skill.layout;

/** Camera centre in layout pixels. Mouse offsets and drag distances are in GUI pixels. */
public final class SkillCamera {
    private double x, y;
    private double zoom = 1, target = 1;
    private double anchorX, anchorY;

    public double x() { return x; }
    public double y() { return y; }
    public double zoom() { return zoom; }

    public SkillCamera snapshot() {
        SkillCamera copy = new SkillCamera();
        copy.x = x;
        copy.y = y;
        copy.zoom = copy.target = zoom;
        return copy;
    }

    public void reset(SkillLayout layout) {
        zoom = 1;
        focus(layout.start);
    }

    public void focus(SkillLayout.Point point) {
        target = zoom;
        x = point.x();
        y = point.y();
    }

    public void wheel(double dx, double dy, int direction) {
        anchorX = dx;
        anchorY = dy;
        target = Math.max(0.45, Math.min(1.25, target * Math.pow(1.15, Math.signum(direction))));
    }

    public void advance(SkillLayout layout, double seconds) {
        double next = target + (zoom - target) * Math.exp(-18 * seconds);
        if (Math.abs(next - target) < 0.0001) next = target;
        x += anchorX * (1 / zoom - 1 / next);
        y += anchorY * (1 / zoom - 1 / next);
        zoom = next;
        clamp(layout);
    }

    public void pan(SkillLayout layout, double dx, double dy) {
        x -= dx / zoom;
        y -= dy / zoom;
        clamp(layout);
    }

    private void clamp(SkillLayout layout) {
        // Permit centering even a node at the extreme edge of the layout.
        x = Math.max(layout.minX, Math.min(layout.maxX, x));
        y = Math.max(layout.minY, Math.min(layout.maxY, y));
    }

    public double worldX(double dx) { return x + dx / zoom; }
    public double worldY(double dy) { return y + dy / zoom; }
}
