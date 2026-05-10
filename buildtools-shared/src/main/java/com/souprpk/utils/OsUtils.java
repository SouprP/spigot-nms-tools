package com.souprpk.utils;

public class OsUtils {
    private static final String OS_NAME = System.getProperty("os.name").toLowerCase();

    public static boolean isWindows(){
        return OS_NAME.contains("win");
    }

    public static boolean isLinux(){
        return OS_NAME.contains("linux");
    }

    public static String formatStringLength(String s, int length) {
        while (s.length() < length) {
            s += " ";
        }
        return s.substring(0, length);
    }

    public static String getCmd(){
        if(isWindows())
            return System.getenv("ComSpec");

        // linux and mac default
        return "/bin/sh";
    }

    public static String getExecuteArg(){
        if(isWindows())
            return "/c";

        return "-c";
    }

}
