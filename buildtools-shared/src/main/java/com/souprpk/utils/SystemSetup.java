package com.souprpk.utils;

import java.io.*;
import java.net.URI;
import java.net.URISyntaxException;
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

    public static boolean checkBuildToolsExist(String folder){
        return new File(Path.of(folder, BUILDTOOLS_FILENAME).toUri()).exists();
    }

    public static boolean checkPortableGitExists(String folder){
        // folder not exists or is not directory
        if(!Files.isDirectory(Path.of(folder, PORTABLE_FOLDER)))
            return false;

        Stream<Path> entries = null;

        try {
            entries = Files.list(Path.of(folder, PORTABLE_FOLDER));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        // not all required files are present? too bad!
        if(entries.findFirst().isEmpty())
            return false;

        return true;
    }

    private static boolean checkPortableGitInstallerExists(String folder){
        // no .exe installer
       // if(!Files.exists(Paths.get(folder, PORTABLE_FILENAME)))
       //     return false;
        return Files.exists(Path.of(folder, PORTABLE_FILENAME));
    }

    public static void downloadBuildTools(String folder){
        if(checkBuildToolsExist(folder))
            return;

        downloadFile(folder, BUILDTOOLS_FILENAME, BUILDTOOLS_URL);
    }

   // private static void downloadPortableGit(String folder){
   //     if(checkPortableGitInstallerExists(folder))
   //         return;
   //
   //     downloadFile(folder, PORTABLE_FILENAME, PORTABLE_GIT_URL);
   // }

    public static void installPortableGit(String folder){
        if(checkPortableGitInstallerExists(folder))
            return;

        downloadFile(folder, PORTABLE_FILENAME, PORTABLE_GIT_URL);

        if(checkPortableGitExists(folder))
            return;

        ProcessBuilder builder = new ProcessBuilder();
        builder.directory(new File(folder));
        builder.command(
                OsUtils.getCmd(),
                OsUtils.getExecuteArg(),
                PORTABLE_FILENAME,
                "-y");

        try {
            Process process = builder.start();
            process.waitFor();
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    public static void installMavenBinaries(String folder){
        downloadFile(folder, MAVEN_FILENAME, MAVEN_URL);

        try {
            unzip(Path.of(folder, MAVEN_FILENAME), Path.of(folder));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static void unzip(Path zipFilePath, Path destDirectory) throws IOException {
        // create the destination directory if it doesn't exist
        if (Files.notExists(destDirectory)) {
            Files.createDirectories(destDirectory);
        }

        try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(zipFilePath))) {
            ZipEntry zipEntry = zis.getNextEntry();

            while (zipEntry != null) {
                // resolve the new file path and normalize it to resolve any ".."
                Path newFilePath = destDirectory.resolve(zipEntry.getName()).normalize();

                // this can be skipped
                // as maven is a trusted source
                // guard against "Zip Slip" vulnerability
                if (!newFilePath.startsWith(destDirectory.normalize())) {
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

    private static void downloadFile(String folder, String filename, String downloadUrl){
        try{
            URL url = new URI(downloadUrl).toURL();
            BufferedInputStream inputStream = new BufferedInputStream(url.openStream());
            Files.copy(inputStream, Path.of(folder, filename));
            inputStream.close();
        }catch (IOException | URISyntaxException ignored){
//            e.printStackTrace();
        }
    }

}
