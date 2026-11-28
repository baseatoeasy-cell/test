"""Read a Sponge .schem (v2): palette, blocks (x, y, z) -> state string, block entities."""
import nbtlib
from collections import Counter

def load(path):
    f = nbtlib.load(path)
    W, H, L = int(f['Width']), int(f['Height']), int(f['Length'])
    pal = {int(v): k for k, v in f['Palette'].items()}
    data = bytes((b + 256) % 256 for b in f['BlockData'])
    vals, i, cur, shift = [], 0, 0, 0
    for b in data:
        cur |= (b & 0x7F) << shift
        if b & 0x80:
            shift += 7
        else:
            vals.append(cur); cur = 0; shift = 0
    assert len(vals) == W * H * L, (len(vals), W * H * L)
    blocks = {}
    for idx, v in enumerate(vals):
        s = pal[v]
        if s == 'minecraft:air':
            continue
        y = idx // (W * L); r = idx % (W * L); z = r // W; x = r % W
        blocks[(x, y, z)] = s
    bes = {}
    for be in f.get('BlockEntities', []):
        p = tuple(int(c) for c in be['Pos'])
        bes[p] = be
    return W, H, L, blocks, bes, f
