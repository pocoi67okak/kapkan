# ⛓ Kapkan — Invisible Bear Trap Plugin

Spigot plugin for Minecraft 1.21.8 that adds invisible bear traps.

## Features

- **Invisible traps** — place hidden traps that are undetectable by other players
- **Devastating effects** — triggers blindness, weakness, mining fatigue, and complete immobilization for 30 seconds
- **Owner notifications** — trap owner gets notified when someone triggers their trap
- **Visual feedback** — particle effects and sounds on placement and activation
- **Admin commands** — give traps, clear them, or release trapped players

## Commands

| Command | Description | Permission |
|---------|-------------|------------|
| `/kapkan give <player> [amount]` | Give trap items to a player | `kapkan.admin` |
| `/kapkan clear [radius]` | Remove all traps within radius (default: 50) | `kapkan.admin` |
| `/kapkan release <player>` | Free a trapped player | `kapkan.admin` |

## Permissions

| Permission | Description | Default |
|------------|-------------|---------|
| `kapkan.admin` | Admin commands (give/clear/release) | OP |
| `kapkan.use` | Place traps | Everyone |

## Effects on Trigger

When a player steps on a trap:
- 🔴 **Blindness** — 30 seconds
- 🔴 **Immobilization** — 30 seconds (cannot move, can look around)
- 🔴 **Weakness II** — 30 seconds
- 🔴 **Mining Fatigue III** — 30 seconds

## Building

```bash
mvn clean package
```

The compiled JAR will be in `target/Kapkan-1.0.0.jar`.
