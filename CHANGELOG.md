# Changelog

All notable changes to BetterLinkPartyEssentials (blpe) are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.1.0-beta]

### Added

- Personal homes: `/home`, `/sethome`, `/delhome`, `/homes`.
- Shared party homes: `/phome`, `/psethome`, `/pdelhome`, `/phomes`, with cleanup on party disband and member leave handling.
- Party teleport: `/ptp <player>` for online members of the same party.
- Global warps: `/warp [name|list]`, `/warps`, `/setwarp`, `/delwarp`.
- Spawn, back and random teleport: `/spawn`, `/back`, `/rtp`.
- Teleport requests: `/tpa`, `/tpahere`, `/tpaccept`, `/tpdeny`, `/tpcancel`.
- Admin teleport: `/tpl` for self, player-to-player and coordinate targets.
- Configurable per-type warmups, cooldowns, enabled flags and cross-dimension rules.
- Safe landing search, world border checks for RTP, optional water-biome avoidance, rider dismounting.
- Forge permission nodes for admin commands, cross-dimension bypass, warmup bypass and cooldown bypass.
- Persistent storage for homes, party homes, warps, back history and cooldown timestamps via `WorldSavedData`.
- English and Japanese language files.

### Limitations

- No miscellaneous utility/admin commands (fly, god, heal, inventory, trash, etc.) in this release.
- RTP does not avoid BLPC claimed chunks until BLPC provides a public claim-query API.
- No BLPC Addons-menu GUI yet.

[0.1.0-beta]: https://github.com/GTModpackTeam/BetterLinkPartyEssentials/releases/tag/v0.1.0-beta
