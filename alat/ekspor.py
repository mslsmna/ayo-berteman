"""Ambil isi cerita dan gambar dari versi web, simpan sebagai aset Android."""
import sys,json,io,os,subprocess
from playwright.sync_api import sync_playwright
from PIL import Image
WEB,APP=sys.argv[1],sys.argv[2];G=APP+'/ayo/src/main/assets/gambar/'
with sync_playwright() as p:
    b=p.chromium.launch(executable_path='/usr/bin/google-chrome');g=b.new_page(viewport={'width':1700,'height':1300})
    f=open(WEB+'/fonts.css').read();g.set_content('<style>'+f+'</style><style>*{margin:0}body{background:transparent;color:#000}#x{position:absolute;left:0;top:0}#x svg{display:block;width:100%;height:100%}</style><div id="x"></div>')
    for n in ('art.js','content.js'): g.add_script_tag(path=WEB+'/'+n)
    json.dump(g.evaluate('CONTENT'),open(APP+'/ayo/src/main/assets/isi.json','w'),ensure_ascii=False,separators=(',',':'))
    D=g.evaluate("""()=>{const o={},C=CONTENT,M=['','happy','sad','angry','scared'];
      const anak={...C.F,lia:C.HOST};for(const k in anak)for(const m of M){o['anak_'+k+(m?'_'+m:'')]=[ART.kid(anak[k],m),720,900]}
      for(const k in C.F)for(const m of ['happy','sad'])o['wajah_'+k+'_'+m]=[ART.wajah(C.F[k],m),540,540];
      for(const s of ['kelas','lapangan','taman','kantin'])o['tempat_'+s]=[ART.scene(s),1600,1200];
      C.WEEKS.forEach(w=>o['stiker_'+w.sticker[0]]=[ART.sticker(w.sticker[0]),600,600]);
      for(let i=0;i<2;i++){o['pulau_'+i]=[ART.pulau(i,false),720,510];o['pulau_'+i+'_tutup']=[ART.pulau(i,true),720,510]}
      for(const m of ['lib','feel','kind','build','draw','breath'])o['main_'+m]=[ART.main(m,C.F),600,400];
      for(const i of ['speak','back','star','check','mic','play','trash','lock','people','chat'])o['ic_'+i]=[ART.icon(i),144,144];
      o.logo=[ART.logo,540,360];return o}""")
    tot=0
    for n,(svg,w,h) in D.items():
        g.evaluate("([s,w,h])=>{const x=document.getElementById('x');x.style.width=w+'px';x.style.height=h+'px';x.innerHTML=s}",[svg,w,h])
        im=Image.open(io.BytesIO(g.screenshot(clip={'x':0,'y':0,'width':w,'height':h},omit_background=True)));im.save(G+n+'.webp',quality=92,method=5,**({'lossless':True} if n.startswith('ic_') else {}));tot+=os.path.getsize(G+n+'.webp')
    print(len(D),'gambar',tot//1024,'kB');b.close()
