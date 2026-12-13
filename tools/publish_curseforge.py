#!/usr/bin/env python3
"""Upload the jars of Infinite Portals Port, or with --mod addon of Infinite Portals Addon - Mali's Fixes, to CurseForge.

First time:  python3 tools/publish_curseforge.py setup [--mod addon]
Preview:     python3 tools/publish_curseforge.py --changelog changelog/0.1.0.md
Publish:     python3 tools/publish_curseforge.py --changelog changelog/0.1.0.md --upload

Build the jars first, from each mod's repository root:
    ./gradlew collectJars && ./gradlew -p legacy collectJars
Without --upload nothing is sent. Use --skip fabric-1.21.4 for jars already on CurseForge.
"""
import argparse
import getpass
import json
import os
import re
import sys
import urllib.error
import urllib.request
import uuid
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
# Shared with the other mods' publishers: one token, one project ID per mod.
ENV_FILE = Path.home() / ".config/environment.d/91-curseforge.conf"
# The addon's repository sits next to this one. Its jars need the port's, so its files require the port's project.
MODS = {
    "port": {"repo": REPO, "jar": "infiniteportals", "name": "Infinite Portals Port", "key": "INFINITEPORTALSPORT_PROJECT_ID"},
    "addon": {"repo": REPO.parent / "infpaddon", "jar": "infiniteportalsfixes", "name": "Infinite Portals Addon - Mali's Fixes",
              "key": "INFINITEPORTALSFIXES_PROJECT_ID"},
}
PORT_SLUG = "infinite-portals"  # the port's project on curseforge.com
API = os.environ.get("CURSEFORGE_API", "https://minecraft.curseforge.com")
LOADERS = {"fabric": "Fabric", "forge": "Forge", "neoforge": "NeoForge"}
# Game versions a jar supports besides the one in its name, as its metadata declares.
ALSO_SUPPORTS = {
    "1.12.2": ["1.12", "1.12.1"], "1.16.5": ["1.16.4"], "1.17.1": ["1.17"], "1.19.2": ["1.19", "1.19.1"],
    "1.20.1": ["1.20"], "1.20.4": ["1.20.3"], "1.20.6": ["1.20.5"], "1.21.1": ["1.21"], "1.21.3": ["1.21.2"], "1.21.8": ["1.21.6", "1.21.7"],
    "1.21.10": ["1.21.9"], "26.1.2": ["26.1", "26.1.1"],
}
# Loaders a jar runs on besides the one in its name: NeoForge for 1.20.1 is Forge 47.1 under another name.
ALSO_LOADS = {"forge-1.20.1": ["neoforge"]}


def java_level(minecraft):
    version = tuple(int(part) for part in minecraft.split("."))
    return 25 if version >= (26,) else 21 if version >= (1, 20, 5) else 17 if version >= (1, 18) else 16 if version >= (1, 17) else 8


def find_targets(mod, version):
    """Every jar the two collectJars runs wrote, oldest Minecraft first."""
    targets = []
    prefix = MODS[mod]["jar"]
    for jar in (MODS[mod]["repo"] / "build/release").glob(f"{prefix}-*-{version}.jar"):
        loader, minecraft = re.fullmatch(rf"{prefix}-(\w+)-([\d.]+)-{re.escape(version)}\.jar", jar.name).groups()
        targets.append({"target": f"{loader}-{minecraft}", "minecraft": minecraft, "loader": loader, "java": java_level(minecraft), "jar": jar})
    return sorted(targets, key=lambda target: ([int(part) for part in target["minecraft"].split(".")], target["loader"]))


def read_env_file():
    values = {}
    if ENV_FILE.exists():
        for line in ENV_FILE.read_text().splitlines():
            key, separator, value = line.partition("=")
            if separator:
                values[key.strip()] = value.strip()
    return values


def setting(name):
    return os.environ.get(name) or read_env_file().get(name)


def setup(mod):
    values = read_env_file()
    key = MODS[mod]["key"]
    token = getpass.getpass("CurseForge API token (hidden, Enter keeps the current one): ").strip()
    if re.search(r"\s", token):
        sys.exit("That does not look like a token: it contains spaces.")
    project = input(f"{MODS[mod]['name']} project ID or authors.curseforge.com link (Enter to add it later): ").strip()
    if project:
        match = re.search(r"\d{4,}", project)
        if not match:
            sys.exit("No project ID in that text. Open the project on authors.curseforge.com; the number is in the address.")
        values[key] = match.group()
    if token:
        values["CURSEFORGE_TOKEN"] = token
    if "CURSEFORGE_TOKEN" not in values:
        sys.exit("No token saved.")
    ENV_FILE.parent.mkdir(parents=True, exist_ok=True)
    descriptor = os.open(ENV_FILE, os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600)
    os.fchmod(descriptor, 0o600)
    with os.fdopen(descriptor, "w") as file:
        file.writelines(f"{key}={value}\n" for key, value in values.items())
    print(f"Saved to {ENV_FILE}.")
    if key not in values:
        print("Project ID is still missing. Run setup again when you have it, or pass --project.")


def mod_version(mod="port"):
    return re.search(r"^mod_version=(\S+)", (MODS[mod]["repo"] / "gradle.properties").read_text(), re.M).group(1)


