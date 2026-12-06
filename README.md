# NexusControl

Premium all-in-one management plugin for Paper 1.21.11, targeting Java 25.

## Current foundation
- OP-default admin permission (`nexuscontrol.admin`).
- In-game dashboard entry point (`/nexuscontrol`, aliases `/nexus`, `/nc`).
- SQLite-backed player JOIN/LEAVE history that survives server restarts.
- In-memory activity log foundation designed to clear on restart.
- Initial module dashboard layout for World, Server, Player, Economy, Utility, Console, Files, Security/Audit and Performance.

## Build
Run with Gradle and Java 25:

```bash
gradle clean build
```

The plugin JAR is produced in `build/libs/`.

## Important implementation notes
This is the initial project foundation, not the completed feature set. Console command execution and file editing must remain permission-gated and protected by path validation. Never expose secrets from configuration files or console output. Per-plugin CPU attribution is not provided by the Bukkit/Paper API.
