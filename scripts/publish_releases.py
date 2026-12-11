#!/usr/bin/env python3
"""Publish verified original files as GitHub Releases, without rebuilding APKs."""
import hashlib
import json
import os
import subprocess
import urllib.error
import urllib.parse
import urllib.request
import zipfile
from pathlib import Path, PurePosixPath

from restore_versions import ROOT, restore_asset

TOKEN = os.environ['GH_TOKEN']
REPOSITORY = os.environ['GITHUB_REPOSITORY']
API = os.environ.get('GITHUB_API_URL', 'https://api.github.com')


def request(url, data=None, content_type='application/json', method=None):
    payload = json.dumps(data).encode() if isinstance(data, dict) else data
    headers = {
        'Authorization': 'Bearer ' + TOKEN,
        'Accept': 'application/vnd.github+json',
        'X-GitHub-Api-Version': '2022-11-28',
        'User-Agent': 'SadoiTojik-Archive',
    }
    if payload is not None:
        headers['Content-Type'] = content_type
    req = urllib.request.Request(url, data=payload, headers=headers, method=method)
    with urllib.request.urlopen(req, timeout=300) as response:
        return json.load(response)


def release_for(version, latest_tag):
    url = API + '/repos/' + REPOSITORY + '/releases'
    tag = urllib.parse.quote(version['tag'], safe='')
    try:
        return request(url + '/tags/' + tag)
    except urllib.error.HTTPError as error:
        if error.code != 404:
            raise
    notes = version['notes'] + '\n\nОригинальные сохранённые файлы. APK не пересобирались. SHA-256 указан в SHA256SUMS.txt.\n\nАрхив пока не содержит непрерывную историю от первой версии.'
    return request(url, {
        'tag_name': version['tag'],
        'target_commitish': version['archive_commit'],
        'name': 'Садои тоҷик ' + version['version'],
        'body': notes,
        'prerelease': version['prerelease'],
        'draft': False,
        'make_latest': 'true' if version['tag'] == latest_tag else 'false',
    })


def upload(release, path, digest):
    label = 'sha256:' + digest
    existing = [a for a in release['assets'] if a['name'] == path.name]
    if existing:
        if len(existing) != 1 or existing[0]['size'] != path.stat().st_size or existing[0].get('label') != label:
            raise ValueError('Existing release asset differs: ' + path.name)
        print('Already published:', path.name, flush=True)
        return
    url = release['upload_url'].split('{', 1)[0] + '?' + urllib.parse.urlencode({'name': path.name, 'label': label})
    result = request(url, path.read_bytes(), 'application/octet-stream')
    if result['state'] != 'uploaded' or result['size'] != path.stat().st_size:
        raise ValueError('Upload was not confirmed: ' + path.name)
    remote_digest = result.get('digest')
    if remote_digest and remote_digest != label:
        raise ValueError('Uploaded release asset checksum mismatch: ' + path.name)
    release['assets'].append(result)
    print('Published:', path.name, flush=True)


def extract_latest_source(catalog):
    latest = [v for v in catalog['versions'] if not v['prerelease'] and any(a['kind'] == 'source' for a in v['assets'])][-1:]
    if not latest:
        return
    source = next(a for a in latest[0]['assets'] if a['kind'] == 'source')
    archive = ROOT / 'restored' / latest[0]['tag'] / source['name']
    destination = ROOT / 'source'
    if destination.exists():
        print('Readable source directory already present; keeping it.', flush=True)
        return
    with zipfile.ZipFile(archive) as z:
        for info in z.infolist():
            name = PurePosixPath(info.filename)
            if name.is_absolute() or '..' in name.parts or '.git' in name.parts:
                raise ValueError('Unsafe source archive path')
            if (info.external_attr >> 16) & 0o170000 == 0o120000:
                raise ValueError('Unexpected source archive symlink')
            if info.is_dir():
                continue
            target = destination.joinpath(*name.parts)
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(z.read(info))
    subprocess.run(['git', 'config', 'user.name', 'github-actions[bot]'], check=True)
    subprocess.run(['git', 'config', 'user.email', '41898282+github-actions[bot]@users.noreply.github.com'], check=True)
    subprocess.run(['git', 'add', '--force', 'source'], check=True)
    subprocess.run(['git', 'commit', '-m', 'Добавить читаемые исходники Садои тоҷик 0.11.8'], check=True)
    subprocess.run(['git', 'push', 'origin', 'HEAD:main'], check=True)


def main():
    catalog = json.loads((ROOT / 'archive' / 'catalog.json').read_text())
    latest_tag = next(v['tag'] for v in reversed(catalog['versions']) if not v['prerelease'])
    for version in catalog['versions']:
        folder = ROOT / 'restored' / version['tag']
        assets = []
        sums = []
        for asset in version['assets']:
            path = restore_asset(asset, folder)
            if path.suffix == '.zip':
                with zipfile.ZipFile(path) as archive:
                    damaged = archive.testzip()
                    if damaged:
                        raise ValueError('Damaged source ZIP member: ' + damaged)
            assets.append((path, asset['sha256']))
            sums.append(asset['sha256'] + '  ' + asset['name'])
        checksum_path = folder / 'SHA256SUMS.txt'
        checksum_path.write_text('\n'.join(sums) + '\n')
        assets.append((checksum_path, hashlib.sha256(checksum_path.read_bytes()).hexdigest()))
        release = release_for(version, latest_tag)
        for path, digest in assets:
            upload(release, path, digest)
    extract_latest_source(catalog)


if __name__ == '__main__':
    main()
