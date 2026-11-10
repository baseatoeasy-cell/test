"""
Writes the empty test arena used by the game tests: data/sentinelles/structures/arena.nbt
(17 x 32 x 17, stone floor, the rest is air; tall enough for the mortar's high shots).

    python tools/make_arena.py
"""
import gzip
import os
import struct

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "data", "sentinelles", "structures", "arena.nbt")
SX, SY, SZ = 17, 32, 17
DATA_VERSION = 3465  # Minecraft 1.20.1


def s(text):
    raw = text.encode("utf-8")
    return struct.pack(">H", len(raw)) + raw


def tag(kind, name, payload):
    return bytes([kind]) + s(name) + payload


def int_(name, v):
    return tag(3, name, struct.pack(">i", v))


def string(name, v):
    return tag(8, name, s(v))


def compound_payload(items):
    return b"".join(items) + b"\x00"


def list_(name, kind, payloads):
    return tag(9, name, bytes([kind]) + struct.pack(">i", len(payloads)) + b"".join(payloads))


def int_list_payload(values):
    return bytes([3]) + struct.pack(">i", len(values)) + b"".join(struct.pack(">i", v) for v in values)


palette = [compound_payload([string("Name", "minecraft:stone")])]
blocks = []
for x in range(SX):
    for z in range(SZ):
        blocks.append(compound_payload([tag(9, "pos", int_list_payload([x, 0, z])), int_("state", 0)]))

root = compound_payload([
    int_("DataVersion", DATA_VERSION),
    tag(9, "size", int_list_payload([SX, SY, SZ])),
    list_("palette", 10, palette),
    list_("blocks", 10, blocks),
    list_("entities", 10, []),
])
os.makedirs(os.path.dirname(OUT), exist_ok=True)
with gzip.open(OUT, "wb") as f:
    f.write(tag(10, "", root))
print("arena written to", OUT)
