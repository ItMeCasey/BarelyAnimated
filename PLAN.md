# Barely Animated

Smoother procedural animations for players and mobs, segmented elbows and knees, and 12 multiplayer-synced emotes.

- Mod id: `barelyanimated`
- First target: NeoForge 26.3, on Barely Core. Other loaders and versions are ported after the first release, when asked.
- License: MIT

## What it does
Barely Animated brings smoother, more natural procedural animations to players and mobs across Minecraft, built on the animation techniques proven in the Operator's series (`OperatorsArmory`, `OperatorsInfirmary`, `OperatorsTheater`). Players get runtime-segmented elbows and knees (base skin plus outer sleeve/pants layers), fluid movement states, subtle first-person polish, hit flinches, death falls, and multiplayer-synced emotes via a radial wheel.

## Content
- **Player segmented limbs (elbows & knees):** Runtime cube-splitting of `rightArm`/`leftArm` at `ELBOW_PIVOT_Y = 4.0F` and `rightLeg`/`leftLeg` at `KNEE_PIVOT_Y = 6.0F` with interpolated side-face skin UVs and inner joint caps so bent limbs never look hollow. Splits base limbs and outer sleeve/pants layers; leaves worn armor layers untouched for maximum compatibility.
- **Player third-person movement & poses:**
  - Idle breathing (chest pitch, arm drop, slow head drift), fading smoothly when moving or crouched.
  - Smoother walk/sprint/strafe stride with dynamic elbow and knee flexion and subtle torso sway.
  - Jump/fall/land anticipation and recovery bends.
  - Crouch/sneak knee bend and arm tuck, swim glide, and ladder climbing (contralateral arm reach + knee drive).
  - Item-use polish: eating/drinking bob, raised torch/lantern carry, and smoother swing follow-through.
  - Hit-impact flinch recoil driven by `hurtTime` and 4 deterministic seed-keyed death-fall variations (`staggerBackCollapse`, `kneelFaceplant`, `spinSideFold`, `heavySnapBack`).
- **First-person polish:** Subtle idle breathing, gentle micro-sway, and smooth enter/exit envelopes for swings and item use (eating, drinking, shields, tools).
- **12 player emotes (radial wheel + `/emote` command):**
  - Wave, Sit, Point, Cheer, Clap, Shrug, Bow, Facepalm, Dance, Sleep/Lay Down, Salute, Think.
  - Triggered via a radial emote wheel keybind (default `B`, configurable) or `/emote <id>` / `/emote stop`.
  - Synced across multiplayer via Barely Core networking so other players see emotes in real time. Moving or jumping cleanly cancels looping/stationary emotes where appropriate (while allowing hand gestures like Wave/Point/Salute while walking).
- **Core mob & creature animations:**
  - Smooth procedural layering on vanilla models (no custom entity meshes required): breathing, head look smoothing, stride bounce/bob, hurt flinch, and 4 death-fall variations.
  - Core bipeds (zombie, skeleton, pillager, villager, piglin, enderman, iron golem) and quadrupeds (cow, pig, sheep, wolf, horse, creeper, spider, chicken).
- **Config (`BarelyCoreConfigs`):** Toggles for player elbows/knees, player movement polish, first-person polish, mob animations, flinch/death falls, emotes, plus an overall animation intensity slider (0.0–1.5).
- **Compatibility:** Auto-detects `OperatorsArmory` (and avoids double-splitting limbs or overriding active OA/OI/OT stances, weapon holds, or medical use animations) while keeping elbows/knees clean. No custom items/blocks/recipes, so BEI/JEI/REI/EMI and SMWTI/Jade are not applicable (noted here for `PLAN.md`).

## How it plays
- Completely automatic for movement, joints, first-person polish, flinches, death falls, and mob animations—no items to craft or equip.
- Press the emote wheel key (`B`) to open the radial picker with all 12 emotes, or run `/emote <name>` in chat (`/emote stop` to cancel).
- In multiplayer, the server broadcasts emote start/stop packets to nearby players so everyone sees the same pose smoothly ramp in and out.
- Works out of the box with custom player skins (both classic and slim arms) and worn armor.

## First iteration
- **Target:** NeoForge 26.3 with Barely Core (`com.itmecasey.barelyanimated`).
- Pure-Java, unit-tested animation math in `common/`:
  - `JointSolver` (elbow/knee bends across stances, locomotion, climbs, consumes, emotes).
  - `IdleAnim` (breathing, drift, first-person micro-sway).
  - `MovementPoses` (climb, hold-light, consume, jump/fall/land, swim).
  - `ImpactAnim` & `DeathAnim` (hurt flinch + 4 deterministic death falls).
  - `EmoteCatalog` & `EmotePoses` (all 12 emotes with smooth enter/exit envelopes, looping flags, and walk-cancel rules).
  - `MobAnimMath` (biped & quadruped idle/walk/flinch/death layering).
