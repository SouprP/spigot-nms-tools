package me.souprpk.utils;

public class OsUtils {
    private static final String OS_NAME = System.getProperty("os.name").toLowerCase();

    public static boolean isWindows(){
        return OS_NAME.contains("win");
    }

    public static boolean isLinux(){
        return OS_NAME.contains("linux");
    }

}
