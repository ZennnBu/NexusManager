# NexusControl

All-in-one management plugin for Paper 1.21.11, targeting Java 25.

## Implemented features

- OP-default `/nexuscontrol` GUI dashboard.
- World management: advance time, toggle rain and toggle thunder per loaded world.
- Server management: whitelist toggle, maintenance announcement and plugin uptime.
- Player management: inspect online players, restore health/food, teleport target to staff, kick and toggle Survival/Creative.
- Player session history stored in SQLite across restarts, with paired join/leave duration display.
- Current-session activity log for command roots, join/leave/kick, block placement/breaking and deaths. This activity log resets on restart.
- Persistent SQLite audit history for management actions, economy transactions, YAML edits and console command dispatch.
- Optional Vault economy integration: view online balances and apply fixed 100-unit deposits/withdrawals. Requires Vault plus a registered economy provider.
- Utility actions: clear weather, set day and set night in all loaded worlds.
- JVM heap, online-player and loaded-world diagnostics.
- `/ncconsole <server-command>` dispatches commands as console for users with `nexuscontrol.console`; only the command root is recorded.
- Restricted plugin YAML configuration tools:
  - `/ncfile list` lists plugin folders with a regular `config.yml`.
  - `/ncfile view <plugin-folder>` displays up to 80 scalar entries and redacts keys matching common secret-name patterns.
  - `/ncfile set <plugin-folder> <yaml.path> <value>` edits one YAML value and creates `config.yml.nexuscontrol.bak` first.
  - Access is limited to immediate `plugins/<name>/config.yml` files, rejects symbolic links and path traversal, and limits files to 1 MB. Secret-related key paths are blocked.
- GitHub Actions workflow is manual-only (`workflow_dispatch`); source pushes do not start builds automatically.

## Important limitations

- Paper/Bukkit does not expose a hosting panel's raw console log stream. Use the host panel for full console output.
- YAML editing is a restricted command-based editor, not a full in-GUI text editor. Edited values are not automatically applied to the target plugin; restart that plugin/server when required. A backup is created before saving.
- Economy tools require Vault and a compatible economy provider to be installed.
- The maintenance control is an announcement, not a maintenance lock or whitelist automation.
- Performance view reports JVM heap and server counts. It does not claim host-wide CPU/RAM, per-plugin CPU attribution or historical TPS graphs.
- Backups, scheduled automation and full staff analytics are not included.
- If a server crashes without firing player quit events, the last session may remain open in history until corrected by a later session; no quit event can be reconstructed reliably.

## Build

Use Java 25:

```bash
gradle clean build
```

The shaded JAR is `build/libs/NexusControl-1.0.0.jar`.

## Permissions

- `nexuscontrol.admin` — dashboard and GUI management actions (default: OP).
- `nexuscontrol.console` — console command dispatch (default: OP).
- `nexuscontrol.files` — restricted plugin YAML config commands (default: OP).
