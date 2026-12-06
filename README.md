# NexusControl

Professional all-in-one management plugin for Paper 1.21.11, targeting Java 25.

## Working modules

- OP-default `/nexuscontrol` dashboard with World, Server, Player, Economy, Utility, Console, File, Audit and Performance sections.
- World controls: per-world time advance, rain toggle and thunder toggle.
- Server controls: whitelist toggle, audited maintenance broadcast and uptime display.
- Player controls: online-player overview, restore health/food, teleport target to staff, kick and survival/creative toggle.
- Permanent SQLite JOIN/LEAVE history with paired session-duration display.
- Current-session activity log: commands (root only), join/leave/kick, block placement, block breaking and deaths. This log clears on restart.
- Persistent SQLite audit history for console command dispatch and management actions.
- Permission-gated `/ncconsole <server-command>`; command arguments are not stored in audit records.
- Utility shortcuts for clear weather, day and night across loaded worlds.
- JVM heap, online-player and loaded-world diagnostics.
- Build workflow is manual-only (`workflow_dispatch`); pushing source does not automatically run a build.

## Platform boundaries and unfinished modules

This is an actively developed project; the following are not represented as complete features:
- Paper/Bukkit does not expose the host panel's raw console log stream. Full console output must be read in the hosting panel.
- File Manager/YAML editor is not enabled. It needs a strict allowlist, path traversal protection, secret redaction and safe save/reload handling before it can be exposed.
- Economy UI currently detects Vault only; balance and transaction controls still need a Vault provider integration.
- Maintenance is currently a broadcast notice, not a server lock or maintenance mode.
- TPS history, system-wide CPU/RAM, per-plugin CPU attribution, backups, automation and advanced staff analytics are not implemented.
- The session query pairs JOIN/LEAVE events within reconnect boundaries. Abrupt host crashes can still leave an incomplete final session if the quit event never fires.

## Build

Use Java 25 and run:

```bash
gradle clean build
```

The shaded plugin JAR is produced in `build/libs/NexusControl-1.0.0.jar`.

## Permissions

- `nexuscontrol.admin` — dashboard and management actions (default: OP).
- `nexuscontrol.console` — console command dispatch (default: OP).
- `nexuscontrol.files` — reserved for the future restricted file manager (default: OP).
