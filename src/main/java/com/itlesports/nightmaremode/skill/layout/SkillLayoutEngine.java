package com.itlesports.nightmaremode.skill.layout;

import com.itlesports.nightmaremode.skill.SkillBranch;
import com.itlesports.nightmaremode.skill.SkillNode;
import com.itlesports.nightmaremode.skill.layout.SkillLayout.Guide;
import com.itlesports.nightmaremode.skill.layout.SkillLayout.Point;

import java.util.*;

import static com.itlesports.nightmaremode.skill.layout.SkillLayoutMode.*;
import static java.lang.Math.*;

/** One cache per book, so a new screen sees the current registry and deferred links. */
public final class SkillLayoutEngine {
    private record Key(SkillBranch branch, SkillLayoutMode mode) {}
    private final Map<Key, SkillLayout> cache = new HashMap<>();

    public SkillLayout layout(SkillBranch branch, SkillLayoutMode mode) {
        return cache.computeIfAbsent(new Key(branch, mode), key -> new Graph(branch.getNodes(), mode).place());
    }

    public SkillLayout layoutAll(List<SkillNode> nodes, SkillLayoutMode mode) {
        SkillLayoutMode effective = mode == CLASSIC ? ORGANIC_SPINE : mode;
        return cache.computeIfAbsent(new Key(null, effective), key -> new Graph(nodes, effective).place());
    }

    private static final double TAU = 2 * PI;

    private static final class Vertex {
        final SkillNode node;
        final List<Vertex> parents = new ArrayList<>(), children = new ArrayList<>(), neighbors = new ArrayList<>();
        final List<Vertex> twigs = new ArrayList<>();
        int depth, rank, size;
        boolean main;
        double angle, order;
        Slot slot;
        double x, y, dx, dy;
        Island island;

        Vertex(SkillNode node) {
            this.node = node;
        }

        // Each BFS subtree owns an angular interval proportional to its population.
        void wedge(double begin, double span) {
            angle = begin + span / 2;
            twigs.sort(Comparator.comparingInt((Vertex v) -> v.size).reversed());
            for (Vertex twig : twigs) {
                double part = span * twig.size / (size - 1);
                twig.wedge(begin, part);
                begin += part;
            }
        }
    }

    /** Candidate centers are separated by construction, even during crossing reduction. */
    private static final class Slot {
        final double x, y, layer;
        final int group;
        int index;
        final List<Slot> nearby = new ArrayList<>();
        Vertex occupant;

        Slot(double x, double y, double layer, int group) {
            this.x = x;
            this.y = y;
            this.layer = layer;
            this.group = group;
        }

        double distance2(Slot other) {
            return square(x - other.x) + square(y - other.y);
        }

        void assign(Vertex v) {
            occupant = v;
            if (v != null) v.slot = this;
        }

        static void swap(Slot a, Slot b) {
            Vertex v = a.occupant;
            a.assign(b.occupant);
            b.assign(v);
        }
    }

    private static double square(double x) {
        return x * x;
    }

    private static final class Graph {
        final SkillLayoutMode mode;
        final List<Vertex> nodes;
        final List<List<Vertex>> components = new ArrayList<>();
        final List<Slot> slots = new ArrayList<>();
        final List<Guide> guides = new ArrayList<>();
        final Random random = new Random(731);
        final boolean flow, tree;
        Vertex core;
        double radiusX, radiusY;
        double[][] linkCosts;

        Graph(List<SkillNode> sourceNodes, SkillLayoutMode mode) {
            this.mode = mode;
            tree = mode == BRANCHING_TREE;
            flow = tree || mode == ORGANIC_SPINE;
            Map<SkillNode, Vertex> graph = new LinkedHashMap<>();
            for (SkillNode node : sourceNodes) graph.put(node, new Vertex(node));
            nodes = new ArrayList<>(graph.values());
            for (Vertex v : nodes) {
                for (SkillNode node : v.node.parents) {
                    Vertex p = graph.get(node);
                    if (p == null) continue;
                    v.parents.add(p);
                    p.children.add(v);
                    v.neighbors.add(p);
                    p.neighbors.add(v);
                }
            }
        }

