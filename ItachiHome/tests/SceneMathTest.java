package tv.itachi.home;

public final class SceneMathTest {
    private static int checks;
    private static void check(boolean result, String message) {
        checks++;
        if (!result) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        check(SceneMath.wallpaper(-50) == 0, "negative elapsed time");
        check(SceneMath.wallpaper(299999) == 0, "before five minutes");
        check(SceneMath.wallpaper(300000) == 1, "five minutes");
        check(SceneMath.wallpaper(600000) == 2, "ten minutes");
        check(SceneMath.wallpaper(900000) == 0, "rotation wraps");
        check(SceneMath.wallpaper(3_600_000L) == 0, "app-away interval");
        check(SceneMath.blink(-1) == 0 && SceneMath.blink(280) == 0, "blink rests");
        check(SceneMath.blink(100) == 1, "blink closes fully");
        check(SceneMath.blink(50) == .5f, "blink closing");
        check(SceneMath.blink(190) == .5f, "blink reopening");
        for (int count : new int[]{4, 5, 7, 8, 13}) {
            for (int pos = 0; pos < count; pos++) {
                for (int dir = 0; dir < 4; dir++) {
                    int next = SceneMath.neighbor(pos, dir, count);
                    check(next >= -1 && next < count, "no invalid tile target");
                    if (dir < 2) check(next / 4 == pos / 4, "left/right stays in row");
                    if (dir == 2 && pos < 4) check(next == -1, "dock up goes to top bar");
                    if (dir == 3 && pos + 4 < count) check(next == pos + 4, "down is one row");
                    if (dir == 3 && pos + 4 >= count) check(next == pos, "missing last-row cell stays put");
                }
            }
        }
        System.out.println(checks + " checks passed: wallpaper timing, blink envelope, D-pad boundaries.");
    }
}
