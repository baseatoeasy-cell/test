"""Downloads a mod or a shader pack from Modrinth for the sky captures (CI only).

    python modrinth_get.py <slug> <dest dir> [version hint] [loader]
"""
import json
import sys
import urllib.parse
import urllib.request

slug, dest = sys.argv[1], sys.argv[2]
hint = sys.argv[3] if len(sys.argv) > 3 else ""
loader = sys.argv[4] if len(sys.argv) > 4 else "forge"
query = {"game_versions": json.dumps(["1.20.1"])}
if loader != "any":
    query["loaders"] = json.dumps([loader])
url = f"https://api.modrinth.com/v2/project/{slug}/version?" + urllib.parse.urlencode(query)
headers = {"User-Agent": "baseatoeasy-cell/test sky-captures"}
versions = json.load(urllib.request.urlopen(urllib.request.Request(url, headers=headers)))
if not versions:  # shader packs are not always tagged with every game version
    query.pop("game_versions")
    url = f"https://api.modrinth.com/v2/project/{slug}/version?" + urllib.parse.urlencode(query)
    versions = json.load(urllib.request.urlopen(urllib.request.Request(url, headers=headers)))
chosen = [v for v in versions if hint and hint in v["version_number"]] or versions
if not chosen:
    sys.exit(f"nothing found for {slug}")
version = chosen[0]
files = [f for f in version["files"] if f.get("primary")] or version["files"]
file = files[0]
print(f"{slug}: {version['version_number']} -> {file['filename']}")
request = urllib.request.Request(file["url"], headers=headers)
with urllib.request.urlopen(request) as response, open(f"{dest}/{file['filename']}", "wb") as out:
    out.write(response.read())
print(file["filename"])