        SkillLayout place() {
            Map<SkillNode, Point> points = new LinkedHashMap<>();
            if (nodes.isEmpty()) return new SkillLayout(points, guides, null);
            findComponents();
            if (mode == CLASSIC) {
                for (Vertex v : nodes) points.put(v.node, new Point(v.node.displayColumn * 30.0, v.node.displayRow * 30.0));
            } else {
                switch (mode) {
                    case ORGANIC_SPINE, BRANCHING_TREE -> hierarchy();
                    case RADIAL_RINGS -> rings();
                    case SPIRAL_GALAXY -> galaxy();
                    case CLUSTERED_ISLANDS -> islands();
                }
                refine();
                if (flow) tuckSatellites();
                relax();
                for (Vertex v : nodes) points.put(v.node, new Point(v.x, v.y));
            }
            return new SkillLayout(points, guides, core.node);
        }

        private void findComponents() {
            Set<Vertex> seen = new HashSet<>();
            for (Vertex v : nodes) {
                if (seen.contains(v)) continue;
                List<Vertex> part = bfs(v);
                seen.addAll(part);
                components.add(part);
            }
            components.sort(Comparator.<List<Vertex>>comparingInt(List::size).reversed());
            // Prefer well-connected hubs close to the whole component, including join nodes.
            for (int i = 0; i < components.size(); i++) {
                List<Vertex> part = components.get(i);
                Vertex center = part.get(0);
                int best = Integer.MAX_VALUE;
                for (Vertex v : part) {
                    int cost = -part.size() * min(6, v.neighbors.size()) / 10;
                    for (Vertex u : bfs(v)) cost += u.depth;
                    if (cost < best) {
                        best = cost;
                        center = v;
                    }
                }
                components.set(i, bfs(center));
                part = components.get(i);
                for (int j = part.size() - 1; j >= 0; j--) {
                    Vertex v = part.get(j);
                    v.size = 1;
                    for (Vertex twig : v.twigs) v.size += twig.size;
                }
                center.wedge(-PI, TAU);
            }
            core = components.get(0).get(0);
            for (Vertex v : components.get(0)) v.main = true;
        }

        private List<Vertex> bfs(Vertex root) {
            List<Vertex> queue = new ArrayList<>();
            Set<Vertex> seen = new HashSet<>();
            seen.add(root);
            root.depth = 0;
            queue.add(root);
            for (int i = 0; i < queue.size(); i++) {
                Vertex v = queue.get(i);
                v.twigs.clear();
                for (Vertex u : v.neighbors) {
                    if (!seen.add(u)) continue;
                    u.depth = v.depth + 1;
                    v.twigs.add(u);
                    queue.add(u);
                }
            }
            return queue;
        }

        private void hierarchy() {
            int nx = (int) ceil(sqrt(nodes.size() * (tree ? 1.95 : 1.55)));
            int ny = (int) ceil(nodes.size() * 1.0 / nx);
            int ranks = tree ? ny : nx, breadth = tree ? nx : ny;
            radiusX = nx * (tree ? 17 : 21);
            radiusY = ny * (tree ? 21 : 17);
            for (int i = -ranks / 2 - 2; i <= ranks / 2 + 2; i++) {
                double wave = tree ? 0 : 13 * sin(i * .64);
                double extent = (breadth / 2 + 2) * 34;
                guides.add(new Guide(List.of(at(i, wave - extent), at(i, wave + extent)), false));
                for (int j = -breadth / 2 - 2; j <= breadth / 2 + 2; j++) {
                    Point p = at(i, wave + j * 34);
                    slots.add(new Slot(p.x(), p.y(), i, 0));
                }
            }

            for (List<Vertex> part : components) {
                List<List<Vertex>> levels = rank(part);
                Slot anchor = nearest(0, 0);
                double step = min(1, (ranks - 1.0) / max(1, levels.size() - 1));
                for (List<Vertex> level : levels) {
                    for (Vertex v : level) {
                        Point p = at((v.rank - (levels.size() - 1) * .5) * step, v.order * 34);
                        nearest(anchor.x + p.x(), anchor.y + p.y()).assign(v);
                    }
                }
            }
        }

        private Point at(double rank, double offset) {
            return tree ? new Point(offset, rank * 42) : new Point(rank * 42, offset);
        }

