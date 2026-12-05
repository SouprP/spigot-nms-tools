package com.souprpk.build;

import com.souprpk.obj.MinecraftVersion;
import com.souprpk.utils.OsUtils;
import com.souprpk.utils.SystemSetup;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class BuildThreadPool {
    private static final int SYSTEM_THREAD_COUNT = Runtime.getRuntime().availableProcessors();
    private static final String CMD_COMPILE_CHANGED = "--compile-if-changed";
    private static final String CMD_MOJANG_REMAPPED = "--remapped";
    private static final String BUILDTOOLS_JAR = "../BuildTools.jar";

    // Mojang mappings are only relevant from 1.17 through 1.21.11
    // versions below 1.17 predate Mojang mappings; versions above 1.21 (e.g. 26.1+) are unobfuscated
    private static final MinecraftVersion FIRST_REMAPPED_VERSION = new MinecraftVersion("1.17", null, null);
    private static final MinecraftVersion LAST_REMAPPED_VERSION = new MinecraftVersion("1.21.11", null, null);

    private final List<MinecraftVersion> completedVersions = Collections.synchronizedList(new ArrayList<>());
    private final List<MinecraftVersion> failedVersions = Collections.synchronizedList(new ArrayList<>());
    private final ExecutorService service;

    public BuildThreadPool(BuildInfo buildInfo, int threadCount, String outputFolder) {
        if (threadCount == -1) {
            threadCount = SYSTEM_THREAD_COUNT;
        }
        if (threadCount <= 0) {
            throw new IllegalArgumentException("Thread count must be positive or -1, got: " + threadCount);
        }

        if (!buildInfo.getDeniedVersions().isEmpty()) {
            System.out.println("Skipping versions without a compatible installed JDK:");
            buildInfo.getDeniedVersions().forEach(v ->
                    System.out.println("  - " + v.getVersion() + " (" + v.getNmsVersion() + ")"));
        }

        List<MinecraftVersion> targets = buildInfo.getBuildVersions();
        if (targets.isEmpty()) {
            System.out.println("No versions to compile.");
            this.service = null;
            return;
        }

        // setup thread pool
        service = Executors.newFixedThreadPool(threadCount);
        Path baseDir = Paths.get(outputFolder).toAbsolutePath();

        // add tasks
        AtomicInteger finished = new AtomicInteger(0);
        targets.forEach(build -> service.submit(() -> {
            ProcessBuilder builder = new ProcessBuilder();

            // create a folder for each build process
            File folder = baseDir.resolve(build.getVersion()).toFile();
            folder.mkdirs();
            builder.directory(folder);

            // environment setup
            Map<String, String> env = builder.environment();
            String pathKey = OsUtils.isWindows() && env.containsKey("Path") ? "Path" : "PATH";
            String currentPath = env.getOrDefault(pathKey, "");

            String mavenHome = baseDir.resolve(SystemSetup.MAVEN_FOLDER).toString();
            String mavenBin = baseDir.resolve(SystemSetup.MAVEN_FOLDER).resolve("bin").toString();

            if (OsUtils.isWindows()) {
                // windows also needs PortableGit on PATH
                String gitBin = baseDir.resolve(SystemSetup.PORTABLE_FOLDER).resolve("bin").toString();
                env.put(pathKey, mavenBin + File.pathSeparator + gitBin + File.pathSeparator + currentPath);
            } else {
                env.put(pathKey, mavenBin + File.pathSeparator + currentPath);
            }

            // without this maven won't get noticed during the compilation process
            env.put("MAVEN_HOME", mavenHome);
            env.put("M2_HOME", mavenHome);

            String javaPath = buildInfo.getJvm().getRequiredJavaPath(build.getJavaVersions());
            builder.command(buildCommand(javaPath, build));

            // redirect output to per-version log file to avoid pipe buffer deadlocks and keep logs readable
            File logFile = new File(folder, "build.log");
            builder.redirectErrorStream(true);
            builder.redirectOutput(logFile);

            try {
                Process process = builder.start();
                int exitCode = process.waitFor();
                int count = finished.incrementAndGet();

                if (exitCode == 0) {
                    completedVersions.add(build);
                    System.out.println(
                            OsUtils.formatStringLength(count + " / " + targets.size(), 9)
                            + "-> compiled: "
                            + OsUtils.formatStringLength(build.getVersion(), 10)
                            + "(" + build.getNmsVersion() + ")"
                    );
                } else {
                    failedVersions.add(build);
                    System.err.println(
                            OsUtils.formatStringLength(count + " / " + targets.size(), 9)
                            + "-> FAILED (exit " + exitCode + "): "
                            + OsUtils.formatStringLength(build.getVersion(), 10)
                            + "(see " + logFile.getAbsolutePath() + ")"
                    );
                }
            } catch (IOException | InterruptedException e) {
                failedVersions.add(build);
                int count = finished.incrementAndGet();
                System.err.println(
                        OsUtils.formatStringLength(count + " / " + targets.size(), 9)
                        + "-> ERROR: " + build.getVersion() + " - " + e.getMessage()
                );
                if (e instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
            }
        }));

        service.shutdown();
        try {
            while (!service.awaitTermination(1, TimeUnit.HOURS)) {
                // keep waiting for long-running builds
            }
        } catch (InterruptedException e) {
            service.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    static boolean shouldCompileMappings(MinecraftVersion build) {
        return build.compareTo(FIRST_REMAPPED_VERSION) >= 0 && build.compareTo(LAST_REMAPPED_VERSION) <= 0;
    }

    static List<String> buildCommand(String javaPath, MinecraftVersion build) {
        List<String> command = new ArrayList<>();
        command.add(javaPath);
        command.add("-jar");
        command.add(BUILDTOOLS_JAR);
        command.add("--rev");
        command.add(build.getVersion());
        command.add(CMD_COMPILE_CHANGED);

        if (shouldCompileMappings(build)) {
            command.add(CMD_MOJANG_REMAPPED);
        }

        return command;
    }

    public List<MinecraftVersion> getCompletedVersions() {
        return completedVersions;
    }

    public List<MinecraftVersion> getFailedVersions() {
        return failedVersions;
    }
}
