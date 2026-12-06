# NexusControl

Premium all-in-one management plugin for Paper 1.21.11, targeting Java 25.

## Implemented foundation
- OP-default `/nexuscontrol` dashboard with World, Server, Player, Economy, Utility, Console, File, Audit and Performance sections.
- SQLite-backed player JOIN/LEAVE history, retained across server restarts.
- In-memory player command/join/leave activity log, cleared when the plugin/server restarts.
- SQLite audit database for privileged console command dispatches.
- Permission-gated `/ncconsole <server-command>` command (`nexuscontrol.console`).
- Basic world overview/time action, online player overview, uptime, heap and online/world counters.
- Java 25 GitHub Actions build workflow; SQLite JDBC is bundled into the plugin JAR.

## Important current limitations
This repository is an actively built foundation, not a finished implementation of every planned module.
- Bukkit/Paper does not expose the host's raw console log stream to plugins; the Console Viewer explains this limitation. `/ncconsole` dispatches commands but does not reproduce the host console UI.
- The in-game File Manager is intentionally disabled until a hardened path allowlist, secret redaction and safe editor workflow are implemented.
- Economy actions require a Vault economy provider and are not yet wired.
- Backup, automation, advanced world editing, full staff analytics and detailed performance history remain planned.
- System RAM/CPU and per-plugin CPU attribution are not equivalent to JVM heap metrics and are not claimed by this build.

## Build
Use Java 25 and run:

```bash
gradle clean build
```

The shaded plugin JAR is produced in `build/libs/NexusControl-1.0.0.jar`.

## Permissions
- `nexuscontrol.admin` — dashboard access (default: OP).
- `nexuscontrol.console` — audited console command dispatch (default: OP).
- `nexuscontrol.files` — reserved for the future file manager (default: OP).