        private List<List<Vertex>> rank(List<Vertex> part) {
            List<Vertex> sorted = new ArrayList<>();
            Set<Vertex> seen = new HashSet<>();
            for (Vertex v : part) visit(v, seen, sorted);
            // Latest feasible rank for ancestors with slack, then pull free leaves back.
            for (int i = sorted.size() - 1; i >= 0; i--) {
                Vertex v = sorted.get(i);
                if (!v.children.isEmpty()) {
                    int limit = Integer.MAX_VALUE;
                    for (Vertex u : v.children) limit = min(limit, u.rank - 1);
                    v.rank = max(v.rank, limit);
                }
            }
            List<List<Vertex>> levels = new ArrayList<>();
            for (Vertex v : sorted) {
                if (v.children.isEmpty()) {
                    v.rank = 0;
                    for (Vertex p : v.parents) v.rank = max(v.rank, p.rank + 1);
                }
                while (levels.size() <= v.rank) levels.add(new ArrayList<>());
                levels.get(v.rank).add(v);
                v.order = v.angle;
            }
            for (int sweep = 0; sweep < 8; sweep++) {
                boolean down = sweep % 2 == 0;
                for (int i = 0; i < levels.size(); i++) {
                    List<Vertex> level = levels.get(down ? i : levels.size() - 1 - i);
                    for (Vertex v : level) {
                        List<Vertex> adjacent = down ? v.parents : v.children;
                        double sum = 0;
                        for (Vertex u : adjacent) sum += u.order;
                        if (!adjacent.isEmpty()) v.order = sum / adjacent.size();
                    }
                    level.sort(Comparator.comparingDouble(v -> v.order));
                    for (int j = 0; j < level.size(); j++) level.get(j).order = j - (level.size() - 1) * .5;
                }
            }
            return levels;
        }

        private void visit(Vertex v, Set<Vertex> seen, List<Vertex> sorted) {
            if (!seen.add(v)) return;
            for (Vertex p : v.parents) {
                visit(p, seen, sorted);
                v.rank = max(v.rank, p.rank + 1);
            }
            sorted.add(v);
        }

        private Slot nearest(double x, double y) {
            Slot best = null;
            double dist = Double.POSITIVE_INFINITY;
            for (Slot slot : slots) {
                if (slot.occupant != null) continue;
                double d = square(slot.x - x) + square(slot.y - y);
                if (d < dist) {
                    dist = d;
                    best = slot;
                }
            }
            return best;
        }

        private void rings() {
            slots.add(new Slot(0, 0, 0, 0));
            for (int layer = 1; slots.size() < nodes.size(); layer++) {
                int count = layer * 6;
                double r = layer * 41;
                List<Point> ring = new ArrayList<>();
                for (int j = 0; j <= 120; j++) ring.add(polar(r, TAU * j / 120));
                guides.add(new Guide(ring, false));
                for (int j = 0; j < count; j++) {
                    Point p = polar(r, TAU * (j + .37 * layer) / count);
                    slots.add(new Slot(p.x(), p.y(), layer, 0));
                }
            }
            seedPolar();
        }

        private Point polar(double r, double angle) {
            return new Point(r * cos(angle), r * sin(angle));
        }

        private void galaxy() {
            int arms = 3;
            double pitch = arms * 162 / TAU;
            slots.add(new Slot(0, 0, 0, -1));
            List<Point> spine = new ArrayList<>();
            double r = 0;
            while (slots.size() < nodes.size()) {
                double angle = r / pitch;
                spine.add(polar(r, angle));
                // Sample the backbone and its parallel curves at equal arc distances.
                for (int lane : new int[]{0, -1, 1}) {
                    // Taper each tip to a single trailing chain.
                    if (lane != 0 && (r < 65 || slots.size() >= nodes.size() * .93)) continue;
                    double normal = angle + atan2(r, pitch) - PI / 2;
                    double x = r * cos(angle) + lane * 38 * cos(normal);
                    double y = r * sin(angle) + lane * 38 * sin(normal);
                    Slot candidate = new Slot(x, y, r / 39, 0);
                    boolean clear = true;
                    for (Slot s : slots) {
                        if (s.distance2(candidate) < square(38)) {
                            clear = false;
                            break;
                        }
                    }
                    if (clear) {
                        for (int arm = 0; arm < arms; arm++) {
                            double a = TAU * arm / arms;
                            slots.add(new Slot(x * cos(a) - y * sin(a), y * cos(a) + x * sin(a), r / 39, arm));
                        }
                    }
                }
                r += 2 / hypot(1, r / pitch);
            }
            for (int arm = 0; arm < arms; arm++) {
                List<Point> curve = new ArrayList<>();
                double a = TAU * arm / arms;
                for (Point p : spine) curve.add(new Point(p.x() * cos(a) - p.y() * sin(a),
                        p.y() * cos(a) + p.x() * sin(a)));
                guides.add(new Guide(curve, false));
            }
            seedPolar();
        }