- NeoForge 26.3 client layer:
  - `SegmentedLimbs` cube-splitter + `PlayerModelMixin` with OA detection/handoff.
  - First-person item/hand sway hook.
  - `EmoteWheelScreen` radial picker + `B` keybind + `/emote` command + Barely Core C2S/S2C emote sync payload.
  - Mob model mixin layer for core bipeds and quadrupeds.
  - `BarelyCoreConfigs` configuration.
- Automated unit tests, headless self test, and hidden-desktop client smoke check.

## Later
- Expand procedural mob animations to remaining vanilla mobs (aquatic, flying, slimes, ghasts, boss mobs like warden/wither/dragon).
- Optional segmented elbows/knees toggle for humanoid mobs (zombies, skeletons, pillagers, villagers, piglins).
- Data-driven custom emote definitions (JSON) and/or ModJS/Arc Effects hooks.
- Ports to NeoForge/Forge 26.2, 26.1.2, 1.21.1, and Fabric (after first release).

## Dependencies
- **Required:** Barely Core (from `https://itmecasey.com/maven`).
- **Optional:** None required. Auto-detects `OperatorsArmory` (if installed) to avoid double-splitting player limbs or overriding active weapon/stance poses.
- **No guide book.**

## Look
- Vanilla-faithful low-poly articulated look: segmented player arms/legs keep exact skin pixels, interpolated side UVs, and capped inner joints so bending looks natural from every angle.
- Emote radial wheel follows the ItMeCasey dark-slate + cyan palette (`#0f0e1a` / `#181626` background, `#2ec4d6` cyan accents, crisp borders).
- All animation curves are pure procedural Java using `smoothStep`, cubic easing, and bounded sine waves—zero NaNs, smooth ramps, no jerky snaps.

## Questions asked
- Q: Should the Barely Animated GitHub repository be public or private? A: Public — matches the rest of the Barely series on GitHub.
- Q: Which Minecraft version should Barely Animated start on? A: Start on NeoForge 26.3 (modflow default), port later.
- Q: What should Barely Animated depend on or integrate with beyond Barely Core? A: Standalone on Barely Core only (no extra dependencies).
- Q: Does Barely Animated need a guide book? A: No guide book — animation mod with config and emote key/wheel.
- Q: How broad should the first playable version of Barely Animated be? A: Player + core mobs (bipeds + quadrupeds) in v1, expand to remaining creatures next.
- Q: How should players trigger and share emotes? A: Radial emote wheel key (B) + `/emote` command, synced in multiplayer.
- Q: How should Barely Animated handle mobs and creatures? A: Full vanilla model style: smooth procedural bends, breathing, strides, flinches & 4 death falls (no custom entity meshes).
- Q: Should first-person hands/view also get the smoother breathing, swing, and item-use animations? A: Yes — first-person subtle breathing, item-use sway, and swing polish alongside third-person.
- Q: Which starter emote set should ship in the first build? A: 12 emotes: Wave, Sit, Point, Cheer, Clap, Shrug, Bow, Facepalm, Dance, Sleep/Lay Down, Salute, Think.
- Q: How should elbow and knee segmentation handle player skins and worn armor? A: Split base skin + sleeve/pants outer layers (like OperatorsArmory); leave armor pieces untouched for max compat.
- Q: If someone runs Barely Animated alongside OperatorsArmory (which also splits elbows/knees), how should it behave? A: Auto-detect and step aside for OperatorsArmory/Infirmary/Theater poses when active, while keeping elbows/knees clean.
- Q: What settings should be exposed in the config? A: BarelyCoreConfigs toggles for player joints, player movement, first-person polish, mob animations, flinch/death falls, emotes, and animation intensity slider.

## Compatibility (required for the first release)

- [x] BEI, JEI, REI, EMI (whatever this Minecraft version and loader has), or "adds no items, blocks, fluids or recipes" — adds no items, blocks, fluids or recipes.
- [x] SMWTI or Jade, or "adds no blocks or entities" — adds no blocks or entities.
- [x] ModJS global, then the KubeJS bridge and datapack JSON — custom emotes are data-driven JSON in `config/barelyanimated/emotes/` with `/emote reload` sync and Mixamo/Roblox converters (`tools/`).
