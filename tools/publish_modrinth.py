#!/usr/bin/env python3
"""Upload the jars of Infinite Portals Port, or with --mod addon of Infinite Portals Addon - Mali's Fixes, to Modrinth,
one version per jar.

First time:  python3 tools/publish_modrinth.py setup [--mod addon]
Preview:     python3 tools/publish_modrinth.py --changelog changelog/0.1.0.md
Publish:     python3 tools/publish_modrinth.py --changelog changelog/0.1.0.md --upload

Token scopes: Create versions, Read versions, Write versions, Read projects.
Create the project on modrinth.com first (it can stay a draft while versions are uploaded).
Build the jars first, from each mod's repository root:
    ./gradlew collectJars && ./gradlew -p legacy collectJars
Without --upload nothing is sent. Use --skip fabric-1.21.4 for jars already on Modrinth.
After the upload every version is marked as needed on client and server. To redo that alone: python3 tools/publish_modrinth.py environment
"""
import argparse
import getpass
import json
import os
import re
import sys
import tomllib
import urllib.error
import urllib.request
import uuid
from pathlib import Path

from publish_curseforge import ALSO_LOADS, ALSO_SUPPORTS, LOADERS, MODS, REPO, describe, find_targets, mod_version

# Shared with the other mods' publishers: one token, one project slug per mod.
ENV_FILE = Path.home() / ".config/environment.d/92-modrinth.conf"
PROJECT_KEYS = {"port": "INFINITEPORTALSPORT_MODRINTH_PROJECT", "addon": "INFINITEPORTALSFIXES_MODRINTH_PROJECT"}
API = os.environ.get("MODRINTH_API", "https://api.modrinth.com/v2")
USER_AGENT = "infiniteportalsport-publisher"
FABRIC_API = "P7dR8mSH"  # Modrinth project ID of Fabric API
MIXIN_BOOTSTRAP = "6a16628x"  # Forge 28 (Minecraft 1.14.4) has no Mixin; this brings it
# The mod adds blocks and dimensions, so the server and every player need it.
ENVIRONMENT = "client_and_server"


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


def call(path, token=None, body=None, content_type=None, method=None, api=API):
    headers = {"User-Agent": USER_AGENT}
    if token:
        headers["Authorization"] = token
    if content_type:
        headers["Content-Type"] = content_type
    request = urllib.request.Request(api + path, data=body, headers=headers, method=method)
    with urllib.request.urlopen(request, timeout=300) as response:
        text = response.read()
    return json.loads(text) if text else None


def setup(mod):
    values = read_env_file()
    key = PROJECT_KEYS[mod]
    token = getpass.getpass("Modrinth personal access token (hidden, Enter keeps the current one): ").strip()
    if re.search(r"\s", token):
        sys.exit("That does not look like a token: it contains spaces.")
    project = input(f"{MODS[mod]['name']} slug or modrinth.com link (Enter to add it later): ").strip()
    if project:
        values[key] = project.rstrip("/").rsplit("/", 1)[-1]
    if token:
        values["MODRINTH_TOKEN"] = token
    if "MODRINTH_TOKEN" not in values:
        sys.exit("No token saved.")
    ENV_FILE.parent.mkdir(parents=True, exist_ok=True)
    descriptor = os.open(ENV_FILE, os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600)
    os.fchmod(descriptor, 0o600)
    with os.fdopen(descriptor, "w") as file:
        file.writelines(f"{key}={value}\n" for key, value in values.items())
    print(f"Saved to {ENV_FILE}.")
    if key not in values:
        print("Project slug is still missing. Run setup again when you have it, or pass --project.")


def metadata(target, version, changelog, release_type, project_id, mod="port", port_id=None):
    data = {
        "project_id": project_id,
        "name": f"{MODS[mod]['name']} {version} ({LOADERS[target['loader']]} {target['minecraft']})",
        # Modrinth wants one version number per upload; the target keeps them apart.
        "version_number": f"{version}+{target['target']}",
        "changelog": changelog,
        "game_versions": [*ALSO_SUPPORTS.get(target["minecraft"], []), target["minecraft"]],
        "loaders": [target["loader"], *ALSO_LOADS.get(target["target"], [])],
        "version_type": release_type,
        "featured": False,
        "dependencies": [{"project_id": port_id, "dependency_type": "required"}] if mod == "addon" else [],
        "file_parts": ["file"],
        "primary_file": "file",
    }
    if target["loader"] == "fabric":
        data["dependencies"].append({"project_id": FABRIC_API, "dependency_type": "required"})
    if target["target"] == "forge-1.14.4":
        data["dependencies"].append({"project_id": MIXIN_BOOTSTRAP, "dependency_type": "required"})
    return data


