package com.souprpk.utils;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class SystemSetup {
    private static final String MAVEN_URL = "https://archive.apache.org/dist/maven/maven-3/3.9.6/binaries/apache-maven-3.9.6-bin.zip";
    private static final String PORTABLE_GIT_URL = "https://github.com/git-for-windows/git/releases/download/v2.53.0.windows.2/PortableGit-2.53.0.2-64-bit.7z.exe";
    private static final String BUILDTOOLS_URL = "https://hub.spigotmc.org/jenkins/job/BuildTools/lastBuild/artifact/target/BuildTools.jar";

    public static final String MAVEN_FOLDER = "apache-maven-3.9.6";
    public static final String PORTABLE_FOLDER = "PortableGit";

    public static final String MAVEN_FILENAME = "apache-maven-3.9.6.zip";
    public static final String PORTABLE_FILENAME = "PortableGit.exe";
    public static final String BUILDTOOLS_FILENAME = "BuildTools.jar";

    public static boolean checkBuildToolsExist(String folder) {
        return Files.exists(Path.of(folder, BUILDTOOLS_FILENAME));
    }

    public static boolean checkPortableGitExists(String folder) {
        Path gitDir = Path.of(folder, PORTABLE_FOLDER);
        if (!Files.isDirectory(gitDir))
            return false;

        try (Stream<Path> entries = Files.list(gitDir)) {
            return entries.findFirst().isPresent();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static boolean checkMavenExists(String folder) {
        return Files.isDirectory(Path.of(folder, MAVEN_FOLDER, "bin"));
    }

    private static boolean checkPortableGitInstallerExists(String folder) {
        return Files.exists(Path.of(folder, PORTABLE_FILENAME));
    }

    public static void downloadBuildTools(String folder) {
        if (checkBuildToolsExist(folder))
            return;

        downloadFile(folder, BUILDTOOLS_FILENAME, BUILDTOOLS_URL);
    }

    public static void installPortableGit(String folder) {
        // PortableGit is only needed on Windows
        if (!OsUtils.isWindows())
            return;

        if (checkPortableGitExists(folder))
            return;

        if (!checkPortableGitInstallerExists(folder)) {
            downloadFile(folder, PORTABLE_FILENAME, PORTABLE_GIT_URL);
        }

        ProcessBuilder builder = new ProcessBuilder();
        builder.directory(Path.of(folder).toAbsolutePath().toFile());
        builder.command(
                OsUtils.getCmd(),
                OsUtils.getExecuteArg(),
                PORTABLE_FILENAME,
                "-y");
        builder.redirectOutput(ProcessBuilder.Redirect.DISCARD);
        builder.redirectError(ProcessBuilder.Redirect.DISCARD);

        try {
            Process process = builder.start();
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new RuntimeException("PortableGit installer exited with code " + exitCode);
            }
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new RuntimeException("Failed to extract PortableGit", e);
        }
    }

    public static void installMavenBinaries(String folder) {
        if (checkMavenExists(folder))
            return;

        Path zipPath = Path.of(folder, MAVEN_FILENAME);
        if (!Files.exists(zipPath)) {
            downloadFile(folder, MAVEN_FILENAME, MAVEN_URL);
        }

        try {
            unzip(zipPath, Path.of(folder));
        } catch (IOException e) {
            throw new RuntimeException("Failed to extract Maven binaries", e);
        }

        // ZipInputStream doesn't restore Unix executable permissions
        if (!OsUtils.isWindows()) {
            Path mvnBin = Path.of(folder, MAVEN_FOLDER, "bin", "mvn");
            if (Files.exists(mvnBin)) {
                mvnBin.toFile().setExecutable(true);
            }
        }
    }

    public static void unzip(Path zipFilePath, Path destDirectory) throws IOException {
        // create the destination directory if it doesn't exist
        if (Files.notExists(destDirectory)) {
            Files.createDirectories(destDirectory);
        }

        Path normalizedDest = destDirectory.toAbsolutePath().normalize();

        try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(zipFilePath))) {
            ZipEntry zipEntry = zis.getNextEntry();

            while (zipEntry != null) {
                // resolve the new file path and normalize it to resolve any ".."
                Path newFilePath = normalizedDest.resolve(zipEntry.getName()).normalize();

                // guard against "Zip Slip" vulnerability
                if (!newFilePath.startsWith(normalizedDest)) {
                    throw new IOException("Zip entry is outside of the target dir: " + zipEntry.getName());
                }

                if (zipEntry.isDirectory()) {
                    Files.createDirectories(newFilePath);
                } else {
                    // ensure the parent directory exists
                    Path parent = newFilePath.getParent();
                    if (parent != null && Files.notExists(parent)) {
                        Files.createDirectories(parent);
                    }

                    // copy the file stream directly to disk
                    Files.copy(zis, newFilePath, StandardCopyOption.REPLACE_EXISTING);
                }

                zipEntry = zis.getNextEntry();
            }
            zis.closeEntry();
        }
    }

    private static void downloadFile(String folder, String filename, String downloadUrl) {
        try {
            Path targetDir = Path.of(folder).toAbsolutePath();
            if (Files.notExists(targetDir)) {
                Files.createDirectories(targetDir);
            }

            URL url = URI.create(downloadUrl).toURL();
            try (BufferedInputStream inputStream = new BufferedInputStream(url.openStream())) {
                Files.copy(inputStream, targetDir.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to download " + filename + " from " + downloadUrl, e);
        }
    }

}
