#!/usr/bin/env python3
"""
Convert a Mixamo BVH animation (or FBX via headless Blender) into a Barely Animated JSON keyframe file.

Usage:
  python tools/import_mixamo.py input.bvh --id my_dance --name "My Dance" --loop --out config/barelyanimated/emotes/my_dance.json
  python tools/import_mixamo.py input.fbx --id backflip --name "Backflip" --fps 12 --out backflip.json

Pure Python (no third-party packages) for .bvh files.
"""
import argparse
import json
import math
import pathlib
import subprocess
import sys
import tempfile

# Standard Mixamo bone -> Barely Animated joint mapping
BONE_MAP = {
    "head": "head",
    "mixamorig:head": "head",
    "spine1": "body",
    "spine2": "body",
    "mixamorig:spine1": "body",
    "mixamorig:spine2": "body",
    "rightarm": "rightArm",
    "mixamorig:rightarm": "rightArm",
    "leftarm": "leftArm",
    "mixamorig:leftarm": "leftArm",
    "rightforearm": "rightElbow",
    "mixamorig:rightforearm": "rightElbow",
    "leftforearm": "leftElbow",
    "mixamorig:leftforearm": "leftElbow",
    "rightupleg": "rightLeg",
    "mixamorig:rightupleg": "rightLeg",
    "leftupleg": "leftLeg",
    "mixamorig:leftupleg": "leftLeg",
    "rightleg": "rightKnee",
    "mixamorig:rightleg": "rightKnee",
    "leftleg": "leftKnee",
    "mixamorig:leftleg": "leftKnee",
    "hips": "hips",
    "mixamorig:hips": "hips",
}


def parse_bvh(path: pathlib.Path):
    lines = path.read_text(encoding="utf-8", errors="replace").splitlines()
    joints = []
    stack = []
    i = 0
    while i < len(lines):
        toks = lines[i].strip().split()
        i += 1
        if not toks:
            continue
        if toks[0] in ("ROOT", "JOINT"):
            name = toks[1]
            stack.append(name)
            joints.append({"name": name, "channels": [], "offset": 0})
        elif toks[0] == "End":
            stack.append("EndSite")
        elif toks[0] == "CHANNELS":
            count = int(toks[1])
            chans = toks[2 : 2 + count]
            if joints:
                joints[-1]["channels"] = chans
        elif toks[0] == "}":
            if stack:
                stack.pop()
        elif toks[0] == "MOTION":
            break

    channel_cursor = 0
    for j in joints:
        j["offset"] = channel_cursor
        channel_cursor += len(j["channels"])

    frame_count = 0
    frame_time = 1.0 / 30.0
    frames = []
    while i < len(lines):
        s = lines[i].strip()
        i += 1
        if not s:
            continue
        if s.startswith("Frames:"):
            frame_count = int(s.split(":")[1].strip())
        elif s.startswith("Frame Time:"):
            frame_time = float(s.split(":")[1].strip())
        else:
            vals = [float(x) for x in s.split()]
            if len(vals) >= channel_cursor:
                frames.append(vals)

    return joints, frames, frame_time, frame_count


def rot_of(joint, vals):
    rx = ry = rz = 0.0
    for idx, ch in enumerate(joint["channels"]):
        v = vals[joint["offset"] + idx]
        low = ch.lower()
        if low == "xrotation":
            rx = v
        elif low == "yrotation":
            ry = v
        elif low == "zrotation":
            rz = v
    return [round(rx, 2), round(ry, 2), round(rz, 2)]


def hip_y(joint, vals):
    for idx, ch in enumerate(joint["channels"]):
        if ch.lower() == "yposition":
            return vals[joint["offset"] + idx]
    return 0.0


