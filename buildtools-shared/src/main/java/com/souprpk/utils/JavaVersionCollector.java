package com.souprpk.utils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class JavaVersionCollector {
    /**
     *      Class file format version, for 1.0 and 1.1 it's 45, for Java 8 it's 52, etc...
     */
    private static final int JAVA_CLASS_FORMAT_VERSION_ADD = 44;

    Map<Integer, String> javaVersions = new HashMap<>();;

    public JavaVersionCollector(){
        // getting the jvms is fast enough to just not care about cache
        // also the user could have installed new jvms
        // so rescan them
        String[] command = {OsUtils.getCmd(), OsUtils.getExecuteArg(), "where", "java"};
        if(OsUtils.isLinux())
            command = new String[]{"update-alternatives", "--list", "java"};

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

    private void parsePath(String path){
        // captures the java version number regardless of operating system
        // tested only for OpenJDK / Amazon Corretto
        Pattern pattern = Pattern.compile("(?i)(?:java-|jdk|jre)(?:1\\.)?(\\d+)(?:\\.\\d+)*(?:_\\d+)?");
        Matcher m = pattern.matcher(path);

        if (m.find()) {
            javaVersions.put(versionToClassFormat(m.group(1)), path);
        }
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
