package com.souprpk.utils;

public class OsUtils {
    private static final String OS_NAME = System.getProperty("os.name").toLowerCase();

    public static boolean isWindows() {
        return OS_NAME.contains("win");
    }

    public static boolean isLinux() {
        return OS_NAME.contains("linux");
    }

    public static boolean isMac() {
        return OS_NAME.contains("mac");
    }

    public static String formatStringLength(String s, int length) {
        if (s == null)
            s = "";
        return String.format("%-" + length + "s", s);
    }

    public static boolean matchesVersionPrefix(String version, String prefix) {
        if (version == null || prefix == null || prefix.isEmpty())
            return false;
        return version.equals(prefix) || version.startsWith(prefix + ".");
    }

    public static String getCmd() {
        if (isWindows()) {
            String comSpec = System.getenv("ComSpec");
            return comSpec != null ? comSpec : "cmd.exe";
        }

        // linux and mac default
        return "/bin/sh";
    }

    public static String getExecuteArg() {
        if (isWindows())
            return "/c";

        return "-c";
    }

}
