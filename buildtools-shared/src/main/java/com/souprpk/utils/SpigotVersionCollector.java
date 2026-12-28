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
import java.net.URI;
import java.net.URL;
import java.util.*;
import java.util.stream.Collectors;

public class SpigotVersionCollector {
    private static final String SPIGOT_VERSIONS_URL = "https://hub.spigotmc.org/versions/";
    private static final String CRAFTBUKKIT_REPO_URL = "https://hub.spigotmc.org/stash/projects/SPIGOT/repos/craftbukkit/raw/pom.xml?at=";
    private static final int CONNECT_TIMEOUT_MS = 15_000;
    static final String VERSION_JSON_REGEX = "^\\d+\\.\\d+(?:\\.\\d+)?\\.json$";

    private static final Gson GSON = new Gson();

    private List<MinecraftVersion> minecraftVersions = new ArrayList<>();

    // needs to be a LinkedHashMap, because of putIfAbsent and preserving sorted insert order
    private final Map<String, MinecraftVersion> nmsVersions = new LinkedHashMap<>();

    public SpigotVersionCollector(CacheJson cacheJson) {
        // get cached versions if possible
        if (cacheJson != null && cacheJson.getCachedVersions() != null) {
            minecraftVersions = new ArrayList<>(cacheJson.getCachedVersions());
        }

        Document document = null;
        try {
            document = Jsoup.connect(SPIGOT_VERSIONS_URL).timeout(CONNECT_TIMEOUT_MS).get();
        } catch (IOException e) {
            if (minecraftVersions.isEmpty()) {
                throw new RuntimeException("Could not gather version info from Spigot and no cache is available.", e);
            }
            System.err.println("Warning: could not reach " + SPIGOT_VERSIONS_URL + ", falling back to cached versions.");
        }

        if (document != null) {
            Elements holder = document.getElementsMatchingOwnText(VERSION_JSON_REGEX);

            // get versions for filtering from cache
            Set<String> cached = minecraftVersions.stream()
                    .map(MinecraftVersion::getVersion)
                    .collect(Collectors.toSet());

            // filtering, the "holder" elements end with ".json", strip the last 5 chars
            holder.removeIf(v -> cached.contains(v.text().substring(0, v.text().length() - 5)));

            // if there are still versions that are not cached, find info about them
            holder.forEach(version -> {
                try {
                    URL url = URI.create(SPIGOT_VERSIONS_URL + version.text()).toURL();
                    SpigotJson json;
                    try (BufferedReader buffer = new BufferedReader(new InputStreamReader(url.openStream()))) {
                        json = GSON.fromJson(buffer, SpigotJson.class);
                    }

                    if (json == null || json.getCraftBukkitCommit() == null)
                        return;

                    String nms = resolveNMS(json.getCraftBukkitCommit());
                    String versionName = version.text().substring(0, version.text().length() - 5);
                    minecraftVersions.add(new MinecraftVersion(versionName, nms, json.getSupportedJavaVersions()));
                } catch (IOException e) {
                    throw new RuntimeException("Failed to fetch version info for " + version.text(), e);
                }
            });
        }

        // sort the minecraft versions (newest first)
        // nmsVersions is also sorted because of LinkedHashMap (insert order stays)
        minecraftVersions.sort(Collections.reverseOrder());
        minecraftVersions.forEach(k -> {
            if (k.getNmsVersion() != null) {
                nmsVersions.putIfAbsent(k.getNmsVersion(), k);
            }
        });
    }

    String resolveNMS(String commitId) throws IOException {
        URL pom = URI.create(CRAFTBUKKIT_REPO_URL + commitId).toURL();
        try (BufferedReader buffer = new BufferedReader(new InputStreamReader(pom.openStream()))) {
            return parseNmsFromPom(buffer);
        }
    }

    static String parseNmsFromPom(BufferedReader buffer) throws IOException {
        String line;
        String projectVersion = null;
        boolean inParent = false;
        boolean pastHeader = false;

        while ((line = buffer.readLine()) != null) {
            String trimmed = line.trim();

            if (trimmed.contains("<parent>")) {
                inParent = true;
            }
            if (trimmed.contains("</parent>")) {
                inParent = false;
                continue;
            }

            if (trimmed.contains("<properties>") || trimmed.contains("<dependencies>") || trimmed.contains("<build>")) {
                pastHeader = true;
            }

            // "minecraft_version" for 1.21.x and down
            if (trimmed.contains("<minecraft_version>")) {
                return extractTagValue(trimmed, "minecraft_version");
            }

            // project "<version>" for 26.x and up (unobfuscated releases without minecraft_version)
            if (!inParent && !pastHeader && projectVersion == null && trimmed.contains("<version>")) {
                projectVersion = extractTagValue(trimmed, "version");
            }
        }

        return projectVersion;
    }

    private static String extractTagValue(String line, String tagName) {
        String openTag = "<" + tagName + ">";
        String closeTag = "</" + tagName + ">";
        int start = line.indexOf(openTag);
        int end = line.indexOf(closeTag);
        if (start == -1 || end == -1 || end <= start + openTag.length())
            return null;

        return line.substring(start + openTag.length(), end).trim();
    }

    public Map<String, MinecraftVersion> getNmsVersions() {
        return nmsVersions;
    }

    public List<MinecraftVersion> getMinecraftVersions() {
        return minecraftVersions;
    }
}
