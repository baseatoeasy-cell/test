"""v2.36.0 - sounds: Korvath's clips at their new pace, then each new part's own (sons_*.json: {"events": {...}} as sounds.json entries,
or KINDS/CLIPS/INTERVAL by species). Merged after tools/v235/sons.py by tools/sounds/creature_sounds.py."""
import glob, json, os
HERE = os.path.dirname(os.path.abspath(__file__))
KINDS, CLIPS, INTERVAL, PLAIN = {}, {}, {}, {}
PLAIN.update(json.load(open(os.path.join(HERE, "sons_korvath.json"), encoding="utf-8")))
for f in sorted(glob.glob(os.path.join(HERE, "voix_*.json"))):
    d = json.load(open(f, encoding="utf-8"))
    KINDS.update({s: {k: tuple(v) for k, v in e.items()} for s, e in d.get("kinds", {}).items()})
    CLIPS.update(d.get("clips", {})); INTERVAL.update(d.get("interval", {})); PLAIN.update(d.get("plain", {}))