def multipart(data, filename, content):
    boundary = uuid.uuid4().hex
    head = (
        f'--{boundary}\r\nContent-Disposition: form-data; name="data"\r\nContent-Type: application/json\r\n\r\n'
        f"{json.dumps(data)}\r\n"
        f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="{filename}"\r\n'
        "Content-Type: application/java-archive\r\n\r\n"
    ).encode()
    return boundary, head + content + f"\r\n--{boundary}--\r\n".encode()


def credentials(args):
    token = setting("MODRINTH_TOKEN")
    project = args.project or setting(PROJECT_KEYS[args.mod])
    if not token:
        sys.exit("No token. Run: python3 tools/publish_modrinth.py setup")
    if not project:
        sys.exit("No project. Run setup again or pass --project.")
    return token, project


def publish(args):
    version = mod_version(args.mod)
    skip = {name for entry in args.skip for name in entry.split(",") if name}
    targets = find_targets(args.mod, version)
    if not targets:
        sys.exit(f"No jars for version {version}. Run both collectJars commands first.")
    unknown = skip - {target["target"] for target in targets}
    if unknown:
        sys.exit(f"Unknown --skip target: {', '.join(sorted(unknown))}")
    changelog = Path(args.changelog).read_text().strip() if args.changelog else ""
    if args.upload and not changelog:
        sys.exit("--upload needs a --changelog file with text in it.")
    known = {entry["version"] for entry in call("/tag/game_version")}
    items = [(target, metadata(target, version, changelog, args.type, "", args.mod)) for target in targets if target["target"] not in skip]
    for target, data in items:
        missing = [name for name in data["game_versions"] if name not in known]
        if missing:
            sys.exit(f"Modrinth does not list {missing} (needed for {target['target']}). Nothing was uploaded.")
        needs = (["the port"] if args.mod == "addon" else []) + (["Fabric API"] if data["loaders"] == ["fabric"] else [])
        needs += ["MixinBootstrap"] if target["target"] == "forge-1.14.4" else []
        dependency = f"  requires {', '.join(needs)}" if needs else ""
        print(f"{target['jar'].name}\n  {data['name']}  [{data['version_number']}]  {', '.join(data['game_versions'])}{dependency}")
    if not args.upload:
        print(f"\nPreview only: {len(items)} jars. Add --upload to send them.")
        return
    token, project = credentials(args)
    try:
        project_id = call(f"/project/{project}", token)["id"]
    except (urllib.error.URLError, ValueError, KeyError) as error:
        sys.exit(f"Could not find project '{project}': {describe(error)}")
    if args.mod == "addon":
        port = setting(PROJECT_KEYS["port"])
        try:
            port_id = call(f"/project/{port}", token)["id"]
        except (urllib.error.URLError, ValueError, KeyError, TypeError) as error:
            sys.exit(f"Could not find the port's project '{port}': {describe(error)}")
        for _, data in items:
            data["dependencies"][0]["project_id"] = port_id
    done = []
    for target, data in items:
        data["project_id"] = project_id
        boundary, body = multipart(data, target["jar"].name, target["jar"].read_bytes())
        try:
            version_id = call("/version", token, body, f"multipart/form-data; boundary={boundary}")["id"]
        except (urllib.error.URLError, ValueError, KeyError) as error:
            print(f"\nFAILED on {target['target']}: {describe(error)}")
            if done:
                print(f"Already uploaded, add to the next run: --skip {','.join(done)}")
            sys.exit(1)
        print(f"Uploaded {target['target']}: version {version_id}")
        done.append(target["target"])
    print(f"\nDone: {len(done)} versions uploaded.\n")
    set_environment(args)


