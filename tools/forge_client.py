#!/usr/bin/env python3
"""Starts a client that the Forge installer set up, the way the vanilla launcher would, for a test.

    tools/headless.sh python3 tools/forge_client.py GAME_DIR VERSION_ID VANILLA_JSON ASSETS_DIR [JVM args...]

GAME_DIR is the folder given to the installer's --installClient, VANILLA_JSON the game's own version file and
ASSETS_DIR an assets folder with that version's index (Loom keeps both in ~/.gradle/caches/fabric-loom). Missing
vanilla libraries are downloaded into GAME_DIR/libraries. Offline account.
"""
import hashlib, json, os, subprocess, sys, urllib.request, zipfile

game, version, vanilla_json, assets = sys.argv[1:5]
extra_jvm = sys.argv[5:]
lib_dir = os.path.join(game, 'libraries')
forge = json.load(open(os.path.join(game, 'versions', version, version + '.json')))
vanilla = json.load(open(vanilla_json))


def allowed(rules):
    if not rules:
        return True
    ok = False
    for rule in rules:
        if 'features' in rule:
            return False  # demo, custom size, quick play: none wanted
        os_rule = rule.get('os', {})
        if os_rule.get('name', 'linux') == 'linux' and os_rule.get('arch', 'x86_64') in ('x86_64', 'x86'):
            ok = rule['action'] == 'allow'
    return ok


def library(lib):
    art = lib.get('downloads', {}).get('artifact')
    if not art or not allowed(lib.get('rules')):
        return None
    return fetch(art)


def fetch(art):
    path = os.path.join(lib_dir, art['path'])
    if not os.path.exists(path):
        os.makedirs(os.path.dirname(path), exist_ok=True)
        data = urllib.request.urlopen(art['url']).read()
        if art.get('sha1') and hashlib.sha1(data).hexdigest() != art['sha1']:
            sys.exit('checksum mismatch: ' + art['url'])
        open(path, 'wb').write(data)
    return path


classpath = []
for lib in forge['libraries'] + vanilla['libraries']:
    path = library(lib)
    if path and path not in classpath:
        classpath.append(path)
classpath.append(os.path.join(game, 'versions', vanilla['id'], vanilla['id'] + '.jar'))

# Before 1.19 the native libraries came as a classifier of their library, which the launcher unpacks.
natives = os.path.join(game, 'natives')
for lib in vanilla['libraries']:
    classifier = lib.get('natives', {}).get('linux')
    if classifier and allowed(lib.get('rules')):
        with zipfile.ZipFile(fetch(lib['downloads']['classifiers'][classifier])) as jar:
            jar.extractall(natives, [n for n in jar.namelist() if not n.startswith('META-INF/') and not n.endswith('/')])

values = {
    'natives_directory': natives, 'launcher_name': 'test', 'launcher_version': '1',
    'classpath': os.pathsep.join(classpath), 'classpath_separator': os.pathsep, 'library_directory': lib_dir,
    'version_name': version, 'game_directory': game, 'assets_root': assets, 'assets_index_name': vanilla['assetIndex']['id'],
    'auth_player_name': 'Tester', 'auth_uuid': '00000000000000000000000000000000', 'auth_access_token': '0',
    'clientid': '0', 'auth_xuid': '0', 'user_type': 'legacy', 'version_type': 'release',
}


def args(entries):
    out = []
    for entry in entries:
        if isinstance(entry, str):
            out.append(entry)
        elif allowed(entry.get('rules')):
            out += entry['value'] if isinstance(entry['value'], list) else [entry['value']]
    for key, value in values.items():
        out = [a.replace('${' + key + '}', value) for a in out]
    return out


command = (['java'] + extra_jvm + args(vanilla['arguments']['jvm'] + forge['arguments']['jvm'])
           + [forge['mainClass']] + args(vanilla['arguments']['game'] + forge['arguments']['game']))
os.chdir(game)
sys.exit(subprocess.call(command))
