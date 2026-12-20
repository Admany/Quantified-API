package org.admany.quantified.core.common.util;

import java.util.Locale;

public final class RuntimeEnvironment {

    private static final boolean ANDROID = detectAndroid();

    private RuntimeEnvironment() {
    }

    public static boolean isAndroid() {
        return ANDROID;
    }

    public static boolean androidDeveloperToolsAllowed() {
        return !ANDROID || Boolean.getBoolean("quantified.androidDeveloperTools");
    }

    private static boolean detectAndroid() {
        if (containsAndroid(System.getProperty("os.name"))
            || containsAndroid(System.getProperty("os.version"))
            || containsAndroid(System.getProperty("java.vm.name"))) {
            return true;
        }
        if (System.getProperty("pojav.path.minecraft") != null) {
            return true;
        }
        try {
            String launcher = System.getenv("POJAV_LAUNCHER");
            if (launcher != null) {
                return true;
            }
            Class.forName("android.os.Build", false, RuntimeEnvironment.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError | SecurityException ignored) {
            return false;
        }
    }

    private static boolean containsAndroid(String value) {
        return value != null && value.toLowerCase(Locale.ROOT).contains("android");
    }
}
