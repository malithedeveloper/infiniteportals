#!/usr/bin/env python3
"""Reference tooling for the 20w14infinite snapshot.

The port is checked against the snapshot's own code: this script downloads the snapshot from Mojang, gives it
readable names with Mojang's published mappings and runs Oracle.java against it. Nothing it downloads is part
of the repository; everything lands in .snapshot/ at the repository root.

    python3 tools/snapshot/snapshot.py fetch            download and remap (once)
    python3 tools/snapshot/snapshot.py oracle ARGS...    run Oracle.java with ARGS, JSON on stdout
    python3 tools/snapshot/snapshot.py oracle X.java ARGS...    run another program of this folder the same way
"""
import hashlib
import json
import os
import subprocess
import sys
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
HERE = os.path.dirname(os.path.abspath(__file__))
CACHE = os.path.join(ROOT, '.snapshot')
VERSION = '20w14infinite'
MANIFEST = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json'
# Remapping tools, pinned.
TOOLS = [
    'https://maven.fabricmc.net/net/fabricmc/mapping-io/0.8.0/mapping-io-0.8.0.jar',
    'https://maven.fabricmc.net/net/fabricmc/tiny-remapper/0.8.7/tiny-remapper-0.8.7.jar',
] + ['https://repo1.maven.org/maven2/org/ow2/asm/%s/9.9/%s-9.9.jar' % (a, a)
     for a in ('asm', 'asm-commons', 'asm-tree', 'asm-util', 'asm-analysis')]


def download(url, path, sha1=None):
    if os.path.exists(path):
        return path
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with urllib.request.urlopen(url, timeout=120) as response:
        data = response.read()
    if sha1 and hashlib.sha1(data).hexdigest() != sha1:
        raise SystemExit('checksum mismatch for ' + url)
    with open(path + '.part', 'wb') as out:
        out.write(data)
    os.replace(path + '.part', path)
    return path


def version_json():
    path = os.path.join(CACHE, VERSION + '.json')
    if not os.path.exists(path):
        with urllib.request.urlopen(MANIFEST, timeout=60) as response:
            manifest = json.load(response)
        entry = next(v for v in manifest['versions'] if v['id'] == VERSION)
        download(entry['url'], path, entry['sha1'])
    with open(path) as f:
        return json.load(f)


def libraries(meta):
    """The plain library jars; natives and platform-specific entries are not needed to run game logic."""
    paths = []
    for lib in meta['libraries']:
        artifact = lib.get('downloads', {}).get('artifact')
        if not artifact or 'rules' in lib or 'natives' in lib:
            continue
        paths.append(download(artifact['url'], os.path.join(CACHE, 'libraries', artifact['path']), artifact['sha1']))
    return paths


def named_jar():
    return os.path.join(CACHE, VERSION + '-named.jar')


def fetch():
    meta = version_json()
    client = meta['downloads']['client']
    mappings = meta['downloads']['client_mappings']
    jar = download(client['url'], os.path.join(CACHE, VERSION + '.jar'), client['sha1'])
    txt = download(mappings['url'], os.path.join(CACHE, VERSION + '.txt'), mappings['sha1'])
    libraries(meta)
    tools = [download(url, os.path.join(CACHE, 'tools', url.rsplit('/', 1)[1])) for url in TOOLS]
    if not os.path.exists(named_jar()):
        subprocess.check_call(['java', '-cp', os.pathsep.join(tools), os.path.join(HERE, 'Remap.java'), jar, txt, named_jar()])
    print(named_jar())


def oracle(args):
    meta = version_json()
    if not os.path.exists(named_jar()):
        fetch()
    classpath = os.pathsep.join([named_jar()] + libraries(meta))
    # Source-file mode compiles Oracle.java in memory against the named snapshot. The game writes a logs
    # folder into the working directory, so it runs inside the cache.
    # A first argument ending in .java names another program in this folder, written the same way.
    program = args.pop(0) if args and args[0].endswith('.java') else 'Oracle.java'
    subprocess.check_call(['java', '-Xss8m', '-cp', classpath, os.path.join(HERE, program)] + args, cwd=CACHE)


if __name__ == '__main__':
    if len(sys.argv) < 2 or sys.argv[1] not in ('fetch', 'oracle'):
        raise SystemExit(__doc__)
    fetch() if sys.argv[1] == 'fetch' else oracle(sys.argv[2:])
