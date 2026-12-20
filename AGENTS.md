# Workspace Guidelines

> [!IMPORTANT]
> **CRITICAL PRIORITY!!!!!!!** These rules have the highest priority and you MUST follow them strictly!!!!!

## Permissions
- **Always update `paper-plugin.yml`**: Whenever a new permission node is created or an existing one is modified in the Java code or configs, you MUST add or update the permission entry in `src/main/resources/paper-plugin.yml` with an appropriate description and default. This ensures permissions are properly visible in LuckPerms and other permission managers.

## Documentation
- **Always update `docs.md`**: Whenever a new feature is added, or an existing command/functionality is modified, you MUST update the `docs.md` file in the root directory to reflect these changes. Keep the command table, permissions, and features list up-to-date. If the plugin does not have a `docs.md` file, you MUST create one.
- **Always update `CHANGELOG.md`**: After finishing a task or implementing new features/fixes, you MUST update the `CHANGELOG.md` file using the Conventional Commits format (e.g. `feat`, `fix`, `refactor`). If the plugin does not have a `CHANGELOG.md` file, you MUST create one.
- **Always add `AGENTS.md` to the project**: every project MUST have its own `AGENTS.md` in its root directory, a copy of this workspace file (`MOJE-PROJEKTY/AGENTS.md`). When creating a new project, copy it in as part of the setup. When working on an existing project that has no `AGENTS.md`, copy it in during that task. The workspace file stays the source of truth: if a project's copy differs from it, the workspace file wins.

## Versioning
- **Beta version, bumped every 3 finished tasks**: `version` in `gradle.properties` is `<base>-b<N>`, where `<base>` is the project's own current version (e.g. dcUtility is at `0.2.1`). After every 3 finished tasks (a task = a user request that changed the project) increase `N` by one (`0.2.1-b7` → `0.2.1-b8` → …), with no upper limit. The base changes only when the user asks for a new minor/patch version — then start over at `-b1`. (Scheme across dcPlugins projects: the patch digit grows up to 9, then a new minor line starts with `-b1`; from then on it is beta without limit.)
- **New plugins start at `0.1.0-b1`**: a newly created project ALWAYS starts with `version=0.1.0-b1` and the counter at `1/3` after the first task. Never copy the base version of another project (e.g. `0.2.1` from dcUtility).
- **Read the project's version first**: always take `<base>` and `N` from the project's own `gradle.properties`; the numbers in the examples below are only examples.
- **Counter**: the line `Ukończone zadania od ostatniej wersji: N/3` directly under `## [Unreleased]` in `CHANGELOG.md`. After every finished task increase it by 1, in the same edit as the CHANGELOG entry. Questions, the version bump itself and changes to the working rules (this file) do not count.
- **Bump**: when the counter reaches 3, do it as the LAST step of that same task, so the jar the user takes already carries the new number: edit `version` in `gradle.properties`, add a bump entry to the `### build` section of `CHANGELOG.md`, run `./gradlew clean build` (see "Building the Jar"), reset the counter to `0/3`, and tell the user the exact jar path `build/libs/<ProjectName>-<base>-b<N>.jar` (e.g. `build/libs/dcUtility-0.2.1-b8.jar`). A bump the user requests explicitly also resets the counter to `0/3`.

## General Architecture & Requirements
- **Server Version**: Paper 26.3.build.+
- **Language**: Polski
- **Author / Group ID**: DcPlugins
- **Main Class**: `pl.dcplugins.Main`
- **API Style**: Use ONLY the newest API solutions, avoid deprecated Spigot/Bukkit methods. Strictly use Paper API.
- **Code Style**: Code must be simple, readable, and well-structured.
- **Configuration**: Fully configurable, easy and intuitive `config.yml`.
- **Colors / Formatting**: Full support for Hex colors and MiniMessage format.
- **JVM**: Java 25 is strictly required (for Paper 26.3+).
- **Build System**: Gradle 9.9.4 with the newest dependencies.
- **Building the Jar**: whenever a new `.jar` is built (the user asks for it, a version bump, or the end of a task), ALWAYS clean first, then build, in one command: `./gradlew clean build`. Never run a bare `./gradlew build` for a jar the user takes, so no stale classes, resources or old-version jars are left in `build/`.
- **Paper API Dependency**: ALWAYS declare Paper in `build.gradle.kts` exactly in this form — `compileOnly`, with the floating build suffix `.build.+` (never a pinned build number):
  ```kotlin
  dependencies {
      compileOnly("io.papermc.paper:paper-api:26.3.build.+")
  }
  ```
