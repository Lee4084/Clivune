"""Bounded public-page/local-file import for the explicitly authorized Debug test catalogue.
Requires beautifulsoup4 and zstandard. No playback pages/scripts or account requests.
"""
import argparse, concurrent.futures, datetime, html, io, ipaddress, json, pathlib, re, shutil, time, urllib.parse, urllib.request
from bs4 import BeautifulSoup
import zstandard

ROOT=pathlib.Path(__file__).resolve().parents[1]
OUT=ROOT/'app/src/debug/assets/site-test'
OLD=pathlib.Path('/Users/mac/Desktop/vidbento')
HEADERS={'User-Agent':'Clivune-Catalog-Import/1.0 (public movie metadata test snapshot)','Accept-Encoding':'gzip, deflate, zstd'}

def safe_url(url):
 p=urllib.parse.urlsplit(url)
 if p.scheme!='https' or not p.hostname or p.username or p.password or p.port not in (None,443):raise ValueError('Unsupported URL')
 if p.hostname=='localhost' or p.hostname.endswith(('.local','.localhost')):raise ValueError('Local host rejected')
 try:
  if not ipaddress.ip_address(p.hostname).is_global:raise ValueError('Private host rejected')
 except ValueError:
  if re.fullmatch(r'[0-9.:]+',p.hostname):raise
 return url

class Redirects(urllib.request.HTTPRedirectHandler):
 def redirect_request(self,req,fp,code,msg,headers,newurl):return super().redirect_request(req,fp,code,msg,headers,safe_url(newurl))

def get(url):
 opener=urllib.request.build_opener(Redirects())
 with opener.open(urllib.request.Request(safe_url(url),headers=HEADERS),timeout=18) as r:
  b=r.read(3_000_001)
  if len(b)>3_000_000:raise ValueError('Response too large')
  coding=r.headers.get('Content-Encoding')
  if coding=='zstd':b=zstandard.ZstdDecompressor().stream_reader(io.BytesIO(b)).read(3_000_001)
  elif coding=='gzip':
   import gzip
   b=gzip.GzipFile(fileobj=io.BytesIO(b)).read(3_000_001)
  elif coding=='deflate':
   import zlib
   d=zlib.decompressobj();b=d.decompress(b,3_000_001)
  if len(b)>3_000_000:raise ValueError('Decoded response too large')
  return b,r.headers.get('Content-Type','')

def page(url):return BeautifulSoup(get(url)[0].decode('utf-8'),'html.parser')
def txt(node):return node.get_text(' ',strip=True) if node else ''
def year(s):
 m=re.search(r'(?<!\d)(18\d{2}|19\d{2}|20\d{2})(?!\d)',s);return int(m[1])if m else None

def cards(soup,records,query=None):
 for card in soup.select('article.film-card'):
  a=card.select_one('a[href*="/voddetail/"]');img=card.select_one('img');heading=card.select_one('h3,h2')
  if not(a and img and heading):continue
  if query and not txt(heading).startswith(query):continue
  if any(term in txt(heading) for term in ['电影解说','影视解说','预告片']):continue
  m=re.search(r'/voddetail/(\d+)\.html',a['href'])
  if not m:continue
  status=txt(card.select_one('.film-state'))
  if re.search(r'第\d+集|共(?:[2-9]|\d{2,})集|期',status):continue
  pid=m[1];meta=txt(card.select_one('p'));existing=records.get(pid,{})
  records[pid]={**existing,'id':pid,'title':txt(heading),'year':year(meta),'region':meta.split('·')[1].strip()if '·'in meta else '', 'posterOrigin':html.unescape(img.get('src','')),'sourceUrl':f'https://amj51.com/voddetail/{pid}.html','localPoster':existing.get('localPoster'),'legacyOverview':existing.get('legacyOverview','')}

def enrich(record):
 try:
  s=page(record['sourceUrl']);heading=s.select_one('.pk-detail-heading h1');meta=s.select_one('.pk-meta')
  if heading:record['title']=txt(heading)
  if meta:
   record['year']=year(txt(meta));spans=meta.select('span');record['region']=txt(spans[0])if spans else record.get('region','');record['genre']=txt(spans[1])if len(spans)>1 else ''
  facts={}
  for dt in s.select('.pk-detail-info dt'):
   dd=dt.find_next_sibling('dd')
   if dd:facts[txt(dt)]=txt(dd)
  record['facts']={k:v for k,v in facts.items()if k in ['导演','主演','编剧','上映','片长','语言','别名']}
  img=s.select_one('.pk-detail-poster')
  if img:record['posterOrigin']=html.unescape(img.get('src',''))
  record['detailVerified']=True
 except Exception as e:record['detailError']=type(e).__name__
 return record

def poster(record):
 try:
  overrides=json.loads((ROOT/'scripts/site_poster_overrides.json').read_text()) if (ROOT/'scripts/site_poster_overrides.json').exists() else {}
  override=overrides.get(record['id']);preferred=None
  if override:
   try:
    preferred=get(override['url']);record['posterOrigin']=override['url'];record['posterLanguage']='en'
   except Exception as error:print('English poster unavailable; retaining source image',record['id'],type(error).__name__,flush=True)
  local=record.get('localPoster')
  if preferred:b,kind=preferred
  elif local and pathlib.Path(local).is_file():b=pathlib.Path(local).read_bytes();kind='local'
  else:b,kind=get(record['posterOrigin'])
  if b.startswith(b'\xff\xd8\xff'):ext='jpg'
  elif b.startswith(b'\x89PNG\r\n\x1a\n'):ext='png'
  elif b[:4]==b'RIFF' and b[8:12]==b'WEBP':ext='webp'
  else:raise ValueError('Not a supported image')
  name=f'posters/{record["id"]}.{ext}';(OUT/name).write_bytes(b)
  record['posterAsset']='site-test/'+name;record['posterAcquisition']=kind
  return record
 except Exception as e:
  print('Poster omitted',record['id'],type(e).__name__,flush=True);return None

