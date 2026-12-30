"""Check the universal distribution's adapter coverage and packaging invariants."""
from pathlib import Path
import hashlib
import io
import json
import struct
import tomllib
import zipfile
from project_paths import SHARED_ADAPTERS, runtime_jar, mod_metadata

ROOT = Path(__file__).resolve().parents[1]
TARGETS = {
    'fabric_1.20.1', 'fabric_1.21.1', 'fabric_1.21.11',
    'fabric_26.1.2', 'fabric_26.2', 'fabric_26.3', 'fabric_26.4', 'fabric_26.4.1',
    'forge_1.16.5', 'forge_1.19.2', 'forge_1.20.1',
    'neoforge_1.21.1', 'neoforge_1.21.11', 'neoforge_26.1.2', 'neoforge_26.2', 'neoforge_26.3',
    'neoforge_26.4', 'neoforge_26.4.1',
}


def require(condition, message):
    if not condition:
        raise SystemExit(message)


def class_version(data):
    require(data[:4] == b'\xca\xfe\xba\xbe', 'Invalid class file')
    return struct.unpack('>H', data[6:8])[0]


def verify():
    artifact = runtime_jar()
    with zipfile.ZipFile(artifact) as outer:
        require(outer.namelist()[0] == 'META-INF/MANIFEST.MF', 'Bootstrap manifest must be first for streaming JAR readers')
        index = dict(line.split('=', 1) for line in outer.read('META-INF/eqlib/adapters.properties').decode().splitlines() if line)
        require(set(index) == {t + '.' + m for t in TARGETS for m in ['prod', 'dev']}, 'Unexpected adapter matrix')
        fabric = json.loads(outer.read('fabric.mod.json'))
        languages = {'assets/eqlib/lang/en_us.json', 'assets/eqlib/lang/pl_pl.json'}
        require(languages.issubset(outer.namelist()), 'Missing Fabric light messages')
        require(json.loads(outer.read('assets/eqlib/lang/en_us.json')).keys() ==
                json.loads(outer.read('assets/eqlib/lang/pl_pl.json')).keys(), 'Light translations differ in coverage')
        require(set(fabric['depends']['minecraft']) == {t.split('_', 1)[1] for t in TARGETS if t.startswith('fabric_')}, 'Wrong Fabric support range')
        metadata = mod_metadata()
        for field, key in [('id', 'mod_id'), ('version', 'mod_version'), ('name', 'mod_name'), ('description', 'mod_description'), ('license', 'mod_license')]:
            require(fabric[field] == metadata[key], 'Wrong universal metadata: ' + field)
        with zipfile.ZipFile(io.BytesIO(outer.read('META-INF/eqlib/core.jar'))) as core:
            require(core.namelist(), 'Empty neutral core')
            require('com/cookiecraftmods/eqlib/core/light/LightBindings.class' in core.namelist(), 'Missing light bindings')
            for name in core.namelist():
                require(name.startswith('com/cookiecraftmods/eqlib/core/') and name.endswith('.class'), 'Unexpected neutral-core entry: ' + name)
                require(class_version(core.read(name)) == 52, 'Neutral core must run on Java 8')
                require(b'net/minecraft' not in core.read(name), 'Minecraft reference in neutral core')
        for target in sorted(TARGETS):
            for mode in ['prod', 'dev']:
                with zipfile.ZipFile(io.BytesIO(outer.read(index[target + '.' + mode]))) as adapter:
                    require(adapter.namelist()[0] == 'META-INF/MANIFEST.MF', 'Adapter manifest must be first: ' + target)
                    names = set(adapter.namelist())
                    if target.startswith('fabric_'):
                        adapter_metadata = json.loads(adapter.read('fabric.mod.json'))
                        if target in ('fabric_26.4', 'fabric_26.4.1'):
                            require(set(adapter_metadata['depends']['minecraft']) == {'26.4', '26.4.1'},
                                    'Wrong shared Fabric versions: ' + target)
                        fields = [('id', 'mod_id'), ('version', 'mod_version'), ('name', 'mod_name'), ('description', 'mod_description'), ('license', 'mod_license')]
                    else:
                        descriptor = 'META-INF/' + ('mods.toml' if target.startswith('forge_') else 'neoforge.mods.toml')
                        document = tomllib.loads(adapter.read(descriptor).decode())
                        if target in ('neoforge_26.4', 'neoforge_26.4.1'):
                            ranges = [dep['versionRange'] for dep in document['dependencies'][metadata['mod_id']]
                                      if dep['modId'] == 'minecraft' and dep['type'] == 'required']
                            require(ranges == ['[26.4,26.4.1]'], 'Wrong shared NeoForge versions: ' + target)
                        adapter_metadata = {**document['mods'][0], 'license': document['license']}
                        fields = [('modId', 'mod_id'), ('version', 'mod_version'), ('displayName', 'mod_name'), ('description', 'mod_description'), ('license', 'mod_license')]
                    for field, key in fields:
                        require(adapter_metadata[field] == metadata[key], 'Wrong adapter metadata: ' + target + ':' + mode + ':' + field)
                    require('com/cookiecraftmods/eqlib/api/FurnitureApi.class' in names, 'Missing public API: ' + target)
                    require(not any(n.startswith('com/cookiecraftmods/eqlib/core/') for n in names), 'Duplicated core: ' + target)
                    config = json.loads(adapter.read('eqlib.mixins.json'))
                    require({'LightUseMixin', 'LightRemovalMixin'}.issubset(config['mixins']), 'Missing light hooks: ' + target)
                    require(languages.issubset(names), 'Missing adapter light messages: ' + target)
                    require(not any(n.endswith('/LightScenarios.class') or n.startswith('data/eqlib/tags/block/light_')
                                    for n in names), 'Light test fixture in release: ' + target)
                    for mixin in config['mixins'] + config['client']:
                        require(config['package'].replace('.', '/') + '/' + mixin + '.class' in names, 'Missing mixin: ' + target + ':' + mixin)
                    for name in names:
                        if name.endswith('.class'):
                            require(b'com/cookiecraftmods/mdm/' not in adapter.read(name), 'Consumer dependency: ' + target + ':' + name)
            api = ROOT / 'build/api' / ('eqlib-' + target + '.jar')
            with zipfile.ZipFile(api) as development:
                require('com/cookiecraftmods/eqlib/core/clock/ClockTime.class' in development.namelist(), 'Missing core in development API: ' + target)
        for folder, targets in SHARED_ADAPTERS.items():
            for mode in ('prod', 'dev'):
                expected = f'META-INF/eqlib/adapters/{folder}-{mode}.jar'
                require(all(index[f'{target}.{mode}'] == expected for target in targets),
                        'Wrong shared adapter: ' + expected)
            apis = {(ROOT / 'build/api' / f'eqlib-{target}.jar').read_bytes() for target in targets}
            require(len(apis) == 1, 'Shared development APIs differ: ' + folder)
        for name in outer.namelist():
            if name.endswith('.class'):
                release = class_version(outer.read(name))
                require(release == (61 if '/forge/DependencyLocator' in name or '/neoforge/' in name else 52), 'Unexpected bootstrap bytecode: ' + name)
    report = {'jar': str(artifact), 'bytes': artifact.stat().st_size,
              'sha256': hashlib.sha256(artifact.read_bytes()).hexdigest(),
              'targets': sorted(TARGETS), 'packaging': 'passed',
              'note': 'Packaging verification is separate from runtime validation.'}
    (ROOT / 'dist/universal-packaging.json').write_text(json.dumps(report, indent=2) + '\n')
    print('Verified universal packaging:', len(TARGETS), 'targets;', report['bytes'], 'bytes;', report['sha256'])


if __name__ == '__main__':
    verify()
