import importlib, sys
from PIL import Image, ImageDraw
import modelkit as mk
from materials import MATERIALS

def make(module, seq, out, size, scale, yaw=-40, fps=12):
    mod = importlib.import_module(module)
    root = mod.build()
    tex, glow, _ = mk.paint(root, MATERIALS, mod.TEX_W)
    frames = []
    for name, seconds, loops in seq:
        anim = mod.ANIMS[name]
        total = anim["length"] * loops
        n = max(2, int(total * fps))
        for i in range(n):
            t = total * i / n
            img = mk.render(root, tex, glow, mk.pose_at({name: anim}, {name: t}), size=size, scale=scale, yaw=yaw, pitch=10)
            ImageDraw.Draw(img).text((8, 8), name.lower(), fill=(200, 190, 220))
            frames.append(img.convert("P", palette=Image.ADAPTIVE, colors=128))
    frames[0].save(out, save_all=True, append_images=frames[1:], duration=int(1000 / fps), loop=0, disposal=2)
    print(out, len(frames))

O = "/tmp/claude-0/-home-claude/ecfc639d-fd44-5ad8-badd-e6c7cf773022/scratchpad/"
make("ravager", [("IDLE", 0, 1), ("WALK", 0, 2), ("ATTACK", 0, 1), ("SHOCKWAVE", 0, 1)], O + "ravageur_animations.gif", (420, 520), 6.0)
make("stalker", [("IDLE", 0, 1), ("RUN", 0, 4), ("LEAP", 0, 1), ("BITE", 0, 1), ("HOWL", 0, 1)], O + "traqueur_animations.gif", (460, 360), 7.5, yaw=-55)
