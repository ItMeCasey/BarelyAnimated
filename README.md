<p align="center">
  <img src="branding/banners/banner.png" alt="Barely Animated" width="100%">
</p>

Smoother procedural animations for players and mobs, articulated elbows and knees, and 12 multiplayer-synced emotes.

- **Wiki:** https://itmecasey.com/wiki/barelyanimated/
- **Issues:** https://github.com/ItMeCasey/BarelyAnimated/issues
- **Requires:** Barely Core (and Fabric API on Fabric)
- **License:** MIT

## Features
- **Player articulation:** Runtime-split elbows and knees on skin and outer sleeve/pants layers (worn armor untouched). Choose `CLASSIC`, `SEGMENTED` (default), or `SMOOTH_BEND` in the config.
- **Movement & first-person polish:** Idle breathing, stride/strafe polish, swimming freestyle strokes, treading water, flying, climbing, landing squash, bow draw, swing follow-through, low-HP limp, riding posture, hit flinches, 4 death-fall variants, first-person breathing, and main-hand hiding during emotes.
- **12 synced emotes:** Wave, Sit, Point, Cheer, Clap, Shrug, Bow, Facepalm, Dance, Lay Down, Salute, and Think via the radial wheel (`B`) or `/emote <id>`.
- **Mob animations:** Breathing, stride bounce, head tilt, hurt recoil, death falls, humanoid elbows/knees, quadruped grazing head-dips, wolf tail wags, and head-first turning across bipeds, quadrupeds, villagers, illagers, iron golems, creepers, spiders, wolves, chickens, and horses.
- **Custom Mixamo & Roblox emotes:** JSON keyframe clips in `config/barelyanimated/emotes/` with `/emote reload` sync and converter scripts in `tools/`.

## Builds
All 18 builds (`neoforge`, `forge`, `fabric` × `1.20.1`, `1.21.1`, `26.1.2`, `26.2`, `26.3`, `26.4`) pass all five `modflow` gates (`lint`, `review`, `server`, `client`, `join`).
