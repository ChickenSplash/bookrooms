#!/usr/bin/env python3
"""Publish Bookrooms on Modrinth: the project (first time), its page (from docs/modrinth.md), icon,
gallery, and a version from build/jar (one Modrinth version per Minecraft version and loader). Needs MODRINTH_TOKEN in the
environment or in .env (never committed; never printed here).

  scripts/modrinth.py create          # make the project as a draft (once)
  scripts/modrinth.py page [--new-gallery]
  scripts/modrinth.py version 0.9.1   # upload every jar in build/jar of that version, changelog from the GitHub release
  scripts/modrinth.py submit          # send the draft for Modrinth's review
"""
import json, os, pathlib, subprocess, sys, urllib.error, urllib.parse, urllib.request, uuid

ROOT = pathlib.Path(__file__).resolve().parent.parent
API = 'https://api.modrinth.com/v2'
SLUG = 'bookrooms'
FABRIC_API = 'P7dR8mSH'
TOKEN = os.environ.get('MODRINTH_TOKEN') or next(
    l.split('=', 1)[1].strip() for l in (ROOT / '.env').read_text().splitlines() if l.startswith('MODRINTH_TOKEN='))
SUMMARY = 'An endless, dark bookshelf maze dimension reached through lantern-lit bookshelf portals. With flocks of flying books. Vanilla plus.'
LINKS = {
    'source_url': 'https://github.com/ChickenSplash/bookrooms',
    'issues_url': 'https://github.com/ChickenSplash/bookrooms/issues',
    'wiki_url': 'https://github.com/ChickenSplash/bookrooms/blob/main/docs/how-it-works.md',
}
SHOTS = [('room', 'A lantern-lit room', 'Five levels of bookshelf corridors, lit only by the odd lantern.'),
         ('lectern', 'Lecterns', 'Lecterns hold books of nonsense.'),
         ('books', 'Flying books', 'Jump, sprint or break a block and a flock bursts out of the shelves.'),
         ('opening', 'Big openings', 'Openings drop through up to four floors.'),
         ('stairwell', 'Stairs', 'Stairs join the levels.'),
         ('chest', 'Chests', 'Chests with stronghold library loot.'),
         ('enchanting', 'Enchanting rooms', 'Rare rooms ringed with bookshelves.'),
         ('stone-floor', 'Stone brick districts', 'Whole areas of worn stone bricks, here with a portal home.'),
         ('enderman', 'Endermen', 'Something tall in the corridors.'),
         ('window', 'Looking through', 'Corridors open onto each other.')]


def call(method, path, body=None, content_type='application/json'):
    data = json.dumps(body).encode() if content_type == 'application/json' and body is not None else body
    request = urllib.request.Request(API + path, data=data, method=method,
                                     headers={'Authorization': TOKEN, 'User-Agent': 'bookrooms-publisher', 'Content-Type': content_type})
    try:
        with urllib.request.urlopen(request) as response:
            text = response.read().decode()
            return json.loads(text) if text else None
    except urllib.error.HTTPError as e:
        sys.exit(f'{method} {path}: {e.code} {e.read().decode()[:500]}')


def multipart(parts):
    boundary = uuid.uuid4().hex
    body = b''
    for name, filename, ctype, content in parts:
        disposition = f'form-data; name="{name}"' + (f'; filename="{filename}"' if filename else '')
        body += f'--{boundary}\r\nContent-Disposition: {disposition}\r\nContent-Type: {ctype}\r\n\r\n'.encode() + content + b'\r\n'
    return body + f'--{boundary}--\r\n'.encode(), f'multipart/form-data; boundary={boundary}'


def create():
    data = {'slug': SLUG, 'title': 'Bookrooms', 'description': SUMMARY, 'body': (ROOT / 'docs/modrinth.md').read_text(),
            'project_type': 'mod', 'categories': ['worldgen', 'adventure'], 'additional_categories': [],
            'client_side': 'required', 'server_side': 'required', 'license_id': 'GPL-3.0-or-later',
            'initial_versions': [], 'is_draft': True, **LINKS}
    body, ctype = multipart([('data', None, 'application/json', json.dumps(data).encode()),
                             ('icon', 'icon.png', 'image/png', (ROOT / 'assets/bookrooms/icon.png').read_bytes())])
    made = call('POST', '/project', body, ctype)
    print(f'project {made["slug"]} created as a draft ({made["id"]})')


def page():
    project = call('GET', f'/project/{SLUG}')
    pid = project['id']
    call('PATCH', f'/project/{pid}', {'description': SUMMARY, 'body': (ROOT / 'docs/modrinth.md').read_text(),
                                      'categories': ['worldgen', 'adventure'], 'client_side': 'required',
                                      'server_side': 'required', 'license_id': 'GPL-3.0-or-later', **LINKS})
    print('page: description, tags and links set')
    call('PATCH', f'/project/{pid}/icon?ext=png', (ROOT / 'assets/bookrooms/icon.png').read_bytes(), 'image/png')
    print('page: icon set')
    if project['gallery'] and '--new-gallery' not in sys.argv:
        print(f'page: gallery already has {len(project["gallery"])} images, left as is (--new-gallery replaces them)')
        return
    for image in project['gallery']:
        call('DELETE', f'/project/{pid}/gallery?' + urllib.parse.urlencode({'url': image['url']}))
    for i, (name, title, about) in enumerate(SHOTS):
        query = urllib.parse.urlencode({'ext': 'webp', 'featured': str(i == 0).lower(), 'title': title, 'description': about, 'ordering': i})
        call('POST', f'/project/{pid}/gallery?{query}', (ROOT / f'showcase/shots/{name}.webp').read_bytes(), 'image/webp')
        print(f'page: gallery {title}')


LOADERS = {'fabric': ('Fabric', [{'project_id': FABRIC_API, 'dependency_type': 'required'}]), 'neoforge': ('NeoForge', []), 'forge': ('Forge', [])}


def version(number):
    notes = subprocess.run(['gh', 'release', 'view', f'v{number}', '--json', 'body', '-q', '.body'],
                           cwd=ROOT, capture_output=True, text=True, check=True).stdout.strip()
    pid = call('GET', f'/project/{SLUG}')['id']
    # bookrooms-<number>+<Minecraft version>-<loader>.jar, as the build names them.
    jars = sorted((ROOT / 'build/jar').glob(f'bookrooms-{number}+*.jar'))
    if not jars:
        sys.exit(f'no jars for {number} in build/jar: build first')
    for jar in jars:
        minecraft, loader = jar.stem.removeprefix(f'bookrooms-{number}+').rsplit('-', 1)
        name, dependencies = LOADERS[loader]
        data = {'name': f'Bookrooms {number} ({name} {minecraft})', 'version_number': f'{number}+{minecraft}-{loader}', 'changelog': notes,
                'dependencies': dependencies, 'game_versions': [minecraft], 'version_type': 'beta', 'loaders': [loader],
                'featured': True, 'project_id': pid, 'file_parts': ['jar'], 'primary_file': 'jar'}
        body, ctype = multipart([('data', None, 'application/json', json.dumps(data).encode()),
                                 ('jar', jar.name, 'application/java-archive', jar.read_bytes())])
        made = call('POST', '/version', body, ctype)
        print(f'version {made["version_number"]} uploaded ({made["id"]})')


def submit():
    call('PATCH', f'/project/{SLUG}', {'status': 'processing'})
    print('project submitted for review')


if __name__ == '__main__':
    match sys.argv[1:]:
        case ['create']: create()
        case ['page', *_]: page()
        case ['version', number]: version(number)
        case ['submit']: submit()
        case _: sys.exit(__doc__)