- **Plugin Metadata**: Use `paper-plugin.yml` instead of `plugin.yml`. Commands are registered in `.java` classes, not via `plugin.yml`.
- **Architecture**: No "god classes". Properly separate layers: services, commands, listeners, managers, etc.
- **Layer Packages Only**: Applies to every module (in a plugin without modules, to the plugin itself). A module contains ONLY layer packages, never packages named after a feature or a domain topic (e.g. `general/autopickup/`, `jobs/zone/`, `tractors/tractor/`, `playershop/shop/`), and never nested sub-packages inside a layer (e.g. `gui/zone/`, `guis/impl/`, `hooks/impl/currency/`). The one exception is `api/` (the public API other plugins compile against, e.g. `api/event/`): it keeps its sub-packages, because moving them breaks those plugins. This holds for new code, for a feature moved into an existing module (e.g. a small module merged into `general`, or a feature taken over from another plugin) and for a module's own code alike. Put each class into the layer package it belongs to: commands → `commands/`, listeners → `listeners/`, services/logic → `services/`, settings → `config/`, models/storage → `data/` or `model/`, external plugin hooks → `integrations/`, GUI menus and inventory holders → `gui/`, small helpers → `util/` (use the module's own names for these packages, e.g. `command/` if the module uses singular names). Keep the feature name in the class name (`AutoPickupListener`, `HelpopCommand`) so it stays easy to find. If the module has no package for a needed layer yet (e.g. GUI menus), create that layer package (`gui/`), never a feature package. The class that wires the feature together (e.g. `GammaFeature`) goes to the module's root package, next to the module class. The feature's permissions go into the module's shared permissions class (e.g. `GeneralPermissions`).
- **Dependencies (DI)**: Constructor injection must be used. Avoid ubiquitous `getPlugin()` singletons.
- **External Plugin APIs**: Every integration (Vault, PlaceholderAPI, WorldGuard, Nexo, ...) is isolated in its own hook/bridge class (e.g. `VaultHook`); the rest of the code talks only to that class, never to the external API directly. For an optional dependency the hook handles its absence (catch `NoClassDefFoundError`, return `null`/a safe default) so the plugin works without it; a hard dependency (`required: true` in `paper-plugin.yml`) is still reached only through its bridge class.
- **Log Detected Integrations**: On startup, after all hooks are created, log every integration the plugin actually uses, one line per plugin, in the form `Detected: <Plugin> (<version>)`. Required dependencies are always listed; an optional one only when it is installed AND its hook connected (each hook exposes `available()`). Take the version from `plugin.getPluginMeta().getVersion()`, keep it in one `logDetectedIntegrations(...)` method in `Main`, and log through the plugin's INFO-level logger (so `logging.info: false` hides it). Example:
  ```
  [dc<name plugin>] Detected: ModelEngine (R4.2.0)
  [dc<name plugin>] Detected: PlaceholderAPI (2.12.3)
  [dc<name plugin>] Detected: WorldGuard (7.0.21)
  [dc<name plugin>] Detected: Nexo (1.28.0)
  ```
  **Color**: the line is colored in the console. Log it as an Adventure `Component` through Paper's `getComponentLogger()` (wrapped by the plugin's logger, still INFO-level), parsed with MiniMessage from a format hardcoded in Java (a console message, so it is NOT in `messages.yml`, see "Console Messages") with the `<plugin>` and `<version>` placeholders. Format (orange `Detected`, dark gray punctuation, green plugin name, white version):
  ```java
  private static final String DETECTED_FORMAT =
          "<#FFAC27>Detected<dark_gray>:</dark_gray> <color:#05fa11><plugin> <dark_gray>(</dark_gray><white><version><dark_gray>)</dark_gray>";
  ```
