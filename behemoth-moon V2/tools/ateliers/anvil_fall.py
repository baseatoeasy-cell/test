"""v2.32.0 - the regional anvils fall like the vanilla anvil (Alexandre). The top piece is drawn by the block entity's
renderer, which a falling block does not have: the blockstates get a "chute" property that adds the top's model while
the anvil falls (the falling block carries chute=true; it lands with chute=false)."""
import json, os
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
B = os.path.join(ROOT, "src/main/resources/assets/behemothmoon/blockstates")
for name in ("enclume_selenite", "enclume_argent_lunaire", "enclume_sanguinite", "enclume_heliorite"):
    p = os.path.join(B, name + ".json")
    d = json.load(open(p))
    parts = [e for e in d["multipart"] if "chute" not in e["when"]]
    extra = []
    for e in parts:
        m = e["apply"]["model"]
        if m.endswith("_body") or "_body_usure" in m:
            top = dict(e["apply"])
            top["model"] = m.replace("_body", "_plateau")
            extra.append({"when": dict(e["when"], chute="true"), "apply": top})
    d["multipart"] = parts + extra
    json.dump(d, open(p, "w"))
    print(name, len(parts), "+", len(extra))