        private void seedPolar() {
            slots.get(0).assign(core);
            for (List<Vertex> part : components) {
                Slot center = part.get(0) == core ? core.slot : nearest(0, 0);
                for (Vertex v : part) {
                    if (v == core) continue;
                    double angle = v.angle;
                    if (mode == SPIRAL_GALAXY) angle += v.depth * .44;
                    Point p = polar(v.depth * 39, angle);
                    nearest(center.x + p.x(), center.y + p.y()).assign(v);
                }
            }
        }

        private void islands() {
            List<Island> pending = new ArrayList<>();
            for (List<Vertex> part : components) {
                if (part.size() <= 24) {
                    pending.add(new Island(part));
                    continue;
                }
                // A star cannot be split into small communities without cutting
                // most of its spokes. Keep the hub and its direct neighbors together.
                List<Island> pieces = new ArrayList<>();
                for (Vertex v : part) {
                    if (v.neighbors.size() < 20 || v.island != null) continue;
                    Island star = new Island(List.of(v));
                    for (Vertex u : v.neighbors) if (u.island == null) star.add(u);
                    pieces.add(star);
                }
                for (Vertex v : part) if (v.island == null) pieces.add(new Island(List.of(v)));
                // Agglomerate across strong cuts first. A bridge between two large
                // communities is cheaper to leave outside than several shared links.
                while (true) {
                    double best = 0;
                    Island first = null, second = null;
                    for (Island a : pieces) {
                        for (Island b : pieces) b.shared = 0;
                        for (Vertex v : a.members) {
                            for (Vertex u : v.neighbors) u.island.shared++;
                        }
                        for (Island b : pieces) {
                            if (a == b || b.shared == 0) continue;
                            int larger = max(a.members.size(), b.members.size());
                            int smaller = min(a.members.size(), b.members.size());
                            if (larger + smaller > 24 && !(larger > 24 && smaller <= 3)) continue;
                            double affinity = b.shared / sqrt(a.members.size() * b.members.size());
                            if (affinity > best) {
                                best = affinity;
                                first = a;
                                second = b;
                            }
                        }
                    }
                    if (first == null) break;
                    for (Vertex v : second.members) first.add(v);
                    pieces.remove(second);
                }
                pending.addAll(pieces);
            }

            List<Island> placed = new ArrayList<>();
            while (!pending.isEmpty()) {
                Island next = core.island;
                if (!placed.isEmpty()) {
                    int best = -1;
                    for (Island island : pending) {
                        int priority = island.members.size();
                        for (Island other : placed) priority += 30 * island.links(other);
                        if (priority > best) {
                            best = priority;
                            next = island;
                        }
                    }
                }
                next.pack(placed);
                pending.remove(next);
                placed.add(next);
                next.populate(slots, guides, placed.size());
            }
        }

        // A fixed seed makes local moves repeatable on every book open. Use whole
        // slots, including vacant ones, so resolving one conflict never creates an overlap.
        private void refine() {
            linkCosts = new double[slots.size()][slots.size()];
            int index = 0;
            for (Slot a : slots) {
                a.index = index++;
                for (Slot b : slots) {
                    if (a == b || a.distance2(b) > 132 * 132) continue;
                    if (mode == CLUSTERED_ISLANDS && a.group != b.group) continue;
                    a.nearby.add(b);
                }
            }
            int iterations = 420 * nodes.size();
            for (int i = 0; i < iterations; i++) {
                Vertex v = nodes.get(random.nextInt(nodes.size()));
                Slot a = v.slot;
                if (a.nearby.isEmpty()) continue;
                Slot b = a.nearby.get(random.nextInt(a.nearby.size()));
                if (!flow && mode != CLUSTERED_ISLANDS && (v == core || b.occupant == core)) continue;
                Vertex u = b.occupant;
                double old = cost(v, u) + cost(u, null);
                Slot.swap(a, b);
                double delta = cost(v, u) + cost(u, null) - old;
                double temperature = 4.2 * square(1.0 - (double) i / iterations);
                if (delta > 0 && random.nextDouble() >= exp(-delta / temperature)) Slot.swap(a, b);
            }
        }

