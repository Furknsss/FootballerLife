"""Compile cached season pages into the game's compact UTF-8 roster pack."""
from collections import Counter
import csv, gzip, html, json, re
from PIL import Image
from fetch import here, cache, leagues, competition, calendar, fetch

root = here.parents[1] / 'app/src/main/assets/football'
root.mkdir(parents=True,exist_ok=True)
logos = root / 'clubs'
logos.mkdir(exist_ok=True)
leaguelogos_dir = root / 'leaguelogos'
leaguelogos_dir.mkdir(exist_ok=True)
competitions_dir = root / 'competitions'
competitions_dir.mkdir(exist_ok=True)
aliases = {}
for prefix, keys, ids in [
    ('TSL','GS FB BJK TS SAM EYU GOZ IBFK KAS KON CRS ALN GFK GEN KOC AMED COR ERZ',
     '141 36 114 449 152 7160 1467 6890 10484 2293 126 11282 2832 820 120 12382 37951 39722'),
    ('T1','BURSA ANT KAY KARAGUMRUK BOD IGDIR EROK IST BATMAN SIV MAN VAN MUG PENDIK UMR BANDIRMA MARDIN SARI KECIOREN BOLU',
     '20 589 3205 6646 44006 74664 45269 924 3211 2381 48913 3173 2378 3209 24245 20760 68377 518 12388 3207'),
    ('ENG','MCI ARS LIV CHE MUN TOT BHA AVL','281 11 31 631 985 148 1237 405'),
    ('ESP','RMA BAR ATM RSO ATH VIL BET SEV','418 131 13 681 621 1050 150 368'),
    ('ITA','INT JUV MIL NAP ATA ROM LAZ FIO','46 506 5 6195 800 12 398 430'),
    ('FRA','OM PSG ASM LIL OL NIC LEN REN','244 583 162 1082 1041 417 826 273'),
    ('GER','BAY B04 BVB RBL SGE VFB SCF SVW','27 15 16 23826 24 79 60 86'),
    ('POR','SLB SCP FCP BRA VIT FAM GIL RIO','294 336 720 1075 2420 3329 2424 2425'),
]:
    aliases.update({cid:prefix+'_'+key for cid,key in zip(ids.split(),keys.split(),strict=True)})

featured = dict(zip('532826 861410 845654 875334 541537 369316 126414'.split(),
    'MASON_GREENWOOD ARDA_GULER KENAN_YILDIZ SEMIH_KILICSOY BARIS_ALPER FERDI_KADIOGLU HAKAN_CALHANOGLU'.split()))
profiles={}
with (cache/'player_profiles.csv').open() as rows:
    for p in csv.DictReader(rows):
        if p['current_club_id'] in ('123','515'):continue
        profiles[p['player_id']]=[p['date_of_birth'],p['place_of_birth'],
            int(float(p['height'] or 0)),p['foot'],p['player_image_url'].split('/')[-1].split('?')[0]]
positions = {'Goalkeeper':'GK','Centre-Back':'CB','Left-Back':'FB','Right-Back':'FB',
    'Defensive Midfield':'DM','Central Midfield':'CM','Attacking Midfield':'AM',
    'Left Midfield':'WG','Right Midfield':'WG','Left Winger':'WG','Right Winger':'WG',
    'Second Striker':'ST','Centre-Forward':'ST','Attack':'ST','Defender':'CB','Midfield':'CM',
    'Sweeper':'CB','Left Wing-Back':'WB','Right Wing-Back':'WB'}

def match(pattern,text,default=''):
    m=re.search(pattern,text,re.S)
    return html.unescape(m[1]).strip() if m else default

def clean(t):
    return ' '.join(html.unescape(re.sub('<[^>]+>',' ',t)).split())

