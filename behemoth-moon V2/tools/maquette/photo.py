"""photo.py page.html sortie.png '[{"v":[yaw,pit,dist,[cx,cy,cz]],"nuit":0,"scene":0,"marche":[x,y,z,yaw,pit]}]' larg haut colonnes"""
import sys, json, asyncio, io
from PIL import Image
from playwright.sync_api import sync_playwright
def photo(page, sortie, prises, w=900, h=640, cols=2):
    with sync_playwright() as p:
        b = p.chromium.launch(args=['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist']); g = b.new_page(viewport=dict(width=w+316, height=h))
        err = []; g.on('pageerror', lambda e: err.append(str(e))); g.on('console', lambda m: err.append(m.text) if m.type == 'error' else None)
        g.goto('file://' + __import__('os').path.abspath(page)); g.wait_for_function('window.maquette', timeout=120000); ims = []; sc = 0
        for q in prises:
            g.evaluate('''async q=>{const m=window.maquette;if(q.bat!==undefined)await m.batiment(q.bat);if(q.scene!==undefined)await m.scene(q.scene);m.nuit=!!q.nuit;m.cacher(q.cacher||[]);m.coupe=q.coupe||999;if(q.marche){m.modeMarche(true);const k=q.marche;m.pl.p=k.slice(0,3);m.pl.yaw=k[3];m.pl.pit=k[4]||0}else m.vue(q.v)}''', q)
            g.wait_for_timeout(q.get('t', 900)); ims.append(Image.open(io.BytesIO(g.locator('#vue').screenshot())).convert('RGB'))
        b.close()
    cols = min(cols, len(ims)); W, H = ims[0].size; n = -(-len(ims)//cols); P = Image.new('RGB', (W*cols, H*n))
    for i, im in enumerate(ims): P.paste(im, (i%cols*W, i//cols*H))
    P.save(sortie, quality=88); print(sortie, P.size, 'erreurs :', [e for e in err if 'ERR_' not in e][:4])
if __name__ == '__main__': photo(sys.argv[1], sys.argv[2], json.loads(sys.argv[3]), *map(int, sys.argv[4:]))