def run():
 parser=argparse.ArgumentParser();parser.add_argument('--pages',type=int,default=4);parser.add_argument('--enrich',type=int,default=100);args=parser.parse_args()
 if not 1<=args.pages<=5 or not 0<=args.enrich<=180:raise ValueError('Import bound exceeded')
 (OUT/'posters').mkdir(parents=True,exist_ok=True);records={}
 legacy=json.loads((OLD/'网站素材/提取作品信息.json').read_text())
 for r in legacy:
  if r.get('series')or re.search(r'第\d+集|期',r.get('status','')):continue
  pid=r['id'].removeprefix('site_');files=list((OLD/'VidBentoV2/app/src/main/res/drawable-nodpi').glob(r['id']+'.*'))
  if not files:continue
  records[pid]={'id':pid,'title':r['name'],'year':year(r['year']),'region':r['region'],'genre':r['genre'],'sourceUrl':r['sourceUrl'],'localPoster':str(files[0]),'posterOrigin':'','legacyOverview':r['overview']if'完整剧情简介尚未提供'not in r['overview']else''}
 print('Legacy movies:',len(records),flush=True)
 for n in range(1,args.pages+1):
  url='https://amj51.com/vodshow/1-----------.html'if n==1 else f'https://amj51.com/vodshow/1--------{n}---.html'
  try:cards(page(url),records);print('Category page',n,'total',len(records),flush=True)
  except Exception as e:print('Category omitted',n,type(e).__name__,flush=True)
  time.sleep(.5)
 # Real, ordinary search pages; bounded to three familiar film queries, no unrelated recommendations.
 for query in ['盗梦空间','星际穿越','肖申克的救赎']:
  try:cards(page('https://amj51.com/vodsearch/-------------.html?'+urllib.parse.urlencode({'wd':query})),records,query); print('Search snapshot',query,'total',len(records),flush=True)
  except Exception as e:print('Search omitted',query,type(e).__name__,flush=True)
  time.sleep(.5)
 values=list(records.values())[:180]
 with concurrent.futures.ThreadPoolExecutor(max_workers=2)as pool:
  for i,r in enumerate(pool.map(enrich,values[:args.enrich])):
   values[i]=r
   if i%20==0:print('Details:',i+1,flush=True)
 with concurrent.futures.ThreadPoolExecutor(max_workers=2)as pool:
  ready=[r for r in pool.map(poster,values)if r]
 final=[]
 labels={'导演':'Director','主演':'Cast','编剧':'Writer','上映':'Release date','片长':'Runtime','语言':'Language','别名':'Other titles'}
 for r in ready:
  facts=r.get('facts',{});parts=[f"Source: amj51.com · Test catalogue snapshot",f"Year: {r['year']if r['year']else'Unknown'}"]
  if r.get('region'):parts.append('Region: '+r['region'])
  if r.get('genre')and r['genre']!='Uncategorized':parts.append('Genre: '+r['genre'])
  for key,label in labels.items():
   if facts.get(key):parts.append(label+': '+facts[key][:700])
  if r.get('legacyOverview'):parts.extend(['',r['legacyOverview']])
  else:parts.extend(['','Plot summary not included in this test snapshot.'])
  final.append({'id':r['id'],'title':r['title'],'year':r['year'],'aliases':facts.get('别名',''),'overview':'\n'.join(parts),'posterAsset':r['posterAsset'],'sourceUrl':r['sourceUrl'],'posterOrigin':r.get('posterOrigin',''),'detailVerified':r.get('detailVerified',False),'posterLanguage':r.get('posterLanguage','unverified')})
 # Unify language-edition entries of the same title/year, preserving every searchable alias.
 grouped={}
 for r in final:
  title=r['title']
  if any(x in title for x in ['电影解说','影视解说','预告片']):continue
  for base,release in [('盗梦空间',2010),('星际穿越',2014),('肖申克的救赎',1994)]:
   if title.startswith(base)and r['year']==release and not any(x in title for x in ['中的科学','电影解说']):title=base;break
  title=re.sub(r'(?:原声版|国语版|普通话版|国语|原声|普通话|高清版|\d{4})+$','',title).strip()
  key=(title,r['year'])
  if key in grouped:
   grouped[key]['aliases']+=' / '+r['title']+' / '+r['aliases']
  else:
   r['aliases']=(r['aliases']+' / '+r['title']).strip(' /');r['title']=title;grouped[key]=r
 final=list(grouped.values())
 manifest={'schemaVersion' :1,'snapshotAt':datetime.datetime.now(datetime.timezone.utc).isoformat(),'purpose':'Debug-only local movie search and poster testing; not a live service or release licence','movies':final}
 staged=OUT/'catalog.next.json';staged.write_text(json.dumps(manifest,ensure_ascii=False,indent=2))
 from localize_site_catalog import localize
 localize(staged);staged.replace(OUT/'catalog.json')
 print('FINAL',len(final),'movies;',sum(r['detailVerified']for r in final),'enriched details',flush=True)
if __name__=='__main__':run()
