"""v2.40.0 - makes the finished jar lighter without touching a pixel: every picture (also those inside the GLB models) is packed again without
loss, and the whole jar is deflated as well as it can be. GitHub refuses a file over 100 MiB. The sources stay as they are.

    pip install pyoxipng deflate ; python alleger.py build/libs/behemothmoon-x.jar
"""
import json
import struct
import sys
import time
import zipfile
import zlib
from multiprocessing import Pool

import deflate
import oxipng


def png(d):
    try:
        o = oxipng.optimize_from_memory(d, level=4, strip=oxipng.StripChunks.safe())
        return o if len(o) < len(d) else d
    except Exception:  # (a picture it does not know how to read stays what it was)
        return d


def glb(b):
    if b[:4] != b"glTF":
        return b
    n = struct.unpack("<I", b[12:16])[0]
    j = json.loads(b[20:20 + n])
    at = 20 + n + 8
    pics = {i["bufferView"] for i in j.get("images", []) if "bufferView" in i}
    if not pics or len(j.get("buffers", [])) != 1:
        return b
    out = bytearray()
    for k, v in enumerate(j["bufferViews"]):
        o = at + v.get("byteOffset", 0)
        d = b[o:o + v["byteLength"]]
        if k in pics:
            d = png(d)
        while len(out) % 4:
            out.append(0)
        v["byteOffset"], v["byteLength"] = len(out), len(d)
        out += d
    while len(out) % 4:
        out.append(0)
    j["buffers"][0]["byteLength"] = len(out)
    t = json.dumps(j, separators=(",", ":"), ensure_ascii=False).encode()
    t += b" " * (-len(t) % 4)
    r = b"glTF" + struct.pack("<III", 2, 20 + len(t) + 8 + len(out), len(t)) + b"JSON" + t + struct.pack("<I", len(out)) + b"BIN\0" + bytes(out)
    return r if len(r) < len(b) else b


def work(x):
    name, d = x
    if name.endswith(".png"):
        d = png(d)
    elif name.endswith(".glb"):
        d = glb(d)
    c = deflate.deflate_compress(d, 12) if d else b""
    return name, zlib.crc32(d), len(d), (8, bytes(c)) if d and len(c) < len(d) else (0, d)


def main(path):
    t = time.time()
    with zipfile.ZipFile(path) as z:
        files = [(i.filename, z.read(i)) for i in z.infolist()]
    before = open(path, "rb").seek(0, 2)
    with Pool() as p:
        done = p.map(work, files, chunksize=8)
    out, table = bytearray(), bytearray()
    for name, crc, size, (how, c) in done:
        n = name.encode()
        head = struct.pack("<HHHHHIIIHH", 20, 0x800, how, 0, 0x5C21, crc, len(c), size, len(n), 0)
        table += b"PK\1\2" + struct.pack("<H", 20) + head + struct.pack("<HHHII", 0, 0, 0, 0, len(out)) + n
        out += b"PK\3\4" + head + n + c
    end = b"PK\5\6" + struct.pack("<HHHHIIH", 0, 0, len(done), len(done), len(table), len(out), 0)
    with open(path, "wb") as f:
        f.write(out + table + end)
    with zipfile.ZipFile(path) as z:
        assert z.testzip() is None and len(z.namelist()) == len(files)
    print("%s: %.1f -> %.1f MiB in %d s" % (path, before / 1048576, (len(out) + len(table) + 22) / 1048576, time.time() - t))


if __name__ == "__main__":
    main(sys.argv[1])
