#!/usr/bin/env python3
"""
Convert a Mixamo BVH or FBX animation into a Barely Animated JSON keyframe file
with proper 3x3 basis-change retargeting, exact BVH channel-order parsing,
Mixamo T-pose -> Minecraft down-pose arm conversion, forearm Y-bend mapping,
and exact Blender action frame-range detection.

Usage:
  python tools/import_mixamo.py input.fbx --id salute --name "Salute" --out config/barelyanimated/emotes/salute.json
  python tools/import_mixamo.py input.bvh --id walk --name "Walk" --loop --fps 12 --out walk.json
"""
import argparse
import json
import math
import pathlib
import shutil
import subprocess
import tempfile

# Normalized (prefix-stripped) Mixamo bone -> Barely Animated joint
BONE_MAP = {
    "head": "head",
    "spine1": "body",
    "spine2": "body",
    "rightarm": "rightArm",
    "leftarm": "leftArm",
    "rightforearm": "rightElbow",
    "leftforearm": "leftElbow",
    "rightupleg": "rightLeg",
    "leftupleg": "leftLeg",
    "rightleg": "rightKnee",
    "leftleg": "leftKnee",
    "hips": "hips",
}


def rot_x(rad):
    c, s = math.cos(rad), math.sin(rad)
    return ((1.0, 0.0, 0.0), (0.0, c, -s), (0.0, s, c))


def rot_y(rad):
    c, s = math.cos(rad), math.sin(rad)
    return ((c, 0.0, s), (0.0, 1.0, 0.0), (-s, 0.0, c))


def rot_z(rad):
    c, s = math.cos(rad), math.sin(rad)
    return ((c, -s, 0.0), (s, c, 0.0), (0.0, 0.0, 1.0))


def mat_mul(a, b):
    return tuple(
        tuple(sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3))
        for i in range(3)
    )


def mat_t(a):
    return tuple(tuple(a[j][i] for j in range(3)) for i in range(3))


# Basis change from Mixamo (+X left, +Y up, +Z forward) to Minecraft ModelPart (+X left, +Y down, -Z forward)
BASIS = ((1.0, 0.0, 0.0), (0.0, -1.0, 0.0), (0.0, 0.0, -1.0))
BASIS_T = mat_t(BASIS)

# T-pose arm (+X / -X horizontal) -> Minecraft hanging arm (+Y down)
TPOSE_LEFT = rot_z(math.radians(-90.0))
TPOSE_RIGHT = rot_z(math.radians(90.0))


def decompose_zyx(m):
    """Decompose 3x3 rotation matrix into Minecraft ModelPart Euler angles (rx, ry, rz) for R = Rz(rz)*Ry(ry)*Rx(rx)."""
    sy = max(-1.0, min(1.0, -m[2][0]))
    ry = math.asin(sy)
    if abs(sy) < 0.9999:
        rx = math.atan2(m[2][1], m[2][2])
        rz = math.atan2(m[1][0], m[0][0])
    else:
        rx = math.atan2(-m[1][2], m[1][1])
        rz = 0.0
    return (math.degrees(rx), math.degrees(ry), math.degrees(rz))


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

    cursor = 0
    for j in joints:
        j["offset"] = cursor
        cursor += len(j["channels"])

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
            if len(vals) >= cursor:
                frames.append(vals)

    return joints, frames, frame_time, frame_count


def rot_of(joint, vals):
    """Return raw (rx, ry, rz) degrees regardless of BVH channel order."""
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


def rot_matrix(joint, vals):
    """Build exact intrinsic 3x3 rotation matrix from BVH channels in declared order."""
    m = ((1.0, 0.0, 0.0), (0.0, 1.0, 0.0), (0.0, 0.0, 1.0))
    for idx, ch in enumerate(joint["channels"]):
        rad = math.radians(vals[joint["offset"] + idx])
        low = ch.lower()
        if low == "xrotation":
            m = mat_mul(m, rot_x(rad))
        elif low == "yrotation":
            m = mat_mul(m, rot_y(rad))
        elif low == "zrotation":
            m = mat_mul(m, rot_z(rad))
    return m


