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
headers = {"User-Agent": "baseatoeasy-cell/test sky-captures"}


def fetch(url):
    return json.load(urllib.request.urlopen(urllib.request.Request(url, headers=headers)))


if slug.startswith("sha1:"):  # the very file Alexandre has, asked for by its own print (nothing of it is kept here)
    v = fetch(f"https://api.modrinth.com/v2/version_file/{slug[5:]}?algorithm=sha1")
    file = [f for f in v["files"] if f["hashes"]["sha1"] == slug[5:]][0]
    with urllib.request.urlopen(urllib.request.Request(file["url"], headers=headers)) as r, open(f"{dest}/{file['filename']}", "wb") as out:
        out.write(r.read())
    print(file["filename"])
    sys.exit(0)
try:
    fetch(f"https://api.modrinth.com/v2/project/{slug}")
except Exception:
    # not a slug: search for the project by name
    facets = json.dumps([["versions:1.20.1"]] + ([[f"categories:{loader}"]] if loader not in ("any", "iris") else []))
    hits = fetch("https://api.modrinth.com/v2/search?" + urllib.parse.urlencode({"query": slug.replace("-", " "), "facets": facets, "limit": 5}))["hits"]
    print("search for", slug, "->", [h["slug"] for h in hits])
    slug = hits[0]["slug"]
url = f"https://api.modrinth.com/v2/project/{slug}/version?" + urllib.parse.urlencode(query)
versions = fetch(url)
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
print(f"{slug}: {version['version_number']} (id {version['id']}) -> {file['filename']}")
request = urllib.request.Request(file["url"], headers=headers)
with urllib.request.urlopen(request) as response, open(f"{dest}/{file['filename']}", "wb") as out:
    out.write(response.read())
print(file["filename"])
