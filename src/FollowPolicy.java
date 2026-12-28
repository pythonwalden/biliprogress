package cn.huangzhenyang.biliprogress;

final class FollowPolicy {
    static boolean transientView(String cls){
        return cls.startsWith("android.view.") || cls.startsWith("android.widget.")
            || cls.equals("android.app.Dialog") || cls.equals("android.app.AlertDialog");
    }

    static boolean supported(String pkg) {
        return "tv.danmaku.bili".equals(pkg) || "tv.danmaku.bilibilihd".equals(pkg)
            || "com.bilibili.app.in".equals(pkg);
    }

    static String target(String pkg, boolean screenOn, boolean unlocked, boolean allowed) {
        return screenOn && unlocked && allowed && supported(pkg) ? pkg : null;
    }

    // Only wake up when the displayed tenth of a percent can change.
    static long delay(long totalSeconds, long cursorMs, float rate) {
        if (rate <= 0 || totalSeconds <= 0) return 0;
        long next = (((cursorMs / 1000 * 1000 / totalSeconds + 1) * totalSeconds + 999) / 1000) * 1000;
        return Math.max(500, Math.min(30000, (long)Math.ceil((next - cursorMs) / rate)));
    }
}
