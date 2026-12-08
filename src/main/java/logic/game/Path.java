package logic.game;

import java.util.List;

/**
 * The stone road balls float along: a list of waypoints from the entrance to the exit.
 */
public class Path {

    private final List<Point> points;

    public Path(List<Point> points) {
        if (points == null || points.size() < 2) {
            throw new IllegalArgumentException("A path needs at least 2 points");
        }
        this.points = List.copyOf(points);
    }

    public Point get(int index) {
        return points.get(index);
    }

    public int size() {
        return points.size();
    }

    public Point getStart() {
        return points.get(0);
    }

    public double totalLength() {
        double sum = 0;
        for (int i = 1; i < points.size(); i++) {
            sum += Math.hypot(points.get(i).x() - points.get(i - 1).x(), points.get(i).y() - points.get(i - 1).y());
        }
        return sum;
    }

    /** Shortest distance from a point to the road. */
    public double distanceToPath(double px, double py) {
        double best = Double.MAX_VALUE;
        for (int i = 1; i < points.size(); i++) {
            best = Math.min(best, distanceToSegment(px, py, points.get(i - 1), points.get(i)));
        }
        return best;
    }

    /** How far along the road (from its start) the road point nearest to (px, py) is. */
    public double project(double px, double py) {
        double best = Double.MAX_VALUE;
        double bestAlong = 0;
        double along = 0;
        for (int i = 1; i < points.size(); i++) {
            Point a = points.get(i - 1);
            Point b = points.get(i);
            double dx = b.x() - a.x();
            double dy = b.y() - a.y();
            double len = Math.hypot(dx, dy);
            double t = len == 0 ? 0 : Math.max(0, Math.min(1, ((px - a.x()) * dx + (py - a.y()) * dy) / (len * len)));
            double d = Math.hypot(px - (a.x() + t * dx), py - (a.y() + t * dy));
            if (d < best) {
                best = d;
                bestAlong = along + t * len;
            }
            along += len;
        }
        return bestAlong;
    }

    /** The road point at the given distance from the start. */
    public Point pointAt(double distance) {
        double left = Math.max(0, distance);
        for (int i = 1; i < points.size(); i++) {
            Point a = points.get(i - 1);
            Point b = points.get(i);
            double len = Math.hypot(b.x() - a.x(), b.y() - a.y());
            if (left <= len || i == points.size() - 1) {
                double t = len == 0 ? 0 : Math.min(1, left / len);
                return new Point(a.x() + (b.x() - a.x()) * t, a.y() + (b.y() - a.y()) * t);
            }
            left -= len;
        }
        return points.get(points.size() - 1);
    }

    private static double distanceToSegment(double px, double py, Point a, Point b) {
        double dx = b.x() - a.x();
        double dy = b.y() - a.y();
        double lengthSq = dx * dx + dy * dy;
        double t = lengthSq == 0 ? 0 : ((px - a.x()) * dx + (py - a.y()) * dy) / lengthSq;
        t = Math.max(0, Math.min(1, t));
        return Math.hypot(px - (a.x() + t * dx), py - (a.y() + t * dy));
    }
}