def metadata(target, version, changelog, release_type, mod="port"):
    loader = LOADERS[target["loader"]]
    data = {
        "changelog": changelog,
        "changelogType": "markdown",
        "displayName": f"{MODS[mod]['name']} {version} ({loader} {target['minecraft']})",
        # The mod adds blocks and dimensions, so the server and every player need it.
        "gameVersionNames": [target["minecraft"], *ALSO_SUPPORTS.get(target["minecraft"], []), loader,
                             *(LOADERS[other] for other in ALSO_LOADS.get(target["target"], [])), f"Java {target['java']}", "Client", "Server"],
        "releaseType": release_type,
    }
    required = [PORT_SLUG] if mod == "addon" else []
    if target["loader"] == "fabric":
        required.append("fabric-api")
    # Forge 28 (Minecraft 1.14.4) has no Mixin; MixinBootstrap brings it.
    if target["target"] == "forge-1.14.4":
        required.append("mixinbootstrap")
    if required:
        data["relations"] = {"projects": [{"slug": slug, "type": "requiredDependency"} for slug in required]}
    return data


def multipart(data, filename, content):
    boundary = uuid.uuid4().hex
    head = (
        f'--{boundary}\r\nContent-Disposition: form-data; name="metadata"\r\nContent-Type: application/json\r\n\r\n'
        f"{json.dumps(data)}\r\n"
        f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="{filename}"\r\n'
        "Content-Type: application/java-archive\r\n\r\n"
    ).encode()
    return boundary, head + content + f"\r\n--{boundary}--\r\n".encode()


def call(path, token, body=None, content_type=None):
    headers = {"X-Api-Token": token, "User-Agent": "infiniteportalsport-publisher"}
    if content_type:
        headers["Content-Type"] = content_type
    request = urllib.request.Request(API + path, data=body, headers=headers)
    with urllib.request.urlopen(request, timeout=300) as response:
        return json.load(response)


def describe(error):
    detail = error.read().decode(errors="replace")[:500] if isinstance(error, urllib.error.HTTPError) else ""
    return f"{error} {detail}".strip()


def check_tags(items, token):
    """Finds unknown tags before anything is uploaded, so a typo cannot leave a half-finished release."""
    try:
        known = {entry["name"] for entry in call("/api/game/versions", token)}
    except (urllib.error.URLError, ValueError) as error:
        sys.exit(f"Could not read CurseForge game versions: {describe(error)}")
    for target, _, data in items:
        missing = [name for name in data["gameVersionNames"] if name not in known]
        for name in missing:
            if not name.startswith("Java "):
                sys.exit(f"CurseForge does not list '{name}' (needed for {target['target']}). Nothing was uploaded.")
            print(f"Note: CurseForge has no '{name}' tag, leaving it off {target['target']}.")
            data["gameVersionNames"].remove(name)


def publish(args):
    version = mod_version(args.mod)
    skip = {name for entry in args.skip for name in entry.split(",") if name}
    targets = find_targets(args.mod, version)
    if not targets:
        sys.exit(f"No jars for version {version} in {MODS[args.mod]['repo'] / 'build/release'}. Run both collectJars commands first.")
    unknown = skip - {target["target"] for target in targets}
    if unknown:
        sys.exit(f"Unknown --skip target: {', '.join(sorted(unknown))}")
    changelog = Path(args.changelog).read_text().strip() if args.changelog else ""
    if args.upload and not changelog:
        sys.exit("--upload needs a --changelog file with text in it.")
    if args.mod == "addon" and not PORT_SLUG:
        sys.exit("Set PORT_SLUG in this file first: the addon's files require the port's project.")
    items = [(target, target["jar"], metadata(target, version, changelog, args.type, args.mod)) for target in targets if target["target"] not in skip]
    token = setting("CURSEFORGE_TOKEN")
    project = args.project or setting(MODS[args.mod]["key"])
    if token:
        check_tags(items, token)
    for target, jar, data in items:
        dependency = f"  requires {', '.join(p['slug'] for p in data['relations']['projects'])}" if "relations" in data else ""
        print(f"{jar.name}\n  {data['displayName']}\n  {', '.join(data['gameVersionNames'])}{dependency}")
    if not args.upload:
        print(f"\nPreview only: {len(items)} jars. Add --upload to send them.")
        return
    if not token:
        sys.exit("No token. Run: python3 tools/publish_curseforge.py setup")
    if not project:
        sys.exit("No project ID. Run setup again or pass --project.")
    done = []
    for target, jar, data in items:
        boundary, body = multipart(data, jar.name, jar.read_bytes())
        try:
            file_id = call(f"/api/projects/{project}/upload-file", token, body, f"multipart/form-data; boundary={boundary}")["id"]
        except (urllib.error.URLError, ValueError, KeyError) as error:
            print(f"\nFAILED on {target['target']}: {describe(error)}")
            if done:
                print(f"Already uploaded, add to the next run: --skip {','.join(done)}")
            sys.exit(1)
        print(f"Uploaded {target['target']}: file {file_id}")
        done.append(target["target"])
    print(f"\nDone: {len(done)} files uploaded.")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("command", nargs="?", choices=["setup"])
    parser.add_argument("--mod", default="port", choices=sorted(MODS))
    parser.add_argument("--changelog", help="file with the changelog text (markdown)")
    parser.add_argument("--type", default="release", choices=["release", "beta", "alpha"])
    parser.add_argument("--skip", action="append", default=[], help="targets to leave out, comma separated")
    parser.add_argument("--project", help="CurseForge project ID, if not saved by setup")
    parser.add_argument("--upload", action="store_true", help="really send the files")
    args = parser.parse_args()
    if args.command == "setup":
        setup(args.mod)
    else:
        publish(args)


if __name__ == "__main__":
    main()
