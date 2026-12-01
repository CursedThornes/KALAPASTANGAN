"""Convert assets/Lunas_Attacks/*.gif into horizontal PNG strips for libGDX.

libGDX core has no GIF decoder (and anim8-gdx only writes GIFs), so the attack
animations are baked into one strip texture per effect plus a small manifest.
Run from the project root: python tools/gif_to_strips.py
"""
import json
import os

from PIL import Image, ImageSequence

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "assets", "Lunas_Attacks")
OUT = os.path.join(ROOT, "assets", "BattleUI", "LunaAttacks")

EFFECTS = [
    "knife_spin", "knife_spin_x4",
    "orb_idle", "orb_idle_x4",
    "orb_pop", "orb_pop_x4",
    "slash_arc", "slash_arc_x4",
    "spawn_flash", "spawn_flash_x4",
    "warning_line", "warning_line_x4",
]


def main():
    os.makedirs(OUT, exist_ok=True)
    manifest = {}
    for name in EFFECTS:
        path = os.path.join(SRC, name + ".gif")
        if not os.path.exists(path):
            print("missing", path)
            continue
        gif = Image.open(path)
        frames = []
        total_ms = 0
        for frame in ImageSequence.Iterator(gif):
            total_ms += int(frame.info.get("duration", gif.info.get("duration", 100)) or 100)
            frames.append(frame.convert("RGBA"))
        w, h = frames[0].size
        strip = Image.new("RGBA", (w * len(frames), h), (0, 0, 0, 0))
        for i, frame in enumerate(frames):
            strip.paste(frame if frame.size == (w, h) else frame.resize((w, h)), (i * w, 0))
        strip.save(os.path.join(OUT, name + ".png"))
        fps = len(frames) / max(0.001, total_ms / 1000.0)
        manifest[name] = {
            "frames": len(frames),
            "width": w,
            "height": h,
            "fps": round(fps, 2),
        }
        print("%-16s %2d frames %3dx%-3d avg %.1f fps (%.0f ms)" % (name, len(frames), w, h, fps, total_ms))
    with open(os.path.join(OUT, "manifest.json"), "w", encoding="utf-8") as handle:
        json.dump(manifest, handle, indent=2, sort_keys=True)
    print("wrote", os.path.join(OUT, "manifest.json"))


if __name__ == "__main__":
    main()
