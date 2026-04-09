package me.souprpk.utils;

import java.io.*;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

public class SystemSetup {
    private static final String MAVEN_URL = "https://archive.apache.org/dist/maven/maven-3/3.9.6/binaries/apache-maven-3.9.6-bin.zip";
    private static final String PORTABLE_GIT_URL = "https://github.com/git-for-windows/git/releases/download/v2.53.0.windows.2/PortableGit-2.53.0.2-64-bit.7z.exe";
    private static final String BUILDTOOLS_URL = "https://hub.spigotmc.org/jenkins/job/BuildTools/lastBuild/artifact/target/BuildTools.jar";
    private static final String PORTABLE_FILENAME = "PortableGit.exe";
    private static final String PORTABLE_FOLDER = "PortableGit";
    private static final String BUILDTOOLS_FILENAME = "BuildTools.jar";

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
//        if(!Files.exists(Paths.get(folder, PORTABLE_FILENAME)))
//            return false;
        return Files.exists(Path.of(folder, PORTABLE_FILENAME));
    }

    public static void downloadBuildTools(String folder){
        if(checkBuildToolsExist(folder))
            return;

        downloadFile(folder, BUILDTOOLS_FILENAME, BUILDTOOLS_URL);
    }

    private static void downloadPortableGit(String folder){
        if(checkPortableGitInstallerExists(folder))
            return;

        downloadFile(folder, PORTABLE_FILENAME, PORTABLE_GIT_URL);
    }

    public static void installPortableGit(String folder){
        downloadPortableGit(folder);

        if(checkPortableGitExists(folder))
            return;

        ProcessBuilder builder = new ProcessBuilder();
        builder.directory(new File(folder));
        builder.command("cmd.exe", "/c", PORTABLE_FILENAME, "-y");

        try {
            Process process = builder.start();
            process.waitFor();
        } catch (IOException e) {
            throw new RuntimeException(e);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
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
