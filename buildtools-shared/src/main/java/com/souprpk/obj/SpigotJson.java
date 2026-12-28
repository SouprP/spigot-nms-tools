package com.souprpk.obj;

import java.util.HashMap;
import java.util.Map;

public class SpigotJson {
    private String name;
    private String description;
    private Map<String, String> refs = new HashMap<>();
    private int toolsVersion;
    private int[] javaVersions;

    public String getCraftBukkitCommit() {
        return refs != null ? refs.get("CraftBukkit") : null;
    }

    public int[] getSupportedJavaVersions() {
        // 52 is the class file version for Java 8
        if (javaVersions == null || javaVersions.length == 0)
            return new int[]{52};

        return javaVersions;
    }
}