- **Magic Numbers**: Avoid hardcoding values; always fetch from config.
- **No Hardcoding**: NEVER hardcode messages sent in-game (chat, title, subtitle, actionbar, bossbar, etc.) or menu elements (slot, lore, name, material, menu size, etc.). ALWAYS PUT THEM IN .YML FILES.
- **Console Messages**: Console/log messages (everything that goes through the plugin's logger: INFO, DEBUG, WARN, startup lines like `Detected: ...`) are the exception to "No Hardcoding": they are ALWAYS hardcoded in Java and NEVER put in `messages.yml` or any other `.yml` file. Players never see them, so they need no translation or styling config.
- **File Structure**: Keep configurations in separate files (e.g. `config.yml`, `messages.yml`, `menus/<menu>.yml`). All of them must support MiniMessage and hex colors.
- **One File per Menu**: Every GUI menu has its OWN `.yml` file at `<plugin folder>/menus/<menu name>.yml` (in the jar: `src/main/resources/menus/<menu name>.yml`), e.g. `dcOrder/menus/orders.yml`, `dcOrder/menus/collect.yml`. Never put several menus into one shared `gui.yml`. Settings shared by all menus (filler, default item flags, etc.) go to `menus/global.yml`.
- **Config Migration**: Include a `version` key and automatically migrate/add new fields for older configs.
- **Config Readability**: Shallow structure, sensible keys, and comments inside YAML files.
- **Placeholders**: Support for PlaceholderAPI (2.12.3) and internal placeholders inside messages.
- **Logging**: Implement a logging system with INFO/DEBUG/WARN levels toggleable via config.
- **Reload**: Provide a `/pluginname reload` command for safe configuration reloading. In dcUtility this is ONLY the global `/dcutility reload` (it reloads `config.yml`, `messages.yml`, menus and calls `reload()` on every module). Modules NEVER get their own `reload` subcommand, `dcutility.<module>.reload` permission or reload message — put everything a module needs to re-read into its `CoreModule#reload()` instead.
- **Defaults**: Provide "Plug & play" sensible defaults.
- **Performance**: Plugin must be lightweight and optimized.
- **GUI Formatting**: ALWAYS hardcode `<italic:false>` in the name and lore for GUI items to prevent default italics. It is applied centrally in Java (`ChatUtils.color` / the item builder prepends it automatically), so it is never repeated in `.yml` menus.

## Number Formatting
Whenever a plugin shows numbers (prices, balances, amounts) in GUI or messages, `config.yml` MUST contain this section, with these exact keys, these defaults and comments. Every displayed number goes through one formatter class that reads it; never format numbers ad hoc in Java.
```yaml
# Formatowanie liczb w GUI i wiadomościach
number-formatting:
  # modes:
  # 0 - formatted (np. 1,000.42)
  # 1 - short (np. 1K)
  # 2 - raw (np. 1000.4242)
  mode: 1
  # Wzór dla mode 0
  formatted: '#,###.##'
  # Język dla mode 1 (np. en_US, pl_PL)
  short: en_US
  # Symbol waluty używany przy wyświetlaniu cen i salda w GUI
  currency-symbol: "⛃"
```

## TextDisplay (Holograms)
Whenever a feature shows floating text (a `TextDisplay` entity / hologram), its config section MUST expose ALL of the options below, with these exact keys, these defaults and a short comment above or next to each key. Never hardcode any of these values in Java.
```yaml
    # "transparent", "default" (vanilla dark box) or a hex ARGB color like "#80000000"
    background: transparent
    shadow: true # Shadow under the text
    see-through: false # Text visible through blocks
    scale: 1.0 # Text size multiplier
    offset: # Shift from the anchor location, in blocks
      x: 0.0
      y: 1.6
      z: 0.0
    facing: NORTH # NORTH | EAST | SOUTH | WEST: the side the text's front (the readable side, with billboard: FIXED) points to
    billboard-type: CENTER # FIXED, CENTER, HORIZONTAL, VERTICAL
    alignment: CENTER # LEFT, CENTER, RIGHT
    # The distance, in blocks, from which players can see this hologram
    visibility-distance: 10
    update-interval-ticks: 20 # How often (in ticks) the text and its placeholders refresh
```

## Commit Conventions (Conventional Commits)
When writing a changelog or commit messages, use the following prefixes:
- `feat` – New feature
- `fix` – Bug fix
- `refactor` – Code change that neither fixes a bug nor adds a feature
- `docs` – Documentation changes
- `style` – Formatting, no logic changes
- `test` – Adding or fixing tests
- `build` – Changes to the build system
- `chore` – Maintenance tasks not related to source code or tests (e.g. package updates)
- `perf` – Code change that improves performance
- `ci` – CI/CD configuration changes (e.g. GitHub Actions)
- `revert` – Reverting a previous commit

### Commit message after every finished task
- **Always give a commit name and description**: at the end of EVERY finished task (a user request that changed the project) give the user a ready-to-use commit message — a title and a description. Questions that changed nothing need none. Do NOT commit unless the user asks.
- **Language**: the commit message is ALWAYS in **English**, even though the conversation with the user and `CHANGELOG.md` are in Polish.
- **Follow the pattern above**: the title is `<type>(<scope>): <short summary>`, where `<type>` is one of the prefixes listed above, `<scope>` is the module or area (e.g. `mysteryblocks`, `chat`, `build`; leave it out when the change is not tied to one), and the summary is lowercase, imperative mood ("take over", not "took over"), with no trailing period and about 72 characters at most. When one task covers several kinds of change, use the prefix of the main one for the title.
- **Description**: after a blank line, a short paragraph on what was wrong or needed and why, then a bullet list (`- `) of the concrete changes (code, configs, docs). Wrap lines at about 72 characters. For a task that changed only docs/changelog, a one-line description is enough.
- **No attribution trailer**: never add `Co-Authored-By: ...` or any other attribution line to the message.
- **Format**: give the title and the description in TWO separate fenced `text` blocks — first the title (one line), then the description (without repeating the title) — so each can be copied on its own into the separate title and description fields of a Git client. Never put both in one block. Put the two blocks at the very end of the reply (they replace the earlier "Conventional Commits lines" at the end of the reply).

## Custom Colors
When writing messages, configs, or menus, prefer using these exact HEX colors instead of standard `<green>` or `<red>` tags:
- **Green**: `<color:#05fa11>`
- **Red**: `<color:#f01f1f>`
- **Punctuation/symbols**: Separator characters like `:`, `()`, `[]`, `-` etc. should be colored `<dark_gray>`, e.g. `<dark_gray>:</dark_gray>`.

## Module Prefix
Every module/section `prefix` (in `messages.yml`, `functions/*.yml` or code defaults) MUST use exactly this orange gradient format, with the module name in UPPERCASE followed by ` |`:
`<gradient:#FF6E1B:#FFAC27><bold>PRZYKLADOWY PREFIKS |</bold></gradient> <reset>`
Never use other gradients/colors (blue, gold, ...), bracket styles (`[NAME]`) or `<b>` shortcuts for prefixes. Because the prefix already ends with `|`, do not add an extra `<dark_gray>-</dark_gray>` separator after `<prefix>`. Centered banners (e.g. ChatGames rounds) use the same gradient but without the `|`.
**Exception - error prefix**: error messages may use a separate `error-prefix` (exposed as `<error-prefix>`) in exactly this red gradient format: `<gradient:#F01F1F:#FC4930><bold>BŁĄD |</bold></gradient> <reset>`. A message that starts with `<error-prefix>` does not get the normal prefix as well. No other prefix colors are allowed.

## Messages Format Structure
Whenever generating configuration for messages, always adhere to the following standard structure. Every message object can use up to 5 delivery channels + 2 time modifiers:
- `message`: Line in player chat
- `message-list`: Multiple lines in player chat, as a YAML string list (e.g. `- ""`), instead of a single `message` string. Use this whenever a message needs several free-form lines (blank lines, banners, multi-line broadcasts) instead of cramming everything into one `message` string with `\n` escapes. Unlike `message`, `message-list` does **not** auto-prepend the section `prefix` to every line (that would break banners/blank lines) — instead the module `prefix` is exposed as a `<prefix>` placeholder, so a line can place it explicitly wherever it belongs (once, on one line) instead of every message repeating the prefix's literal MiniMessage markup.
- `actionbar`: Action bar text (above health bar)
- `title`: Big text in the middle of the screen
- `time-title`: Fade-in;Stay;Fade-out timing for TITLE (e.g. `0.5;2;0.5`)
- `subtitle`: Small text under the title
- `time-subtitle`: Fade-in;Stay;Fade-out timing for SUBTITLE (e.g. `0.5;2;0.5`)

`message` and `message-list` are alternatives for the same chat channel — use whichever fits (a single-line message vs. several lines), not both at once.

Missing or empty keys mean the channel is not used. If no channel is used, leave it empty or specify null-like structure depending on the implementation.

**Placeholders inside `<click:run_command:'...'>`/`<click:suggest_command:'...'>` do NOT resolve via normal `TagResolver`s** (`MessagesManager.placeholder(key, value)`) — MiniMessage treats the click action's value as a literal string, unlike `<hover:show_text:'...'>` which re-parses its content as a full component. A placeholder like `/cgclick <token>` inside such an argument gets sent to the player with the literal, unresolved `<token>` text still in it, silently breaking whatever reads that argument server-side. Use `MessagesManager.send(sender, path, Map.of("token", value), resolvers...)` instead for any placeholder that lands inside a click argument — it substitutes the raw text before the line reaches MiniMessage. Normal resolvers are fine for everything else on the same line (colors, other placeholders outside the click tag).

## Text Editing
- **Encoding & Polish Characters**: NEVER use PowerShell, Python scripts, or other arbitrary console commands to edit or append text to files. Console output encoding often breaks Polish characters (e.g. `ą`, `ę`, `ł`, `ś`). Always use the specialized built-in editing tools (like `replace_file_content` or `multi_replace_file_content`) to ensure UTF-8 encoding is preserved.

## Command Settings
- **Always update `command-settings.yml`**: Whenever a new command or subcommand is added to the plugin, you MUST define it and its aliases in `src/main/resources/command-settings.yml`.

## Dependencies
- **Database (SQL)**: Whenever adding SQL support to the plugin, you MUST include only the following dependency in `build.gradle` (Paper provides the driver at runtime, so it is `compileOnly` and keeps the plugin jar small):
  ```gradle
  dependencies {
      compileOnly("org.xerial:sqlite-jdbc:3.49.1.0")
  }
  ```
  Do NOT add `mysql-connector-j` or `HikariCP`.
- **Single Database File**: We ALWAYS use exactly one `.db` file (SQLite) for the entire project. Do not create multiple databases for different features.
- **Database File Name**: ALWAYS provide a key in the configuration file that allows setting the name of the `.db` file.
- **Permission Format**: ALWAYS use the format `dc<nazwa>.<funkcja>` for all permissions (e.g., for dcUtility: `dcutility.admin`, `dcutility.center`).
- **No Enable/Disable Logs**: NEVER add `getLogger().info("... enabled!")` or `getLogger().info("... disabled.")` in the `onEnable()` and `onDisable()` methods. The server software handles this automatically. Exception: a WARN-level message about a problem is allowed (a missing dependency the feature needs, e.g. Vault for payouts, or an invalid config value) — it reports a problem, it is not a start/stop message. The `Detected: ...` integration lines (see "Log Detected Integrations") are also allowed.
- **Config Key Comments**: ALWAYS add a brief and specific comment (using `#`) above or next to each configuration key describing what it does. Keep it SHORT AND SPECIFIC.