def set_environment(args):
    """Modrinth keeps the environment per version; the v2 upload cannot set it, v3 can."""
    token, project = credentials(args)
    v3 = API.replace("/v2", "/v3")
    versions = call(f"/project/{project}/version", token, api=v3)
    for entry in versions:
        if entry.get("environment") == ENVIRONMENT:
            continue
        body = json.dumps({"environment": ENVIRONMENT}).encode()
        try:
            call(f"/version/{entry['id']}", token, body, "application/json", "PATCH", v3)
        except urllib.error.URLError as error:
            sys.exit(f"FAILED to set the environment on {entry['version_number']}: {describe(error)}")
        print(f"Marked {entry['version_number']} {ENVIRONMENT}")
    wrong = [entry["version_number"] for entry in call(f"/project/{project}/version", token, api=v3) if entry.get("environment") != ENVIRONMENT]
    print(f"Still wrong: {wrong}" if wrong else f"All {len(versions)} versions: {ENVIRONMENT}.")


def self_test():
    fabric = {"target": "fabric-1.21.8", "minecraft": "1.21.8", "loader": "fabric"}
    forge = {"target": "forge-1.7.10", "minecraft": "1.7.10", "loader": "forge"}
    data = metadata(fabric, "1.0.0", "notes", "release", "abc")
    assert data["name"] == "Infinite Portals Port 1.0.0 (Fabric 1.21.8)"
    assert data["version_number"] == "1.0.0+fabric-1.21.8" and data["loaders"] == ["fabric"]
    assert data["game_versions"] == ["1.21.6", "1.21.7", "1.21.8"]
    assert data["dependencies"] == [{"project_id": FABRIC_API, "dependency_type": "required"}]
    assert metadata(forge, "1.0.0", "", "release", "abc")["dependencies"] == []
    both = {"target": "forge-1.20.1", "minecraft": "1.20.1", "loader": "forge"}
    assert metadata(both, "1.0.0", "", "release", "abc")["loaders"] == ["forge", "neoforge"]
    old = {"target": "forge-1.14.4", "minecraft": "1.14.4", "loader": "forge"}
    assert metadata(old, "1.0.0", "", "release", "abc")["dependencies"] == [{"project_id": MIXIN_BOOTSTRAP, "dependency_type": "required"}]
    addon = metadata(fabric, "1.0.0", "", "release", "abc", "addon", "port")
    assert addon["name"] == "Infinite Portals Addon - Mali's Fixes 1.0.0 (Fabric 1.21.8)"
    assert addon["dependencies"] == [{"project_id": "port", "dependency_type": "required"}, {"project_id": FABRIC_API, "dependency_type": "required"}]
    import publish_curseforge
    relations = publish_curseforge.metadata({**old, "java": 8}, "1.0.0", "", "release", "addon")["relations"]["projects"]
    assert [p["slug"] for p in relations] == [publish_curseforge.PORT_SLUG, "mixinbootstrap"]
    boundary, body = multipart(data, "a.jar", b"\x00JAR\xff")
    assert body.endswith(f"\r\n--{boundary}--\r\n".encode()) and b'name="data"' in body and b"\x00JAR\xff" in body
    # The extra game versions must be the ranges the jars declare (mc.min to mc.max in the build).
    with open(REPO / "stonecutter.properties.toml", "rb") as file:
        ranges = {key: table["mc"] for key, table in tomllib.load(file).items() if isinstance(table, dict) and "mc" in table}
    for minecraft, declared in ranges.items():
        assert declared["max"] == minecraft, minecraft
        assert [*ALSO_SUPPORTS.get(minecraft, []), minecraft][0] == declared["min"], minecraft
    # The addon declares the same ranges, so the same extra game versions fit its jars.
    with open(MODS["addon"]["repo"] / "stonecutter.properties.toml", "rb") as file:
        assert {key: table["mc"] for key, table in tomllib.load(file).items() if isinstance(table, dict) and "mc" in table} == ranges
    for mod in MODS:
        print(f"{mod}: {len(find_targets(mod, mod_version(mod)))} jars found")
    print("self-test passed")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("command", nargs="?", choices=["setup", "self-test", "environment"])
    parser.add_argument("--mod", default="port", choices=sorted(MODS))
    parser.add_argument("--changelog", help="file with the changelog text (markdown)")
    parser.add_argument("--type", default="release", choices=["release", "beta", "alpha"])
    parser.add_argument("--skip", action="append", default=[], help="targets to leave out, comma separated")
    parser.add_argument("--project", help="Modrinth project slug or ID, if not saved by setup")
    parser.add_argument("--upload", action="store_true", help="really send the files")
    args = parser.parse_args()
    if args.command == "setup":
        setup(args.mod)
    elif args.command == "self-test":
        self_test()
    elif args.command == "environment":
        set_environment(args)
    else:
        publish(args)


if __name__ == "__main__":
    main()
