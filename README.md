# spigot-nms-tools

A Java toolset for discovering Spigot/CraftBukkit NMS versions and running parallel [Spigot BuildTools](https://www.spigotmc.org/wiki/buildtools/) builds across multiple Minecraft and JDK versions.

Built for plugin developers who target multiple NMS revisions and want one command to install local Maven artifacts (including Mojang-remapped ones) into `~/.m2`.

---

## Features

- **Spigot & NMS Discovery** — Fetches releases from `hub.spigotmc.org`, resolves each CraftBukkit NMS revision (`1_XX_RX` and `26.x+`), and checks supported Java versions.
- **Local Caching** — Saves version metadata and detected JVMs in `cache.json` so future runs only fetch new releases.
- **NMS Deduplication** — Picks the newest Minecraft version for each unique NMS revision when listing or bulk-building.
- **Automatic JVM Matching** — Finds installed JDKs and runs each `BuildTools.jar` process with a compatible Java version.
- **Parallel Builds** — Compiles multiple versions concurrently in separate subdirectories using a thread pool.
- **Mojang Mappings** — Always passes `--compile-if-changed`, and adds `--remapped` for `1.17`–`1.21.11` (`26.1+` is unobfuscated).
- **Automatic Setup** — Downloads `BuildTools.jar`, Apache Maven (`3.9.6`), and PortableGit (Windows) into the output directory.

---

## Project Structure

```text
spigot-nms-tools/
├── pom.xml                 # Maven parent POM
├── buildtools-shared/      # Core library (scraping, caching, JVM discovery, setup, build runner)
├── buildtools-cli/         # Command-line interface (shaded executable JAR)
└── buildtools-gui/         # GUI frontend (planned)
```

## Requirements

- **Java 21+** to build and run `spigot-nms-tools`.
- **Apache Maven 3.x** to build from source.
- **Target JDKs** for the Minecraft versions you want to compile (e.g. Java 8 for `1.8`–`1.16.5`, Java 17 for `1.18`–`1.20.4`, Java 21+ for `1.20.5+`).
  - **Windows:** Found via `where java` (`PATH`) and common JDK folders (`Program Files\Java`, `Amazon Corretto`, `Eclipse Adoptium`, `Microsoft`, `BellSoft`, `Zulu`, `~/.jdks`).
  - **Linux:** Found via `update-alternatives`, `which -a java`, `/usr/lib/jvm`, and `~/.jdks`.
  - **macOS:** Found via `/Library/Java/JavaVirtualMachines`, `~/Library/Java/JavaVirtualMachines`, and `which -a java`.
- **Internet access** to fetch version info and tools (falls back to `cache.json` when offline).

---

## Building from Source

```bash
mvn clean package
```

Produces the executable JAR at:

```text
buildtools-cli/target/buildtools-cli-1.0.jar
```

---

## Usage

```bash
java -jar buildtools-cli/target/buildtools-cli-1.0.jar [options]
```

### CLI Options

| Option | Long Option | Argument | Description |
| --- | --- | --- | --- |
| `-h` | `--help` | — | Show help message and exit. |
| `-ls` | `--list` | `[prefixes]` *(optional)* | List unique NMS versions (newest release per revision). Optionally filter by comma-separated prefixes (e.g. `1.20,1.21`). |
| `-v` | `--versions` | `<versions>` | Compile specific comma-separated versions (e.g. `1.18,1.19.2`). |
| `-av` | — | — | Compile all available unique NMS versions. |
| `-sv` | — | `<prefixes>` | Compile all unique NMS versions matching the given major prefixes (e.g. `1.20,1.21`). |
| `-nv` | — | — | Compile the newest patch version of each major release. |
| `-t` | `--threads` | `<int>` | Number of concurrent builds. Default: `-1` (all CPU cores). |
| `-o` | `--output` | `<dir>` | Working directory for tools and per-version build folders. Default: current directory. |

> **Note:** Only one build mode (`-v`, `-av`, `-sv`, or `-nv`) can be used per run.

### Examples

List all unique NMS versions:
```bash
java -jar buildtools-cli-1.0.jar -ls
```

List only `1.20.x` and `1.21.x` NMS versions:
```bash
java -jar buildtools-cli-1.0.jar -ls 1.20,1.21
```

Compile specific versions into `workdir` with 4 threads:
```bash
java -jar buildtools-cli-1.0.jar -v 1.19.4,1.20.4,1.21.1 -t 4 -o workdir
```

Compile all unique NMS revisions for `1.21`:
```bash
java -jar buildtools-cli-1.0.jar -sv 1.21 -o workdir
```

Compile the newest patch release of every major version:
```bash
java -jar buildtools-cli-1.0.jar -nv -o workdir
```

Compile all unique NMS versions:
```bash
java -jar buildtools-cli-1.0.jar -av -t 4 -o workdir
```

---

## How It Works

1. **Version & Cache Sync** — Loads `cache.json`, fetches new version manifests from `hub.spigotmc.org`, and reads CraftBukkit's `pom.xml` to get each NMS version.
2. **Tool Setup** — Downloads `BuildTools.jar`, Apache Maven `3.9.6`, and PortableGit (Windows) into the output directory if not already present.
3. **JVM Matching** — Scans installed JDKs, maps versions to class-file versions (`version + 44`), and matches each build to a compatible JDK.
4. **Parallel Builds** — Creates `<output>/<version>/` per target, configures Maven and Git on `PATH`, writes output to `<output>/<version>/build.log`, and runs `BuildTools.jar`.

---

## Running Tests

```bash
mvn test
```