def convert_bvh(path: pathlib.Path, emote_id: str, display_name: str, looping: bool, cancel_on_move: bool, target_fps: float):
    joints, frames, frame_time, _ = parse_bvh(path)
    if not frames:
        raise SystemExit(f"No motion frames found in {path}")

    duration = max(0.0, (len(frames) - 1) * frame_time)
    step = max(1, int(round((1.0 / max(1.0, target_fps)) / max(1e-5, frame_time))))
    base_hip_y = None

    keyframes = []
    for fi in range(0, len(frames), step):
        vals = frames[fi]
        t = round(fi * frame_time, 3)
        kf = {"t": t}
        for j in joints:
            raw_name = j["name"].split(":")[-1].split("_")[-1].lower()
            mapped = BONE_MAP.get(j["name"].lower()) or BONE_MAP.get(j["name"].split(":")[-1].lower()) or BONE_MAP.get(raw_name)
            if not mapped:
                continue
            if mapped == "hips":
                hy = hip_y(j, vals)
                if base_hip_y is None:
                    base_hip_y = hy
                # Positive bodyYOffset lowers the Minecraft player; scale down from cm-like rigs
                kf["bodyYOffset"] = round((base_hip_y - hy) * 0.16, 2)
            elif mapped in ("rightElbow", "leftElbow"):
                rx, _, _ = rot_of(j, vals)
                kf[mapped] = round(-abs(rx), 2)
            elif mapped in ("rightKnee", "leftKnee"):
                rx, _, _ = rot_of(j, vals)
                kf[mapped] = round(abs(rx), 2)
            else:
                kf[mapped] = rot_of(j, vals)
        keyframes.append(kf)

    return {
        "id": emote_id,
        "displayName": display_name or emote_id,
        "looping": looping,
        "cancelOnMove": cancel_on_move,
        "units": "degrees",
        "duration": round(duration, 3),
        "keyframes": keyframes,
    }


def find_blender():
    import shutil
    found = shutil.which("blender")
    if found:
        return found
    for base in (pathlib.Path(r"C:\Program Files\Blender Foundation"),):
        if base.is_dir():
            exes = sorted(base.rglob("blender.exe"), reverse=True)
            if exes:
                return str(exes[0])
    return "blender"


def main():
    ap = argparse.ArgumentParser(description="Convert Mixamo BVH/FBX to Barely Animated JSON.")
    ap.add_argument("input", type=pathlib.Path, help="Input .bvh (or .fbx if Blender is installed)")
    ap.add_argument("--id", required=True, help="Emote id (lowercase, no spaces)")
    ap.add_argument("--name", default="", help="Display name for the emote wheel")
    ap.add_argument("--loop", action="store_true", help="Loop the emote")
    ap.add_argument("--cancel-on-move", action="store_true", help="Cancel when the player moves")
    ap.add_argument("--fps", type=float, default=12.0, help="Resample FPS (default: 12)")
    ap.add_argument("--out", type=pathlib.Path, required=True, help="Output .json path")
    args = ap.parse_args()

    src = args.input
    if src.suffix.lower() == ".fbx":
        with tempfile.TemporaryDirectory() as tmp:
            bvh_path = pathlib.Path(tmp) / "converted.bvh"
            py_cmd = (
                f"import bpy; bpy.ops.wm.read_factory_settings(use_empty=True); "
                f"bpy.ops.import_scene.fbx(filepath=r'{src}'); "
                f"bpy.ops.export_anim.bvh(filepath=r'{bvh_path}')"
            )
            res = subprocess.run([find_blender(), "--background", "--python-expr", py_cmd], capture_output=True, text=True)
            if res.returncode != 0 or not bvh_path.exists():
                raise SystemExit(f"Blender FBX->BVH failed (export as .bvh from Mixamo/Blender instead):\n{res.stderr}")
            data = convert_bvh(bvh_path, args.id, args.name, args.loop, args.cancel_on_move, args.fps)
    else:
        data = convert_bvh(src, args.id, args.name, args.loop, args.cancel_on_move, args.fps)

    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
    print(f"Wrote {len(data['keyframes'])} keyframes ({data['duration']}s) -> {args.out}")


if __name__ == "__main__":
    main()
