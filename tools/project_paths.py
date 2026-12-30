from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]

SHARED_ADAPTERS = {
    'fabric_26.2-26.3': ('fabric_26.2', 'fabric_26.3'),
    'fabric_26.4-26.4.1': ('fabric_26.4', 'fabric_26.4.1'),
    'neoforge_26.4-26.4.1': ('neoforge_26.4', 'neoforge_26.4.1'),
}


def adapter_for(target):
    return next((folder for folder, targets in SHARED_ADAPTERS.items() if target in targets), target)


def properties(path):
    return dict(line.split('=', 1) for line in path.read_text(encoding='utf-8').splitlines()
                if '=' in line and not line.lstrip().startswith('#'))


def mod_metadata():
    return properties(ROOT / 'gradle.properties')


def runtime_jar():
    metadata = mod_metadata()
    return ROOT / 'dist' / f"{metadata['archives_base_name']}-{metadata['mod_version']}.jar"
