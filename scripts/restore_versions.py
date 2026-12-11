#!/usr/bin/env python3
"""Restore the original APK/ZIP files from checked and ordered archive parts."""
import argparse
import hashlib
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def restore_asset(asset, output):
    name = asset['name']
    if Path(name).name != name:
        raise ValueError('Unsafe asset filename')
    output.mkdir(parents=True, exist_ok=True)
    destination = output / name
    temporary = destination.with_name(name + '.tmp')
    digest = hashlib.sha256()
    total = 0
    try:
        with temporary.open('wb') as writer:
            for part in asset['parts']:
                path = (ROOT / part['path']).resolve()
                if not path.is_relative_to(ROOT / 'archive' / 'parts'):
                    raise ValueError('Unsafe archive part path')
                data = path.read_bytes()
                if len(data) != part['size'] or hashlib.sha256(data).hexdigest() != part['sha256']:
                    raise ValueError('Archive part checksum mismatch: ' + part['path'])
                writer.write(data)
                digest.update(data)
                total += len(data)
        if total != asset['size'] or digest.hexdigest() != asset['sha256']:
            raise ValueError('Original asset checksum mismatch: ' + name)
        temporary.replace(destination)
    finally:
        temporary.unlink(missing_ok=True)
    return destination


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--tag', help='Restore only this tag, for example v0.11.8')
    parser.add_argument('--output', type=Path, default=ROOT / 'restored')
    args = parser.parse_args()
    catalog = json.loads((ROOT / 'archive' / 'catalog.json').read_text())
    selected = [v for v in catalog['versions'] if not args.tag or v['tag'] == args.tag]
    if args.tag and not selected:
        parser.error('Unknown tag: ' + args.tag)
    for version in selected:
        folder = args.output / version['tag']
        checksums = []
        for asset in version['assets']:
            path = restore_asset(asset, folder)
            checksums.append(asset['sha256'] + '  ' + asset['name'])
            print('Verified:', path)
        (folder / 'SHA256SUMS.txt').write_text('\n'.join(checksums) + '\n')


if __name__ == '__main__':
    main()
