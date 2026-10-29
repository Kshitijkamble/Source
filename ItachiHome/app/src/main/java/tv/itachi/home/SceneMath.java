package tv.itachi.home;

/** Geometry and elapsed-time calculations, independent of Android for local tests. */
final class SceneMath {
    static final long ROTATION_MS = 300_000L;
    static int wallpaper(long elapsed) { return (int) (Math.max(0, elapsed) / ROTATION_MS % 3); }
    static float clamp(float x, float min, float max) { return Math.max(min, Math.min(max, x)); }
    static float blink(long since) {
        if (since < 0 || since >= 280) return 0;
        return since < 100 ? since / 100f : (280 - since) / 180f;
    }
    static int neighbor(int position, int direction, int count) {
        if (count <= 0) return -1;
        int row = position / 4, col = position % 4;
        switch (direction) {
            case 0: return col > 0 ? position - 1 : position;
            case 1: return col < 3 && position + 1 < count ? position + 1 : position;
            case 2: return row == 0 ? -1 : position - 4;
            case 3: return position + 4 < count ? position + 4 : position;
            default: return position;
        }
    }
}