        // A disconnected chain can be stuck outside the crown if moving one
        // vertex would stretch a link. Slide the whole shape into a free pocket.
        private void tuckSatellites() {
            for (int i = 1; i < components.size(); i++) {
                List<Vertex> part = components.get(i);
                if (part.size() > 8) continue;
                Slot origin = part.get(0).slot;
                double best = Double.POSITIVE_INFINITY;
                int shift = 0;
                // Every rank has the same number of slots, in transverse order.
                candidates:
                for (Slot target : slots) {
                    int delta = target.index - origin.index;
                    double score = 0;
                    for (Vertex v : part) {
                        int j = v.slot.index + delta;
                        if (j < 0 || j >= slots.size()) continue candidates;
                        Slot s = slots.get(j);
                        if (s.layer - v.slot.layer != target.layer - origin.layer) continue candidates;
                        if (s.occupant != null && !part.contains(s.occupant)) continue candidates;
                        score += square(s.x / radiusX) + square(s.y / radiusY);
                    }
                    if (score < best) {
                        best = score;
                        shift = delta;
                    }
                }
                for (Vertex v : part) v.slot.occupant = null;
                for (Vertex v : part) slots.get(v.slot.index + shift).assign(v);
            }
        }

        private double cost(Vertex v, Vertex skip) {
            if (v == null) return 0;
            Slot a = v.slot;
            double score = 0;
            if (flow) {
                score = 1.8 * (square(a.x / radiusX) + square(a.y / radiusY));
                if (v == core) score *= 4;
            } else if (mode != CLUSTERED_ISLANDS) {
                score = .13 * square(a.layer);
                if (v.main) score += .34 * square(a.layer - v.depth);
                if (mode == SPIRAL_GALAXY && v.main) score += .22 * square(a.layer);
            }
            for (int i = 0; i < v.parents.size(); i++) {
                Vertex p = v.parents.get(i);
                if (p != skip) score += link(p.slot, a);
            }
            for (int i = 0; i < v.children.size(); i++) {
                Vertex c = v.children.get(i);
                if (c != skip) score += link(a, c.slot);
            }
            return score;
        }

        private double link(Slot a, Slot b) {
            double cached = linkCosts[a.index][b.index];
            if (cached != 0) return cached;
            double d2 = a.distance2(b);
            double score = d2 / 1600;
            // Length alone misses a straight link running directly under a third icon.
            if (d2 > 62 * 62 && d2 < 180 * 180) {
                double dx = b.x - a.x, dy = b.y - a.y;
                for (int i = 0; i < a.nearby.size(); i++) {
                    Slot s = a.nearby.get(i);
                    if (s == b) continue;
                    double x = s.x - a.x, y = s.y - a.y;
                    double projection = x * dx + y * dy;
                    if (projection <= 0 || projection >= d2) continue;
                    double distance = square(x * dy - y * dx) / d2;
                    if (distance < 256) score += 3 * (1 - distance / 256);
                }
            }
            if (d2 > 140 * 140) score += 12 * square((sqrt(d2) - 140) / 40);
            if (flow) {
                double advance = b.layer - a.layer;
                if (advance < 1) score += advance == 0 ? 4 : 11 - 2 * advance;
            } else if (mode == SPIRAL_GALAXY && a.group != b.group && a.group >= 0 && b.group >= 0) {
                score += 6 + .28 * square(min(a.layer, b.layer));
            }
            linkCosts[a.index][b.index] = score;
            return score;
        }

        // Relax in world space after the discrete sweeps. Push a line and an
        // unrelated icon apart, distributing the reaction between its endpoints.
        private void relax() {
            for (Vertex v : nodes) {
                v.x = v.slot.x;
                v.y = v.slot.y;
            }
            for (int pass = 0; pass < 24; pass++) {
                for (Vertex v : nodes) {
                    v.dx = (v.slot.x - v.x) * .13;
                    v.dy = (v.slot.y - v.y) * .13;
                }
                for (Vertex a : nodes) {
                    for (Vertex b : a.children) separate(a, b);
                }
                for (Vertex v : nodes) {
                    if (v == core && (mode == RADIAL_RINGS || mode == SPIRAL_GALAXY)) continue;
                    double limit = mode == CLUSTERED_ISLANDS ? 4 : 10;
                    double step = min(1, 3 / hypot(v.dx, v.dy));
                    for (int i = 0; i < 5; i++, step *= .5) {
                        double x = v.x + step * v.dx, y = v.y + step * v.dy;
                        if (square(x - v.slot.x) + square(y - v.slot.y) > limit * limit) continue;
                        if (!clear(v, x, y)) continue;
                        v.x = x;
                        v.y = y;
                        break;
                    }
                }
            }
        }

