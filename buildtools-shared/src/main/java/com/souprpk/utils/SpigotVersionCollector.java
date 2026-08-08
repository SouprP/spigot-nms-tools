package com.souprpk.utils;

import com.google.gson.Gson;
import com.souprpk.obj.CacheJson;
import com.souprpk.obj.MinecraftVersion;
import com.souprpk.obj.SpigotJson;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.util.*;

public class SpigotVersionCollector {
    private static final String SPIGOT_VERSIONS_URL = "https://hub.spigotmc.org/versions/";
    private static final String CRAFTBUKKIT_REPO_URL = "https://hub.spigotmc.org/stash/projects/SPIGOT/repos/craftbukkit/raw/pom.xml?at=";

    private List<MinecraftVersion> minecraftVersions = new ArrayList<>();

    // needs to be a Map, because of putIfAbsent
    private final Map<String, MinecraftVersion> nmsVersions = new LinkedHashMap<>();

    public SpigotVersionCollector(CacheJson cacheJson) {
        // get cached versions if possible
        if(cacheJson != null)
            minecraftVersions = cacheJson.getCachedVersions();

        try{
            URL url = URI.create("https://www.google.com/").toURL();
            url.openConnection().connect();
        } catch (IOException ignored) {
            throw new RuntimeException("No internet, cannot gather information about versions.");
        }

        Document document = null;
        try {
            document = Jsoup.connect(SPIGOT_VERSIONS_URL).get();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        // "[1-9]+[.]{1}[0-9]+[.]?[0-9]?[.]{1}json"
        Elements holder = document.getElementsMatchingOwnText("[1-9]+[.]{1}[0-9]+[.]?[0-9]?[.]{1}json");

        // get versions for filtering from cache
        List<String> filtered = new ArrayList<>();
        minecraftVersions.forEach(v -> filtered.add(v.getVersion()));

        // filtering, the "holder" variable has strings with ".json" at the end,
        // we get rid of that using substring
        holder.removeIf(v -> filtered.contains(v.text().substring(0, v.text().length() - 5)));

        // if there are still versions that are not cached
        // find info about them
        holder.forEach(version -> {
            try {
                final URL url = URI.create(SPIGOT_VERSIONS_URL + version.text()).toURL();
                final BufferedReader buffer = new BufferedReader(new InputStreamReader(url.openStream()));

                // json response from spigot.hub API
                Gson gson = new Gson();
                SpigotJson json = gson.fromJson(buffer, SpigotJson.class);
                String nms = resolveNMS(json.getCraftBukkitCommit());

                // same thing as earlier, remove ".json", and add to versions list
                String temp = version.text().substring(0, version.text().length() - 5);
                minecraftVersions.add(new MinecraftVersion(temp, nms, json.getSupportedJavaVersions()));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });

        // sort the minecraft versions
        // nmsVersions is also sorted because of LinkedHashMap (insert order stays)
        minecraftVersions.sort(Collections.reverseOrder());
        minecraftVersions.forEach(k -> {
            System.out.println(k.getVersion());
            nmsVersions.putIfAbsent(k.getNmsVersion(), k);
        });
    }

    String resolveNMS(String commitId) throws IOException {
        final URL pom = URI.create(CRAFTBUKKIT_REPO_URL + commitId).toURL();
        final BufferedReader buffer = new BufferedReader(new InputStreamReader(pom.openStream()));

        String line;
        String nmsVersion = null;
        while((line = buffer.readLine()) != null){
            // "version" for 26.x and up
            // 26.1, 26.1.1 and 26.1.2 all have the same version,
            // they were all added in the same CraftBukkit commit,
            // check future versions, this code might need fixing in the future
            if(line.contains("<version>") && line.matches(".*\\b[^1.][2-9.]{2}[1-9.]+\\b.*")){
                nmsVersion = line.split("[><]")[2];
                break;
            }

            // "minecraft_version" for 1.21.x and down
            if(line.contains("<minecraft_version>")){
                nmsVersion = line.split("[><]")[2];
                break;
            }
        }
        return nmsVersion;
    }

    public Map<String, MinecraftVersion> getNmsVersions(){
        return nmsVersions;
    }

    public List<MinecraftVersion> getMinecraftVersions() {
        return minecraftVersions;
    }
}
