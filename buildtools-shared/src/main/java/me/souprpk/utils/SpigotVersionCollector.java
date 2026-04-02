package me.souprpk.utils;

import com.google.gson.Gson;
import me.souprpk.obj.MinecraftVersion;
import me.souprpk.obj.SpigotJson;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URL;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class SpigotVersionCollector {
    private static final String SPIGOT_VERSIONS_URL = "https://hub.spigotmc.org/versions/";
    private static final String CRAFTBUKKIT_REPO_URL = "https://hub.spigotmc.org/stash/projects/SPIGOT/repos/craftbukkit/raw/pom.xml?at=";

    private final List<MinecraftVersion> versions = new ArrayList<>();
    private final Map<String, MinecraftVersion> nmsVersions = new TreeMap<>();

    public SpigotVersionCollector() {
        Document document = null;
        try {
            document = Jsoup.connect(SPIGOT_VERSIONS_URL).get();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        // "[1-9]+[.]{1}[0-9]+[.]?[0-9]?[.]{1}json"
        Elements holder = document.getElementsMatchingOwnText("[1-9]+[.]{1}[0-9]+[.]?[0-9]?[.]{1}json");
//        holder.stream().limit(10);

        holder.forEach(version ->{
            try {
                final URL url = URI.create(SPIGOT_VERSIONS_URL + version.text()).toURL();
                final BufferedReader buffer = new BufferedReader(new InputStreamReader(url.openStream()));

                Gson gson = new Gson();
                SpigotJson json = gson.fromJson(buffer, SpigotJson.class);
                String nms = resolveNMS(json.getCraftBukkitCommit());

                String temp = version.text().substring(0, version.text().length() - 5);
                versions.add(new MinecraftVersion(temp, nms, json.getSupportedJavaVersions()));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });

        versions.sort(null);
        versions.forEach(k -> {
            nmsVersions.putIfAbsent(k.getNmsVersion(), k);
        });
    }

    String resolveNMS(String commitId) throws IOException {
        final URL pom = URI.create(CRAFTBUKKIT_REPO_URL + commitId).toURL();
        final BufferedReader buffer = new BufferedReader(new InputStreamReader(pom.openStream()));

        String line;
        String nmsVersion = null;
        while((line = buffer.readLine()) != null){
            if(line.contains("minecraft_version")){
                nmsVersion = line.split("[><]")[2];
                break;
            }
        }
        return nmsVersion;
    }

    public Map<String, MinecraftVersion> getNmsVersions(){
        return nmsVersions;
    }
}
