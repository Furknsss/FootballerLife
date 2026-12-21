"""Supplement low-resolution badges with unambiguous matches in ESPN's 500px directory."""
import json, unicodedata, re, io
from PIL import Image
from fetch import cache, leagues, competition, fetch, ThreadPoolExecutor

def key(name):
    text=unicodedata.normalize('NFKD',name.lower().replace('ı','i').replace('ø','o'))
    text=re.sub(r'\b(fc|afc|cf|sk|jk|ac|sc|fk|ssc|as|rc|cd|us|sv|calcio)\b','',text)
    return re.sub('[^a-z0-9]','',text)

def teams(code):
    data=fetch('espn-'+code+'.json','https://site.api.espn.com/apis/site/v2/sports/soccer/'+code+'/teams')
    if not data:return []
    try:
        return [e['team'] for e in json.loads(data)['sports'][0]['leagues'][0]['teams']]
    except (KeyError,IndexError,ValueError):return []

def upgrade(pair):
    cid,other=pair
    name='hd-'+cid+'.png'
    pic=fetch(name,'https://a.espncdn.com/i/teamlogos/soccer/500/'+other+'.png')
    if pic:
        with Image.open(io.BytesIO(pic)) as im:
            im.load()
            if max(im.size)>=500:
                return True
    return False

if __name__=='__main__':
    countries={'ENG':'eng','ESP':'esp','ITA':'ita','GER':'ger','FRA':'fra','POR':'por','NED':'ned',
        'TR':'tur','SCO':'sco','BEL':'bel','GRE':'gre','AUT':'aut','SUI':'sui','DEN':'den','RUS':'rus',
        'BRA':'bra','ARG':'arg','MEX':'mex','USA':'usa','JPN':'jpn','KSA':'ksa','AUS':'aus','NOR':'nor',
        'SWE':'swe','POL':'pol','CHN':'chn','CRO':'cro','IRL':'irl','RSA':'rsa','COL':'col','CHI':'chi'}
    pairs={}
    with ThreadPoolExecutor(2) as pool:
        for league in leagues:
            _,lid,_,tier,_=league
            prefix=lid.split('_')[0]
            if prefix not in countries or int(tier)>(5 if prefix=='ENG' else 2):continue
            code={'USA_L1':'usa.1','USA_L2':'usa.usl.1','AUS_L1':'aus.1'}.get(lid,countries[prefix]+'.'+tier)
            candidates=teams(code)
            for cid,(name,_,_) in competition(league).items():
                dest=cache/(cid+'.png')
                if dest.exists():
                    try:
                        with Image.open(dest) as im:
                            if max(im.size)>=500:continue
                    except OSError:pass
                match={t['id'] for t in candidates if key(name) in
                    (key(t['displayName']),key(t.get('shortDisplayName',''))) and len(key(name))>=4}
                if len(match)==1:pairs[cid]=match.pop()
        results=list(pool.map(upgrade,pairs.items()))
    print(sum(results),'upgrades')
    (cache/'hd.json').write_text(json.dumps({k:v for (k,v),ok in zip(pairs.items(),results) if ok}))
