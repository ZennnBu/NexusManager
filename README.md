# NexusControl

All-in-one management plugin for Paper 1.21.11, targeting Java 25.

## Features

- OP-default management dashboard.
- World management: per-world time, rain and thunder controls.
- Server management: whitelist, maintenance announcement, actual maintenance login lock and uptime.
- Player management: online player inspection, restore health/food, teleport to staff, kick and Survival/Creative toggle.
- Permanent SQLite join/leave history with session durations.
- In-memory player activity history that resets on restart; persistent SQLite audit history.
- Vault economy balance view and fixed 100-unit deposits/withdrawals (requires Vault + economy provider).
- Utilities: clear weather, day and night across loaded worlds.
- Diagnostics: JVM heap, available processor count, online players, loaded worlds, loaded chunks and entities.
- Restricted GUI YAML browser/editor: browse approved plugins/<name>/config.yml files, select a scalar key and enter the new value in chat. Secret-related keys are redacted/blocked; a backup is created before edits. Command fallback: /ncfile list, /ncfile view <plugin>, /ncfile set <plugin> <yaml.path> <value>.
- ZIP backup center: creates asynchronous plugins-directory backups under plugins/NexusControl/backups/. Limits: 1.5 GB uncompressed and 20,000 files.
- Restore staging: /ncbackup stage <backup-file.zip> safely extracts a selected archive to plugins/NexusControl/restore-staging/<backup-name>/. It does not overwrite live files; stop the server and review/copy staged files during maintenance.
- Scheduled automation: enable/disable and select clear-weather/day/night/notice actions in the GUI; /ncauto interval <5-1440> sets the interval. Disabled by default.
- Server Timeline: combines recent management audit events and permanent player join/leave events.
- Notifications Center: recent management audit events.
- Staff Analytics: per-staff management action counts and last action over the previous 24 hours.
- Smart Search: /ncsearch <keyword> searches online players, worlds, recent audit events and plugin config folder names.
- Console command dispatch: /ncconsole <server-command> executes as console for authorized staff and records the command root only.

## Platform and safety limitations

- Paper/Bukkit plugins cannot read a hosting panel's raw console stream or reliably report host-wide CPU/RAM or per-plugin CPU attribution. Use the host panel for raw logs and host metrics.
- Diagnostics show JVM and Paper world metrics, not host-level resource usage or a historical TPS graph.
- Backup snapshots the plugins directory only, not world data or a consistent full-server image. Archives may contain plugin secrets; keep them private.
- Restore is staged, not applied live. Stop the server, review staged files and restore manually to avoid overwriting loaded plugin files.
- YAML GUI editing supports scalar values entered in chat; it is not a full YAML document text editor. Changes may require a plugin/server restart.
- Notifications display recent audit events; they are not an external push-notification service.
- Staff analytics count recorded management audit actions, not every player command or block interaction.
- Economy requires Vault and a compatible economy provider.
- Maintenance lock blocks new logins unless the player has nexuscontrol.maintenance.bypass; existing players are not kicked.
- If a server crashes before a quit event fires, the last player session may remain open in history.

## Build

Java 25: gradle clean build

Shaded JAR: build/libs/NexusControl-1.0.0.jar

## Permissions

- nexuscontrol.admin — dashboard and GUI management actions (default: OP).
- nexuscontrol.console — console command dispatch (default: OP).
- nexuscontrol.files — restricted YAML config browsing/editing (default: OP).
- nexuscontrol.backup — backup creation and restore staging (default: OP).
- nexuscontrol.automation — scheduled automation configuration (default: OP).
- nexuscontrol.search — Smart Search (default: OP).
- nexuscontrol.maintenance.bypass — bypass maintenance login lock (default: OP).
