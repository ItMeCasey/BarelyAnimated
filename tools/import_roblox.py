#!/usr/bin/env python3
"""
Convert a Roblox R15 KeyframeSequence JSON export into a Barely Animated JSON keyframe file.
Roblox R15 maps almost 1:1 to Barely Animated's articulated Minecraft player rig.

Usage:
  python tools/import_roblox.py input.json --id roblox_wave --name "R15 Wave" --loop --out config/barelyanimated/emotes/roblox_wave.json

Expected input JSON shape (from any Roblox Studio KeyframeSequence dumper):
{
  "looping": true,
  "keyframes": [
    {
      "time": 0.0,
      "poses": {
        "Head": [0, 0, 0],
        "UpperTorso": [0, 0, 0],
        "RightUpperArm": [-150, 0, -25],
        "RightLowerArm": [-20, 0, 0],
        "LeftUpperArm": [0, 0, 0],
        "LeftLowerArm": [0, 0, 0],
        "RightUpperLeg": [0, 0, 0],
        "RightLowerLeg": [0, 0, 0],
        "LeftUpperLeg": [0, 0, 0],
        "LeftLowerLeg": [0, 0, 0],
        "HumanoidRootPartY": 0.0
      }
    }
  ]
}
"""
import argparse
import json
import pathlib

R15_MAP = {
    "head": "head",
    "uppertorso": "body",
    "torso": "body",
    "rightupperarm": "rightArm",
    "leftupperarm": "leftArm",
    "rightlowerarm": "rightElbow",
    "leftlowerarm": "leftElbow",
    "rightupperleg": "rightLeg",
    "leftupperleg": "leftLeg",
    "rightlowerleg": "rightKnee",
    "leftlowerleg": "leftKnee",
    "humanoidrootparty": "bodyYOffset",
}


def convert_roblox(raw: dict, emote_id: str, display_name: str, looping: bool, cancel_on_move: bool):
    frames = raw.get("keyframes", [])
    keyframes = []
    duration = 0.0
    for f in frames:
        t = float(f.get("time", f.get("t", 0.0)))
        duration = max(duration, t)
        kf = {"t": round(t, 3)}
        poses = f.get("poses", f)
        for bone, val in poses.items():
            mapped = R15_MAP.get(bone.lower())
            if not mapped:
                continue
            if mapped == "bodyYOffset":
                # Roblox +Y is up; Minecraft ModelPart +bodyYOffset moves down
                kf[mapped] = round(-float(val) * 16.0, 2)
            elif mapped in ("rightElbow", "leftElbow"):
                v = val[0] if isinstance(val, list) else float(val)
                kf[mapped] = round(-abs(float(v)), 2)
            elif mapped in ("rightKnee", "leftKnee"):
                v = val[0] if isinstance(val, list) else float(val)
                kf[mapped] = round(abs(float(v)), 2)
            elif isinstance(val, list) and len(val) >= 3:
                kf[mapped] = [round(float(val[0]), 2), round(float(val[1]), 2), round(float(val[2]), 2)]
        keyframes.append(kf)

    return {
        "id": emote_id,
        "displayName": display_name or emote_id,
        "looping": looping or bool(raw.get("looping", False)),
        "cancelOnMove": cancel_on_move,
        "units": "degrees",
        "duration": round(float(raw.get("duration", duration)), 3),
        "keyframes": keyframes,
    }


def main():
    ap = argparse.ArgumentParser(description="Convert Roblox R15 KeyframeSequence JSON to Barely Animated JSON.")
    ap.add_argument("input", type=pathlib.Path, help="Input R15 JSON file")
    ap.add_argument("--id", required=True, help="Emote id (<=32 chars, lowercase)")
    ap.add_argument("--name", default="", help="Display name for the emote wheel")
    ap.add_argument("--loop", action="store_true", help="Loop the emote")
    ap.add_argument("--cancel-on-move", action="store_true", help="Cancel when player moves")
    ap.add_argument("--out", type=pathlib.Path, required=True, help="Output .json path")
    args = ap.parse_args()

    raw = json.loads(args.input.read_text(encoding="utf-8"))
    data = convert_roblox(raw, args.id, args.name, args.loop, args.cancel_on_move)
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
    print(f"Wrote {len(data['keyframes'])} keyframes ({data['duration']}s) -> {args.out}")


if __name__ == "__main__":
    main()
