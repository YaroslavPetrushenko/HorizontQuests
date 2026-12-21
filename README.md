# HorizontQuests

A quest system for Paper-compatible 1.21.1 servers (Paper / Spigot / Arclight), Java 21. The plugin provides YAML quest packs, categories, objectives, rewards, conditions, player progress and SQLite storage.

## Status

Version 1.0.0 is a working plugin framework. Core commands, YAML quest loading, the database and some integrations are implemented. The Create, Aeronautics, Sable, Cold Sweat and Frozzify integrations still contain TODO stubs; test the plugin on a staging server before using it in production.

## Features

- Quest categories: story, daily, weekly, event, combat, economy and national.
- Objectives, rewards, conditions, cooldowns and player progress history.
- Quest loading from YAML packs; default packs are created in `plugins/HorizontQuests/packages/` on first start.
- Player data stored in SQLite (`plugins/HorizontQuests/data.db`).
- Integrations with PlaceholderAPI, Vault, LuckPerms, DeluxeMenus, Towny, TownyConquest, EssentialsX, Citizens, Sentinel and Dynmap.

## Requirements

- Paper / Spigot / Arclight 1.21.1, Java 21.
- The plugins listed under `depend` in `src/main/resources/plugin.yml`: PlaceholderAPI, Vault, LuckPerms, DeluxeMenus, Towny, TownyConquest, EssentialsX, Citizens, Sentinel. Without them, the server will not enable HorizontQuests.

## Building

Requires JDK 21 and Maven 3.9+:

```bash
mvn clean package
```

The output file is `target/HorizontQuests-1.0.0.jar`.

## Installation

1. Install the required plugins listed in "Requirements".
2. Place `HorizontQuests-1.0.0.jar` in the server's `plugins/` folder.
3. Start the server: it will create `config.yml`, `messages.yml` and the `packages/` folder.
4. Edit the configuration if needed and run `/questadmin reload`.

## Commands

Main command: `/quests` (aliases `/q`, `/quest`).

| Command | Purpose |
|---|---|
| `/quests menu` | Open the quest menu. |
| `/quests list [category]` | List available quests. |
| `/quests accept <id>` | Accept a quest. |
| `/quests abandon <id>` | Abandon a quest. |
| `/quests progress <id>` | Show progress. |
| `/quests journal` | Completed-quest journal. |
| `/quests rewards <id>` | View rewards. |
| `/quests help` | Show help. |

Administration: `/questadmin` (aliases `/qa`, `/questadmin`) with the subcommands `create`, `edit`, `delete`, `reload`, `give`, `complete`, `reset`, `list`.

Player permissions: `horizontquests.menu`, `horizontquests.list`, `horizontquests.accept`, `horizontquests.abandon`, `horizontquests.progress`, `horizontquests.journal`, `horizontquests.rewards`, `horizontquests.help`. Administrator permissions: `horizontquests.admin.*`. Full list: `src/main/resources/plugin.yml`.

## Configuration

- `src/main/resources/config.yml` — core quest settings, GUI, rewards, integrations and database.
- `src/main/resources/messages.yml` — message texts.
- `src/main/resources/plugin.yml` — commands, permissions and dependencies.
- Quests are defined in YAML files under `plugins/HorizontQuests/packages/`.

## License

MIT — see [LICENSE](LICENSE).
