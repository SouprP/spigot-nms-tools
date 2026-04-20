package com.souprpk.obj;

import java.util.HashMap;
import java.util.Map;

public class SpigotJson
{
    private String name;
    private String description;
    private Map<String, String> refs = new HashMap<>();
    private int toolsVersion;
    private int[] javaVersions;

    public String getCraftBukkitCommit(){
        return refs.get("CraftBukkit");
    }

    public int[] getSupportedJavaVersions(){
        // 52 is the class file version for Java 8
        int[] defaultVersion = {52};
        if(javaVersions == null)
            return defaultVersion;

        return javaVersions;
    }
}