        private boolean clear(Vertex v, double x, double y) {
            for (Slot s : v.slot.nearby) {
                Vertex u = s.occupant;
                if (u == null) continue;
                double dx = abs(u.x - x), dy = abs(u.y - y);
                if (max(dx, dy) < 27 || dx * dx + dy * dy < 31 * 31) return false;
            }
            return true;
        }

        private void separate(Vertex a, Vertex b) {
            double dx = b.x - a.x, dy = b.y - a.y;
            double d2 = dx * dx + dy * dy;
            if (d2 < 48 * 48) return;
            double length = sqrt(d2);
            if (length > 130) {
                double pull = (length - 130) * .08 / length;
                a.dx += dx * pull;
                a.dy += dy * pull;
                b.dx -= dx * pull;
                b.dy -= dy * pull;
            }
            for (Vertex v : nodes) {
                if (v == a || v == b) continue;
                double x = v.x - a.x, y = v.y - a.y;
                double t = (x * dx + y * dy) / d2;
                if (t <= 0 || t >= 1) continue;
                double offset = (y * dx - x * dy) / length;
                double clearance = 14 * (abs(dx) + abs(dy)) / length;
                if (abs(offset) >= clearance) continue;
                double push = copySign((clearance - abs(offset)) * .42 / length, offset);
                v.dx -= dy * push;
                v.dy += dx * push;
                a.dx += dy * push * (1 - t);
                a.dy -= dx * push * (1 - t);
                b.dx += dy * push * t;
                b.dy -= dx * push * t;
            }
        }
    }

    private static final class Island {
        final List<Vertex> members = new ArrayList<>();
        int x, y, w, h, shared;

        Island(List<Vertex> part) {
            for (Vertex v : part) add(v);
        }

        void add(Vertex v) {
            members.add(v);
            v.island = this;
        }

        int links(Island other) {
            int count = 0;
            for (Vertex v : members) {
                for (Vertex u : v.neighbors) if (u.island == other) count++;
            }
            return count;
        }

        // Half-cell coordinates let adjacent islands stagger by a single gutter.
        void pack(List<Island> placed) {
            int n = members.size(), limit = 0;
            int[] bridges = new int[placed.size()];
            for (int i = 0; i < placed.size(); i++) {
                Island b = placed.get(i);
                bridges[i] = links(b);
                limit = max(limit, max(abs(b.x) + b.w, abs(b.y) + b.h));
            }
            double best = Double.POSITIVE_INFINITY;
            for (int cols = 1; cols <= n; cols++) {
                int rows = (n + cols - 1) / cols;
                if (max(cols, rows) > 2 * min(cols, rows) + 1) continue;
                for (int cx = -limit - cols; cx <= limit + cols; cx++) {
                    for (int cy = -limit - rows; cy <= limit + rows; cy++) {
                        double score = square(cx) / 1.5 + square(cy) * 1.5 + 5 * (cols * rows - n)
                                + .8 * square(cols - rows);
                        if (score >= best) continue;
                        for (int i = 0; i < placed.size(); i++) {
                            Island b = placed.get(i);
                            int dx = cx - b.x, dy = cy - b.y;
                            if (abs(dx) <= cols + b.w && abs(dy) <= rows + b.h) {
                                score = Double.POSITIVE_INFINITY;
                                break;
                            }
                            score += 2.5 * bridges[i] * (dx * dx + dy * dy);
                        }
                        if (score < best) {
                            best = score;
                            x = cx;
                            y = cy;
                            w = cols;
                            h = rows;
                        }
                    }
                }
            }
        }

        void populate(List<Slot> slots, List<Guide> guides, int group) {
            int i = 0;
            for (int col = 0; col < w; col++) {
                for (int row = 0; row < h; row++) {
                    Slot s = new Slot(17 * (x - w + 1 + 2 * col), 17 * (y - h + 1 + 2 * row), 0, group);
                    slots.add(s);
                    if (i < members.size()) s.assign(members.get(i++));
                }
            }
            List<Point> frame = new ArrayList<>();
            for (int corner = 0; corner < 4; corner++) {
                int cx = 17 * x + (corner == 0 || corner == 3 ? 1 : -1) * (17 * w - 7);
                int cy = 17 * y + (corner < 2 ? 1 : -1) * (17 * h - 7);
                for (int k = 0; k <= 6; k++) {
                    double a = (corner + k / 6.0) * TAU / 4;
                    frame.add(new Point(cx + 9 * cos(a), cy + 9 * sin(a)));
                }
            }
            guides.add(new Guide(frame, true));
        }
    }
}
