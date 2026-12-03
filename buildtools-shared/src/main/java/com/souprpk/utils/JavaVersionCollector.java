package com.souprpk.utils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public class JavaVersionCollector {
    /**
     * Class file format version, for 1.0 and 1.1 it's 45, for Java 8 it's 52, etc...
     */
    private static final int JAVA_CLASS_FORMAT_VERSION_ADD = 44;

    private static final Pattern VERSION_OUTPUT_PATTERN = Pattern.compile("version \"(?:1\\.)?(\\d+)");
    private static final Pattern PATH_VERSION_PATTERN = Pattern.compile("(?i)(?:java-|jdk|jre|corretto|temurin|zulu|graalvm)[^\\d]*(?:1\\.)?(\\d+)(?:\\.\\d+)*(?:_\\d+)?");

    private final Map<Integer, String> javaVersions = new HashMap<>();

    public JavaVersionCollector() {
        // getting the jvms is fast enough to just not care about cache
        // also the user could have installed new jvms, so rescan them
        Set<String> candidatePaths = collectCandidatePaths();
        for (String path : candidatePaths) {
            registerJavaPath(path);
        }
    }

    public JavaVersionCollector(Map<Integer, String> javaVersions) {
        if (javaVersions != null) {
            this.javaVersions.putAll(javaVersions);
        }
    }

    private Set<String> collectCandidatePaths() {
        Set<String> paths = new LinkedHashSet<>();

        if (OsUtils.isWindows()) {
            collectFromCommand(paths, OsUtils.getCmd(), OsUtils.getExecuteArg(), "where", "java");
            scanWindowsJdkDirs(paths);
        } else if (OsUtils.isMac()) {
            scanMacJdkDirs(paths);
            collectFromCommand(paths, "/bin/sh", "-c", "which -a java");
        } else {
            collectFromCommand(paths, "update-alternatives", "--list", "java");
            collectFromCommand(paths, "/bin/sh", "-c", "which -a java");
            scanLinuxJdkDirs(paths);
        }

        return paths;
    }

    private void collectFromCommand(Set<String> paths, String... command) {
        try {
            Process process = new ProcessBuilder(command).start();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (!trimmed.isEmpty()) {
                        paths.add(trimmed);
                    }
                }
            }
            process.waitFor();
        } catch (IOException | InterruptedException ignored) {
            if (Thread.currentThread().isInterrupted()) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void scanWindowsJdkDirs(Set<String> paths) {
        List<Path> roots = List.of(
                Path.of("C:\\Program Files\\Java"),
                Path.of("C:\\Program Files\\Amazon Corretto"),
                Path.of("C:\\Program Files\\Eclipse Adoptium"),
                Path.of("C:\\Program Files\\Microsoft"),
                Path.of("C:\\Program Files\\BellSoft"),
                Path.of("C:\\Program Files\\Zulu"),
                Path.of(System.getProperty("user.home"), ".jdks")
        );

        for (Path root : roots) {
            scanSubdirForJava(paths, root, Path.of("bin", "java.exe"));
        }
    }

    private void scanLinuxJdkDirs(Set<String> paths) {
        List<Path> roots = List.of(
                Path.of("/usr/lib/jvm"),
                Path.of(System.getProperty("user.home"), ".jdks")
        );

        for (Path root : roots) {
            scanSubdirForJava(paths, root, Path.of("bin", "java"));
        }
    }

    private void scanMacJdkDirs(Set<String> paths) {
        List<Path> roots = List.of(
                Path.of("/Library/Java/JavaVirtualMachines"),
                Path.of(System.getProperty("user.home"), "Library", "Java", "JavaVirtualMachines")
        );

        for (Path root : roots) {
            scanSubdirForJava(paths, root, Path.of("Contents", "Home", "bin", "java"));
        }
    }

    private void scanSubdirForJava(Set<String> paths, Path root, Path relativeJavaBin) {
        if (!Files.isDirectory(root))
            return;

        try (Stream<Path> dirs = Files.list(root)) {
            dirs.filter(Files::isDirectory).forEach(dir -> {
                Path javaBin = dir.resolve(relativeJavaBin);
                if (Files.isRegularFile(javaBin)) {
                    paths.add(javaBin.toAbsolutePath().toString());
                }
            });
        } catch (IOException ignored) {
        }
    }

    private void registerJavaPath(String path) {
        Integer classVersion = queryJavaVersion(path);
        if (classVersion == null) {
            classVersion = parsePathVersion(path);
        }

        if (classVersion != null) {
            javaVersions.putIfAbsent(classVersion, path);
        }
    }

    private Integer queryJavaVersion(String javaPath) {
        try {
            ProcessBuilder builder = new ProcessBuilder(javaPath, "-version");
            builder.redirectErrorStream(true);
            Process process = builder.start();

            Integer parsed = null;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (parsed == null) {
                        parsed = parseVersionOutput(line);
                    }
                }
            }
            process.waitFor();
            return parsed;
        } catch (IOException | InterruptedException ignored) {
            if (Thread.currentThread().isInterrupted()) {
                Thread.currentThread().interrupt();
            }
            return null;
        }
    }

    Integer parseVersionOutput(String line) {
        Matcher m = VERSION_OUTPUT_PATTERN.matcher(line);
        if (m.find()) {
            return versionToClassFormat(m.group(1));
        }
        return null;
    }

    Integer parsePathVersion(String path) {
        Matcher m = PATH_VERSION_PATTERN.matcher(path);
        if (m.find()) {
            return versionToClassFormat(m.group(1));
        }
        return null;
    }

    public int versionToClassFormat(String version) {
        return Integer.parseInt(version) + JAVA_CLASS_FORMAT_VERSION_ADD;
    }

    public String classFormatToVersion(int classVersion) {
        return String.valueOf(classVersion - JAVA_CLASS_FORMAT_VERSION_ADD);
    }

    public Map<Integer, String> getJavaVersions() {
        return javaVersions;
    }

    public boolean hasRequiredJava(int java) {
        return javaVersions.containsKey(java);
    }

    public boolean hasRequiredJava(int[] java) {
        return findMatchingJavaVersion(java).isPresent();
    }

    public String getRequiredJavaPath(int[] java) {
        return findMatchingJavaVersion(java)
                .stream()
                .mapToObj(javaVersions::get)
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Path for java version not found."));
    }

    /**
     * Spigot version JSON specifies javaVersions as either [exact] or an inclusive [min, max] range.
     */
    private OptionalInt findMatchingJavaVersion(int[] javaRange) {
        if (javaRange == null || javaRange.length == 0)
            return OptionalInt.empty();

        int min = javaRange[0];
        int max = javaRange.length >= 2 ? javaRange[1] : javaRange[0];

        return javaVersions.keySet()
                .stream()
                .filter(v -> v >= min && v <= max)
                .mapToInt(Integer::intValue)
                .min();
    }

}
