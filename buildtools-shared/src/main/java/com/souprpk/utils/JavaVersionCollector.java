package com.souprpk.utils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

public class JavaVersionCollector {
    /**
     *      Class file format version, for 1.0 and 1.1 it's 45, for Java 8 it's 52, etc...
     */
    private static final int JAVA_CLASS_FORMAT_VERSION_ADD = 44;

    Map<Integer, String> javaVersions = new HashMap<>();;

    public JavaVersionCollector(){
        // getting the jvms is fast enough to just not care about cache
        // so get it via windows commands
        String[] command = {OsUtils.getCmd(), OsUtils.getExecuteArg(), "where", "java"};
        if(OsUtils.isLinux())
            command = new String[]{OsUtils.getCmd(), OsUtils.getExecuteArg(), "which", "-a", "java"};

        Process process;
        BufferedReader reader;

        try {
            process = new ProcessBuilder(command).start();
            reader = new BufferedReader(new InputStreamReader(process.getInputStream()));

            String line = null;
            while((line = reader.readLine()) != null){
                parsePath(line);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void parsePath(String java){
        // regex doesn't like Windows separators
        java = java.replace("\\", "/");
        String buffer = java;
        String[] output = buffer.split("/");

        // get the java version part - third place from the end
        // example: C:\Program Files\Amazon Corretto\jdk17.0.18_9\bin\java.exe
        buffer = output[output.length - 3];

        // get rid of jdk and jre at the beginning
        // and finally parse the version
        buffer = buffer.substring(3);
        String[] version = buffer.split("\\.");

        // java 1.x case
        if(Integer.parseInt(version[0]) == 1){
//            versions.put(Integer.parseInt(version[1]), java);
            javaVersions.put(versionToClassFormat(version[1]), java);
            return;
        }

        // any other java ex. 21.0.8_2
        javaVersions.put(versionToClassFormat(version[0]), java);
    }

    public int versionToClassFormat(String version){
        return Integer.parseInt(version) + JAVA_CLASS_FORMAT_VERSION_ADD;
    }

    public String classFormatToVersion(int classVersion){
        return String.valueOf(classVersion - JAVA_CLASS_FORMAT_VERSION_ADD);
    }

    public Map<Integer, String> getJavaVersions(){
        return javaVersions;
    }

    public boolean hasRequiredJava(int java){
        return javaVersions.containsKey(java);
    }

    public boolean hasRequiredJava(int[] java){
        AtomicBoolean result = new AtomicBoolean(false);
        Arrays.stream(java).forEach(k -> {
            if(javaVersions.containsKey(k))
                result.set(true);
        });

        return result.get();
    }

    public String getRequiredJavaPath(int[] java){

        for(int i : java){
            if(javaVersions.containsKey(i))
                return javaVersions.get(i);
        }

        throw new RuntimeException("Path for java version not found.");
    }

}
