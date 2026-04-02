package me.souprpk.utils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.HashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class JavaVersionCollector {
    /**
     *      Class file format version, for 1.0 and 1.1 it's 45, for Java 8 it's 52, etc...
     */
    private static final int JAVA_CLASS_FORMAT_VERSION_ADD = 44;

    HashMap<Integer, String> versions;

    public JavaVersionCollector(){
        String[] command = {"cmd.exe", "/c", "where", "java"};
        if(OsUtils.isLinux())
            command = new String[]{"/bin/bash", "-c", "which", "-a", "java"};

        Process process;
        BufferedReader reader;

        versions = new HashMap<>();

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
        String buffer = java.replace("\\", "/");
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
            versions.put(versionToClassFormat(version[1]), java);
            return;
        }

        // any other java ex. 21.0.8_2
        versions.put(versionToClassFormat(version[0]), java);
    }

    public int versionToClassFormat(String version){
        return Integer.parseInt(version) + JAVA_CLASS_FORMAT_VERSION_ADD;
    }

    public String classFormatToVersion(int classVersion){
        return String.valueOf(classVersion - JAVA_CLASS_FORMAT_VERSION_ADD);
    }

    public HashMap<Integer, String> getVersions(){
        return versions;
    }

    public boolean hasRequiredJava(int java){
        return versions.containsKey(java);
    }

    public boolean hasRequiredJava(int[] java){
        AtomicBoolean result = new AtomicBoolean(false);
        Arrays.stream(java).forEach(k -> {
            if(versions.containsKey(k))
                result.set(true);
        });

        return result.get();
    }

}