def make_logo(cid):
    dest = logos / (cid+'.webp')
    src = cache / (cid+'.png')
    hd = cache / ('hd-'+cid+'.png')
    if hd.exists():
        with Image.open(hd) as upgrade:
            if max(upgrade.size)>=500 and (not src.exists() or max(Image.open(src).size)<500):
                src=hd
    if not src.exists(): return 0,''
    try:
        with Image.open(src) as im:
            size=max(im.size)
            if size < 32 or im.width*im.height > 40000000: return 0,''
            if not dest.exists() or dest.stat().st_mtime < src.stat().st_mtime:
                im.thumbnail((768,768), Image.Resampling.LANCZOS)
                im.save(dest,quality=91,method=3)
            small=im.convert('RGBA').resize((40,40))
            colors=Counter((r//24,g//24,b//24) for r,g,b,a in small.getdata()
                           if a>185 and max(r,g,b)-min(r,g,b)>42)
            color=('#%02X%02X%02X'%tuple(v*24+10 for v in colors.most_common(1)[0][0])) if colors else '#303845'
            return min(size,768),color
    except (OSError,ValueError):
        return 0,''

def parse_team(cid,season):
    path = cache / (f'team-{cid}.html' if season=='2026' else f'team-{cid}-{season}.html')
    if not path.exists(): return [],'',0
    page=path.read_text()
    stadium = match(r'Stadium:(.*?)</li>',page)
    ground = clean(match(r'<a [^>]+>(.*?)</a>',stadium))
    seats = int(re.sub(r'\D','',match(r'([\d.,]+) Seats',stadium)) or 0)
    squad={}
    for row in page.split('rueckennummer bg_')[1:]:
        row=row.split('</table>\n</td>',1)
        if len(row)!=2: continue
        head,tail=row[0],row[1].split('</tr>',1)[0]
        pid=match(r'/profil/spieler/(\d+)',head)
        name=clean(match(r'/profil/spieler/\d+"[^>]*>(.*?)</a>',head))
        pos=clean(match(r'<tr>\s*<td>\s*([^<]+)</td>',head))
        number=match(r'rn_nummer[^>]*>(\d+)',head,'0')
        age=match(r'<td class="zentriert">(\d{1,2})</td>',tail,'0')
        nation=match(r'/flagge/[^"]+" title="([^"]+)"',tail)
        contract=match(r'\d\d/\d\d/(\d{4})',tail,'0')
        photo=match(r'(?i)/portrait/medium/([A-Za-z0-9_-]+\.(?:jpg|jpeg|png|webp))',head)
        birth,place,height,foot,previous=profiles.get(pid,['','',0,'',''])
        if not photo.startswith(pid+'-'):photo=previous
        if not re.fullmatch(pid+r'(?:-[A-Za-z0-9_-]+)?\.(jpg|jpeg|png|webp)',photo,re.I): photo=''
        value=re.search(r'€([\d.]+)([KkMm]?)',tail)
        euros=round(float(value[1])*{'k':1000,'m':1000000,'':1}[value[2].lower()]) if value else 0
        if not pid or not name: continue
        uid='REAL_'+featured[pid] if pid in featured else 'TM_'+pid
        squad[uid]=[uid,name,positions.get(pos,'CM'),number,age,int('Team captain' in head),nation,contract,euros,photo,
                    birth,place,height,foot]
    return list(squad.values()),ground,seats

def usl_roster(cid):
    eid={'64480':'19405','69044':'20687','129326':'131579'}[cid]
    data=json.loads(fetch(f'usl-{eid}.json',
        f'https://site.api.espn.com/apis/site/v2/sports/soccer/usa.usl.1/teams/{eid}/roster?season=2026'))
    assert data['season']['year']==2026 and data['team']['id']==eid
    members=[]
    for a in data['athletes']:
        pos={'G':'GK','D':'CB','M':'CM','F':'ST'}[a['position']['abbreviation']]
        members.append(['ESPN_'+a['id'],a['displayName'],pos,int(a.get('jersey') or 0),
            a.get('age') or 0,0,a.get('citizenship',''),0,0,'',(a.get('dateOfBirth') or '')[:10],
            a.get('birthPlace',{}).get('city',''),round((a.get('height') or 0)*2.54),''])
    return members

def write():
    records=[]
    report=[]
    gaps=[]
    seen=set()
    ids=set()
    lower={'TR3A':'T2B','TR3B':'T2R','TR4A':'T3A','TR4B':'T3B','TR4C':'T3C'}
    league_logos={}
    for league in leagues:
        code,lid,country,tier,slug=league
        season='2025' if code in calendar else '2026'
        file=cache/(f'{code}-2025.html' if season=='2025' else code+'.html')
        if not file.exists(): raise FileNotFoundError(file)
        page=file.read_text()
        title=clean(match(r'<title>(.*?)\s*\|',page))
        name=re.sub(r'\s+(26/27|2026)$','',title).strip()
        teams=competition(league)
        expected=set(re.findall(r'/startseite/verein/(\d+)/saison_id/202[56]',page.partition('<table class="items"')[2].split('</tbody>')[0]))
        if not teams or not title.endswith(('26/27','2026')) or set(teams)!=expected:
            gaps.append([code,'competition',title,len(teams),sorted(expected-set(teams))])
            continue
        # Lig logosu: Transfermarkt sayfasından çektir
        lid_url = cache/(f'leaguelogo-{code}.png')
        if lid_url.exists():
            league_logos[lid] = f'leaguelogos/{code}.png'
        league_rows=[]
        stats=Counter()
        for cid,(team,path,count) in teams.items():
            members,ground,seats=parse_team(cid,path.split('/')[-1])
            if len(members)!=count:
                gaps.append([code,cid,team,'roster',count,len(members)])
            if code=='USL' and len(members)<11:
                members=usl_roster(cid)
            if len(members)<11:
                gaps.append([code,cid,team,'under 11',len(members)])
            if not members or cid in seen:
                gaps.append([code,cid,team,'empty or duplicate'])
                break
            size,color=make_logo(cid)
            if not size:gaps.append([code,cid,team,'logo'])
            club=aliases.get(cid,lower.get(code,'TM')+'_'+cid)
            league_rows.append(['C',club,cid,team,ground,seats,color or '#303845',size])
            stats['clubs']+=1
            stats['logos']+=int(size>0)
            stats['logos512']+=int(size>=512)
            for member in members:
                league_rows.append(['P']+member)
                stats['roster']+=1
                stats['photos']+=int(bool(member[9]))
        else:
            seen.update(teams)
            records.append(['L',lid,name,country,tier,code,league_logos.get(lid,'')])
            records.extend(league_rows)
            ids.update(row[1] for row in league_rows if row[0]=='P')
            report.append(dict(league=lid,title=title,country=country,tier=int(tier),**stats))
    totals=sum((Counter({k:r[k] for k in ('clubs','logos','logos512','roster','photos')}) for r in report),Counter())
    totals.update(leagues=len(report),players=len(ids))
    print(totals,'issues:',len(gaps))
    totals.update(countries=len({r['country'] for r in report}),
                  portraitIds=len({r[1] for r in records if r[0]=='P' and r[10]}),
                  logos500=sum(r[0]=='C' and r[7]>=500 for r in records))
    # Lig logo dosyalarını kopyala
    for lid, relpath in league_logos.items():
        code = next((l[0] for l in leagues if l[1] == lid), None)
        if code:
            src = cache / f'leaguelogo-{code}.png'
            if src.exists():
                import shutil
                shutil.copy2(src, root / relpath)
    # UEFA etkinlik logolarını indir/kopyala
    comp_logos = {
        'UCL': 'https://img.a.transfermarkt.technology/wappen/original/CL.png',
        'UEL': 'https://img.a.transfermarkt.technology/wappen/original/EL.png',
        'SUP': 'https://img.a.transfermarkt.technology/wappen/original/TUR_SUPER_CUP.png',
    }
    for comp_id, url in comp_logos.items():
        data = fetch(comp_id+'.png', url)
        if data:
            (competitions_dir / f'{comp_id}.png').write_bytes(data)
    (here/'coverage.json').write_text(json.dumps(dict(totals=totals,leagues=report,issues=gaps),ensure_ascii=False,indent=2)+'\n')
    if not report:raise ValueError('No leagues')
    lines=['\t'.join(' '.join(str(v).split()) for v in row) for row in records]
    (root/'season.tsv.gz').write_bytes(gzip.compress(('\n'.join(lines)+'\n').encode(),mtime=0))

if __name__=='__main__':
    write()
