package com.souprpk.build;

import com.souprpk.enums.VersionParseType;
import com.souprpk.obj.CacheJson;
import com.souprpk.obj.MinecraftVersion;
import com.souprpk.utils.JavaVersionCollector;
import com.souprpk.utils.OsUtils;
import com.souprpk.utils.SpigotVersionCollector;
import com.souprpk.utils.SystemSetup;

import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BinaryOperator;
import java.util.stream.Collectors;

public class BuildThreadPool {
    private static final int SYSTEM_THREAD_COUNT = Runtime.getRuntime().availableProcessors();
    private static final String CMD_COMPILE_CHANGED = "--compile-if-changed";
    private static final String CMD_MOJANG_REMAPPED = "--remapped";
    private static final String BUILDTOOLS_JAR = "../BuildTools.jar";

    private final List<MinecraftVersion> completedVersions = Collections.synchronizedList(new ArrayList<>());
    private final ExecutorService service;

    public BuildThreadPool(BuildInfo buildInfo, int threadCount, String outputFolder) {
        if(threadCount == -1)
            threadCount = SYSTEM_THREAD_COUNT;

        // setup thread pool and build info
        service = Executors.newFixedThreadPool(threadCount);

//        buildInfo.getBuildVersions().forEach(v ->
//                System.out.println(v.getVersion())
//        );
//
//        System.out.println("DENIED VERSION!!!!!!!!!!!!!!!\n");
//        buildInfo.getDeniedVersions().forEach(v ->
//                System.out.println(v.getVersion())
//        );
//
//        if(true)
//            return;

        // add tasks
        AtomicInteger completed = new AtomicInteger(0);
        buildInfo.getBuildVersions().forEach(build -> {
            service.submit(() -> {
                ProcessBuilder builder = new ProcessBuilder();

                // create a folder for each build process
                File folder = Paths.get(outputFolder, build.getVersion()).toFile();
                folder.mkdirs();

                // environment setup
                Map<String, String> env = builder.environment();
                builder.directory(folder);

                // get the windows PATH environment for ProcessBuilder
                String pathKey = env.containsKey("Path") ? "Path" : "PATH";
                String currentPath = env.getOrDefault(pathKey, "");


                String mavenBin = Paths.get(outputFolder).toAbsolutePath()
                        + File.separator + SystemSetup.MAVEN_FOLDER
                        + File.separator + "bin";

                String gitBin = Paths.get(outputFolder).toAbsolutePath()
                        + File.separator + SystemSetup.PORTABLE_FOLDER
                        + File.separator + "bin";

                // without this maven won't get noticed during the compilation process
                String mavenHome = Paths.get(outputFolder,SystemSetup.MAVEN_FOLDER).toAbsolutePath().toString();
                builder.environment().put("MAVEN_HOME", mavenHome);
                builder.environment().put("M2_HOME", mavenHome);

                // update the PATH variable for ProcessBuilder
                String newPath = mavenBin + File.pathSeparator + gitBin + File.pathSeparator + currentPath;
                builder.environment().put(pathKey, newPath);

                // there are is no mojang mappings compilation for versions below 1.17
                // version higher than 1.21 (ex. 26.1), are not obfuscated anymore
                MinecraftVersion v17 = new MinecraftVersion("1.17", null, null);
                MinecraftVersion v21 = new MinecraftVersion("1.21.11", null, null);

                boolean compileMappings = false;
                if(build.compareTo(v17) >= 0 && build.compareTo(v21) <= 0)
                    compileMappings = true;

//                builder.command(
//                        buildInfo.getJvm().getRequiredJavaPath(build.getJavaVersions()),
//                        // "-Xms256m",
//                        // "-Xmx512m",
//                        "-jar",
//                        BUILDTOOLS_JAR,
//                        "--rev",
//                        build.getVersion(),
//                        CMD_COMPILE_CHANGED,
//                        compileMappings ? CMD_MOJANG_REMAPPED : ""
//                );

                builder.command(
                  "cmd.exe",
                  "/c",
                  "echo",
                  build.getVersion()
                );

                // no need for making the console non-readable
                // if it errors, there is nothing we can do....
//                 builder.inheritIO();
                try {
                    Process process = builder.start();
                    process.waitFor();

                    completed.incrementAndGet();
                    completedVersions.add(build);
//                    System.out.println(
//                            OsUtils.formatStringLength(completed.get() + " / " + buildInfo.getBuildVersions().size(), 8)
//                            + "-> compiled: "
//                            + OsUtils.formatStringLength(build.getVersion(), 10)
//                            + "(" + build.getNmsVersion() + ")"
//                    );
                } catch (IOException | InterruptedException e) {
                    throw new RuntimeException(e);
                }
            });
        });

        System.out.println("Main thread");
        service.shutdown();
        while(!service.isTerminated()){
//            System.out.println("oui!");
//            System.out.print("\033[H\033[2J");
//            System.out.flush();
        }
        // service.awaitTermination(1, TimeUnit.HOURS);
    }

}
