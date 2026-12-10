"""English display localisation for the test snapshot; retain all source text/identity.
The glossary includes working translations, not independently verified official titles.
"""
import json,pathlib,re
ROOT=pathlib.Path(__file__).resolve().parents[1]
COUNTRIES={'中国':'China','中国大陆':'China','内地':'China','大陆':'China','中国香港':'Hong Kong','台湾':'Taiwan','其他':'Other','欧美':'Europe / North America','加拿大':'Canada','印度':'India','德国':'Germany','日本':'Japan','智利':'Chile','法国':'France','波兰':'Poland','意大利':'Italy','澳大利亚':'Australia','美国':'United States','英国':'United Kingdom','西班牙':'Spain','韩国':'South Korea','塞浦路':'Cyprus'}
GENRES={'剧情':'Drama','喜剧':'Comedy','爱情':'Romance','动作':'Action','科幻':'Science fiction','悬疑':'Mystery','惊悚':'Thriller','恐怖':'Horror','战争':'War','历史':'History','动画':'Animation','奇幻':'Fantasy','冒险':'Adventure','犯罪':'Crime','纪录':'Documentary','家庭':'Family','儿童':'Family','传记':'Biography','歌舞':'Musical','西部':'Western','运动':'Sport','灾难':'Disaster'}
SYNOPSES={
'822535':'An artificial companion named Klara joins a family to support Josie, a teenager living with a mysterious illness. As she helps them through difficult times, Klara learns about human love.',
'539233':'A thief who enters other people\'s dreams is offered a chance to return home if he can plant an idea in someone\'s mind.',
'556462':'A team of explorers travels beyond our solar system in search of a future for humanity.',
'573284':'Two imprisoned men form a lasting friendship while holding on to hope and the possibility of freedom.'}

def localize(path=ROOT/'app/src/debug/assets/site-test/catalog.json'):
 data=json.loads(path.read_text());glossary=json.loads((ROOT/'scripts/site_english_titles.json').read_text())
 for r in data['movies']:
  source_title=r.get('sourceTitle',r['title']);source_overview=r.get('sourceOverview',r['overview'])
  r['sourceTitle']=source_title;r['sourceOverview']=source_overview
  r['title']=glossary[r['id']];r['englishTitleStatus']='verified_against_poster_title' if r.get('posterLanguage')=='en' else 'display_translation_pending_verification'
  aliases=[source_title,*re.split(r' / |\n',r.get('aliases','')),r['title']]
  if r['id']=='548317':aliases+=['Even If This Love Disappears Tonight']
  r['aliases']=' / '.join(dict.fromkeys(x.strip()for x in aliases if x.strip()))
  lines=['Source: amj51.com · Local test catalogue',f"Year: {r['year']if r['year']else'Unknown'}"]
  region=re.search(r'^Region: (.*)$',source_overview,re.M)
  if region:
   parts=re.split(r'\s*[/,]\s*',region[1]);translated=[COUNTRIES.get(v,v)for v in parts]
   # Omit unverified/untranslated fields from the English display; keep the source text above.
   if not any(re.search('[\u3400-\u9fff]',v)for v in translated):lines.append('Region: '+' / '.join(translated))
  genre=re.search(r'^Genre: (.*)$',source_overview,re.M)
  if genre:
   tags=[en for zh,en in GENRES.items()if zh in genre[1]]
   if tags:lines.append('Genre: '+' / '.join(dict.fromkeys(tags)))
  for key in ['Release date','Runtime']:
   fact=re.search(r'^'+key+r': (.*)$',source_overview,re.M)
   if fact:
    value=fact[1].replace('分钟',' minutes')
    if not re.search('[\u3400-\u9fff]',value):lines.append(key+': '+value)
  lines.extend(['',SYNOPSES.get(r['id'],'An English synopsis is not available in this test catalogue.')]);r['overview']='\n'.join(lines)
 data['displayLanguage']='en';path.write_text(json.dumps(data,ensure_ascii=False,indent=2));return data
if __name__=='__main__':print('Localised',len(localize()['movies']),'movies; original source data retained')
