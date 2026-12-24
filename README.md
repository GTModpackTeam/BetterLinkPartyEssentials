# BetterLinkPartyEssentials

BetterLinkPartyEssentials (BLPE) is a Minecraft 1.12.2 Forge addon for [BetterLinkPartyClaim](https://github.com/GTModpackTeam/BetterLinkPartyClaim) (BLPC). It adds personal and shared party homes, warps, spawn/back/random teleport, player-to-player teleport requests and a party teleport command to BLPC parties.

BLPC stays focused on parties, chunk claims and protection; BLPE is a separate addon built on BLPC's public API, so server owners can install or update it independently.

## Features

### Personal homes

- `/sethome [name]` saves a home at your current position. The default name is `home`.
- `/home [name]` teleports to a saved home.
- `/delhome [name]` removes a home.
- `/homes` lists your homes.
- Names are case-insensitive and limited to 1-32 characters (`a-z`, `0-9`, `_`, `-`).

### Shared party homes

- `/psethome [name]` saves a shared home for your party.
- `/phome [name]` teleports to a shared party home.
- `/pdelhome [name]` removes a shared party home.
- `/phomes` lists your party's shared homes.
- Setting and deleting requires the configured minimum party role (`ADMIN` by default; owners always qualify).
- Party homes are stored by the party's UUID and are deleted automatically when the party disbands (including BLPC backing party IDs).
- `/ptp <player>` teleports you to an online member of your own party.

### Warps

- `/warp [name]` teleports to a global warp; `/warp list` or `/warps` lists all warps.
- `/setwarp <name> [x y z [dimension]]` creates or replaces a warp. With only a name, it uses your current position and dimension.
- `/delwarp <name>` removes a warp.
- Setting and deleting warps requires the admin permission node (OP by default).

### Spawn, back and random teleport

- `/spawn` teleports to the configured spawn dimension's world spawn.
- `/back` returns to your latest recorded teleport or death location. Successful teleports (except `/back` itself) and deaths are recorded, newest first.
- `/rtp` searches for a random safe location around the world spawn, inside the world border and away from water-like biomes by default.

### Teleport requests

- `/tpa <player>` asks to teleport to another player.
- `/tpahere <player>` asks another player to teleport to you.
- `/tpaccept [player]` accepts the latest request, or a specific player's request.
- `/tpdeny [player]` denies the latest request, or a specific player's request.
- `/tpcancel [player]` cancels one of your outgoing requests (all of them when no player is given).
- Requests expire after the configured timeout. Requests and warmup timers are kept in memory and are cleared on server restart or when a player logs out.

### Admin teleport

`/tpl` requires the admin permission node (OP by default). Supported forms:

- `/tpl <target>` — teleport yourself to an online player.
- `/tpl <source> <target>` — teleport one online player to another.
- `/tpl <x> <y> <z>` — teleport yourself to coordinates in your current dimension.
- `/tpl <x> <y> <z> <dimension>` — teleport yourself to coordinates in another dimension.
- `/tpl <source> <x> <y> <z>` — teleport a player to coordinates in their current dimension.
- `/tpl <source> <x> <y> <z> <dimension>` — teleport a player to coordinates in a dimension.

### Shared teleport behavior

- Per-type warmup: the player must stay still and not take damage during the countdown.
- Per-type cooldown, enabled flag, and cross-dimension allowance.
- Safe landing search: the destination is adjusted to a safe standing position above solid ground. Unsafe or out-of-world destinations are rejected.
- Teleporting riders are dismounted safely before moving.
- All destinations, homes, warps and party homes are stored in a `WorldSavedData` file in the world directory.

## Requirements

- Minecraft 1.12.2 with Forge
- **Required:** [BetterLinkPartyClaim](https://github.com/GTModpackTeam/BetterLinkPartyClaim) 0.19.0-beta or newer
- **Required:** [ModularUI](https://www.curseforge.com/minecraft/mc-mods/modularui) 3.1.6 (declared by BLPC)
- **Required by BLPC:** [MixinBooter](https://www.curseforge.com/minecraft/mc-mods/mixin-booter) 10.7
- Java 8 compatible runtime

## Permissions

Nodes are registered with Forge's `PermissionAPI` at initialization with default level `OP`:

| Node | Purpose |
| --- | --- |
| `blpe.command.admin` | Use admin commands (`/setwarp`, `/delwarp`, `/tpl`) |
| `blpe.teleport.cross_dim` | Bypass cross-dimension restrictions for teleports |
| `blpe.teleport.bypass_warmup` | Skip teleport warmups |
| `blpe.teleport.bypass_cooldown` | Skip teleport cooldowns |

Player commands require no permission node.

## Configuration

BLPE creates its configuration under `config/blpe/blpe.cfg` and supports the Forge configuration GUI.

- **General:** maximum personal homes (`3`, `0` disables), maximum party homes (`5`, `0` disables), minimum party role to edit party homes (`ADMIN`), TPA request timeout (`60` seconds), maximum back history (`16`), `/spawn` dimension (`0`).
- **Teleport:** per-type `enabled`, `warmupSeconds`, `cooldownSeconds` and `allowCrossDimension` for home, party home, warp, spawn, back, TPA, party teleport, RTP and admin teleport.
- **RTP:** dimension (`0`; `-1` follows the player's current dimension), minimum/maximum distance from world spawn, maximum attempts and whether to avoid water-like biomes.

## Current limitations

- Miscellaneous FTB Utilities-style utility commands (fly, god, heal, inventory, trash, nick, mute, killall, recording, shutdown, and so on) are intentionally not included in this first release. BLPE focuses on teleportation and party sharing.
- `/rtp` does not yet avoid BLPC claimed chunks, because BLPC 0.19.0 does not expose a public claim-query API. It does respect the world border, avoid water-like biomes and reject liquid or unsafe columns.
- There is no BLPC Addons-menu UI yet; all features are command/config based.
- Teleport warmups and pending TPA requests are not persisted across server restarts. Saved homes, warps, party homes, back history and cooldown timestamps are persisted.

## Building

This project uses the [GTNH/GTModpackTeam Buildscripts](https://github.com/GTModpackTeam/Buildscripts) with RetroFuturaGradle. A Java 25 JDK is required to run the Gradle build; the produced mod targets Java 8.

```bash
./gradlew build
./gradlew runClient
```

## Credits

- Built on the [BetterLinkPartyClaim](https://github.com/GTModpackTeam/BetterLinkPartyClaim) party system and public API.
- Behavior inspired by [FTB Utilities](https://github.com/FTBTeam/FTB-Utilities) teleport commands.
- Uses the [GTModpackTeam Buildscripts](https://github.com/GTModpackTeam/Buildscripts) template.
