"""Fetch the 2026 season into an external, resumable cache."""
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor
import csv, html, re, subprocess, sys, time

here = Path(__file__).resolve().parent
cache = Path(sys.argv[1])
cache.mkdir(parents=True, exist_ok=True)
leagues = list(csv.reader((here/'leagues.tsv').open(), delimiter='\t'))
calendar = {'MLS1','USL','ARG2','FI1','IR1','NO2','CLPD'}

def fetch(name, url):
    dest = cache / name
    if not dest.exists():
        time.sleep(.3)
        data = subprocess.run(['curl', '-fsSL', '--max-time', '24', '--max-filesize', '4000000', url],
                              stdout=subprocess.PIPE)
        if data.returncode or not data.stdout:
            print('Missing', name, flush=True)
            return b''
        dest.write_bytes(data.stdout)
    return dest.read_bytes()

def competition(league):
    code, _, _, _, slug = league
    season = 2025 if code in calendar else 2026
    page = fetch(f'{code}-{season}.html' if season == 2025 else code+'.html',
                 f'https://www.transfermarkt.com/{slug}/startseite/wettbewerb/{code}/saison_id/{season}').decode()
    if '<table class="items"' not in page:
        return {}
    table = page.split('<table class="items"',1)[1].split('</tbody>',1)[0]
    teams = {}
    for row in re.split('<tr class="(?:odd|even)">', table)[1:]:
        name = re.search(r'<a title="([^"]+)" href="/[^/]+/startseite/verein/(\d+)',row)
        squad = re.search(r'href="(/[^/]+/kader/verein/(\d+)/saison_id/202[56])">(\d+)</a>',row)
        if name and squad and name[2] == squad[2]:
            teams[name[2]] = (html.unescape(name[1]), squad[1], int(squad[3]))
    return teams

def squad(item):
    cid, (_, path, _) = item
    season = path.split('/')[-1]
    fetch(f'team-{cid}-{season}.html' if season != '2026' else 'team-'+cid+'.html','https://www.transfermarkt.com'+path)

def logo(cid):
    url='https://img.a.transfermarkt.technology/wappen/original/'+cid+'.png'
    dest=cache/(cid+'.png')
    if dest.exists() and dest.read_bytes().endswith(b'IEND\xaeB`\x82'):
        return
    chunks=bytearray()
    while len(chunks)<12_000_000:
        start=len(chunks)
        response=subprocess.run(['curl','-fsSL','-i','--max-time','30','--range',
                                 f'{start}-{start+159999}',url],stdout=subprocess.PIPE)
        if response.returncode: break
        headers,_,body=response.stdout.partition(b'\r\n\r\n')
        span=re.search(rb'content-range: bytes (\d+)-\d+/(\d+)',headers,re.I)
        if not body or (span and int(span[1])!=start):break
        chunks.extend(body)
        if not span or len(chunks)==int(span[2]):break
    if chunks.startswith(b'\x89PNG') and chunks.endswith(b'IEND\xaeB`\x82'):
        dest.write_bytes(chunks)
    else:
        if dest.exists():dest.unlink()
        fetch(cid+'.png',url.replace('/original/','/head/'))

def league_logo(code, slug):
    """Transfermarkt lig sayfasından lig logo URL'sini çektirip indir."""
    season = 2025 if code in calendar else 2026
    page = fetch(f'{code}-{season}.html' if season == 2025 else code+'.html',
                 f'https://www.transfermarkt.com/{slug}/startseite/wettbewerb/{code}/saison_id/{season}').decode()
    # Pattern 1: logo/homepageWappen150x150/<tm_code>.png (Transfermarkt competition logo)
    m = re.search(r'(?:src|data-src)="(https://img\.a\.transfermarkt\.technology/logo/homepageWappen150x150/([^"]+?)\.png[^"]*)"', page)
    if m:
        url = m[1]
        fetch(f'leaguelogo-{code}.png', url)
        return m[2]
    # Pattern 2: wappen/original/<id>.png
    m = re.search(r'(?:src|data-src)="(https://[^"]*?/wappen/original/(\d+)\.png[^"]*)"', page)
    if m:
        url, lid = m[1], m[2]
        fetch(f'leaguelogo-{code}.png', url)
        return lid
    # Pattern 3: wappen/big/<id>.png
    m = re.search(r'(?:src|data-src)="(https://[^"]*?/wappen/big/(\d+)\.png[^"]*)"', page)
    if m:
        url, lid = m[1], m[2]
        fetch(f'leaguelogo-{code}.png', url)
        return lid
    return None

if __name__ == '__main__':
    with ThreadPoolExecutor(2) as pool:
        teams = {}
        selected = [l for l in leagues if 'extra' not in sys.argv or l[0] in
                    'CNAT MLS1 USL ARG2 SE1 NO1 BRA1 BRA2 ARGC RSK1 CSL'.split() or leagues.index(l) >= 69]
        for lg, clubs in zip(selected,pool.map(competition,selected)):
            print(lg[0],len(clubs),flush=True)
            teams.update(clubs)
        if 'squads' in sys.argv:
            list(pool.map(squad,teams.items()))
        if 'logos' in sys.argv:
            list(pool.map(logo,teams))
        if 'leaguelogos' in sys.argv:
            for lg in selected:
                league_logo(lg[0], lg[4])