def retarget_joint(mapped: str, joint, vals):
    """Retarget a Mixamo BVH joint matrix into Minecraft ModelPart Euler degrees."""
    r_mix = rot_matrix(joint, vals)
    r_mc = mat_mul(mat_mul(BASIS, r_mix), BASIS_T)
    if mapped == "leftArm":
        r_mc = mat_mul(r_mc, TPOSE_LEFT)
    elif mapped == "rightArm":
        r_mc = mat_mul(r_mc, TPOSE_RIGHT)
    rx, ry, rz = decompose_zyx(r_mc)
    return [round(rx, 2), round(ry, 2), round(rz, 2)]


def hip_y(joint, vals):
    for idx, ch in enumerate(joint["channels"]):
        if ch.lower() == "yposition":
            return vals[joint["offset"] + idx]
    return 0.0


def normalize_bone(name: str):
    short = name.split(":")[-1].lower()
    if short in BONE_MAP:
        return BONE_MAP[short]
    tail = short.split("_")[-1]
    return BONE_MAP.get(tail)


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
            mapped = normalize_bone(j["name"])
            if not mapped:
                continue
            if mapped == "hips":
                hy = hip_y(j, vals)
                if base_hip_y is None:
                    base_hip_y = hy
                kf["bodyYOffset"] = round((base_hip_y - hy) * 0.16, 2)
            elif mapped in ("rightElbow", "leftElbow"):
                # Mixamo forearms bend primarily around Yrotation (with X fallback)
                rx, ry, _ = rot_of(j, vals)
                bend = max(abs(rx), abs(ry))
                kf[mapped] = round(-min(135.0, bend), 2)
            elif mapped in ("rightKnee", "leftKnee"):
                rx, ry, _ = rot_of(j, vals)
                bend = max(abs(rx), abs(ry))
                kf[mapped] = round(min(135.0, bend), 2)
            else:
                kf[mapped] = retarget_joint(mapped, j, vals)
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
    found = shutil.which("blender")
    if found:
        return found
    base = pathlib.Path(r"C:\Program Files\Blender Foundation")
    if base.is_dir():
        exes = sorted(base.rglob("blender.exe"), reverse=True)
        if exes:
            return str(exes[0])
    return "blender"


def fbx_to_bvh(src: pathlib.Path, dst: pathlib.Path):
    py_cmd = (
        f"import bpy; bpy.ops.wm.read_factory_settings(use_empty=True); "
        f"bpy.ops.import_scene.fbx(filepath=r'{src}'); "
        f"f0, f1 = 1, 2; "
        f"acts = [a for a in bpy.data.actions if a.frame_range[1] > a.frame_range[0]]; "
        f"f0, f1 = (int(acts[0].frame_range[0]), int(acts[0].frame_range[1])) if acts else (1, 120); "
        f"bpy.ops.export_anim.bvh(filepath=r'{dst}', frame_start=f0, frame_end=f1)"
    )
    res = subprocess.run([find_blender(), "--background", "--python-expr", py_cmd], capture_output=True, text=True)
    if res.returncode != 0 or not dst.exists():
        raise SystemExit(f"Blender FBX->BVH failed:\n{res.stderr}")


def main():
    ap = argparse.ArgumentParser(description="Convert Mixamo BVH/FBX to Barely Animated JSON.")
    ap.add_argument("input", type=pathlib.Path, help="Input .bvh or .fbx")
    ap.add_argument("--id", required=True, help="Emote id (<=32 chars, lowercase)")
    ap.add_argument("--name", default="", help="Display name")
    ap.add_argument("--loop", action="store_true", help="Loop the clip")
    ap.add_argument("--cancel-on-move", action="store_true", help="Cancel when player moves")
    ap.add_argument("--fps", type=float, default=12.0, help="Resample FPS (default: 12)")
    ap.add_argument("--out", type=pathlib.Path, required=True, help="Output .json path")
    args = ap.parse_args()

    src = args.input
    if src.suffix.lower() == ".fbx":
        with tempfile.TemporaryDirectory() as tmp:
            bvh_path = pathlib.Path(tmp) / "converted.bvh"
            fbx_to_bvh(src, bvh_path)
            data = convert_bvh(bvh_path, args.id, args.name, args.loop, args.cancel_on_move, args.fps)
    else:
        data = convert_bvh(src, args.id, args.name, args.loop, args.cancel_on_move, args.fps)

    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
    print(f"Wrote {len(data['keyframes'])} keyframes ({data['duration']}s) -> {args.out}")


if __name__ == "__main__":
    main()
