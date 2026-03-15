package me.souprpk.utils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.HashMap;

public class JavaVersion {
    HashMap<Integer, String> versions;

    public JavaVersion(){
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
                parse(line);
//                System.out.println(line);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

//        System.out.println(versions);
    }

    private void parse(String java){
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

        if(Integer.parseInt(version[0]) == 1){
            versions.put(Integer.parseInt(version[1]), java);
            return;
        }

        versions.put(Integer.parseInt(version[0]), java);
    }

    public HashMap<Integer, String> getVersions(){
        return versions;
    }

}
