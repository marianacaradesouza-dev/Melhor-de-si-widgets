# Só confere que a Wikipédia responde com uma miniatura pros autores (não baixa imagem)
import json, urllib.request, urllib.parse
for n in ['Sêneca','Marco Aurélio','Siddhartha Gautama','Confúcio','Quinto Horácio Flaco','Maya Angelou']:
    u='https://pt.wikipedia.org/w/api.php?action=query&format=json&prop=pageimages&piprop=thumbnail&pithumbsize=600&redirects=1&titles='+urllib.parse.quote(n)
    try:
        r=json.load(urllib.request.urlopen(urllib.request.Request(u,headers={'User-Agent':'MelhorDeSiWidgets/1.0 (https://github.com/marianacaradesouza-dev)'}),timeout=30))
        print('wiki', n, 'thumbnail' in list(r['query']['pages'].values())[0])
    except Exception as e: print('wiki', n, e)
