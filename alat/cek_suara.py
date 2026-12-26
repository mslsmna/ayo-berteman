"""Pastikan tiap kalimat yang diucapkan aplikasi punya rekaman."""
import json,re,sys,os
A=sys.argv[1]+'/ayo/src/main/';ada=set(x['t'] for v in json.load(open(sys.argv[2])).values() for x in v) if len(sys.argv)>2 else None
def kunci(t):
    h=5381
    for c in t.encode('utf-16-le')[::2] and [int.from_bytes(t.encode('utf-16-le')[i:i+2],'little') for i in range(0,len(t.encode('utf-16-le')),2)]: h=((h*33)^c)&0xffffffff
    s='';
    while True:
        h,r=divmod(h,36);s='0123456789abcdefghijklmnopqrstuvwxyz'[r]+s
        if not h: return 'r'+s
I=json.load(open(A+'assets/isi.json'));P=set();F={k:v['name'] for k,v in I['F'].items()}
for c in I['STORIES'].values():
    P|={('Misi di rumah: ' if 'tebak-tebakan ini' in c['mission'] else 'Misi di sekolah: ')+c['mission'],c['mission']}
    for a in c['steps']: P|={a['narr'],a['line'],a['q']}|{x for o in a['opts'] for x in (o[0],o[2])}
for i,w in enumerate(I['WEEKS']):
    P|={k[0] for k in w['kind']}|{' '.join(b) for b in w['build']}|{x for r in w['role'] for x in r}|{w['weekMission'],'Misi di sekolah: '+w['weekMission'],f"Minggu {i+1}. Minggu ini kita belajar: {w['skill']}.",f"Minggu ini selesai! Kamu dapat stiker {w['sticker'][1]}, dan {F[w['f']]} jadi temanmu."}
P|={x[1] for x in I.get('TAMU',[])}|set(I.get('UCAPAN',{}).values())|{x for i,g in enumerate(I.get('TANGGA',[])) for t in g for x in (t,('Misi di rumah: ' if i==0 else 'Misi di sekolah: ')+t)}|{x for _,n,_ in I.get('MAKANAN',[]) for x in (n+'.',f'Aku suka {n[0].lower()+n[1:]}!')}
P|={t for i,n,_ in I.get('MAKANAN',[]) if i!='cabai' for x in [n[0].lower()+n[1:]] for t in (f'Aku mau {x}.',f'Sama {x}, ya.',f'Permisi, beli {x} satu, ya.')}
for n in F.values(): P|={f'Gimana perasaan {n}?'}|{f'Betul! {n} lagi {m}.' for m in ('senang','sedih','marah','takut')}
kode=''.join(open(A+'java/id/ayoberteman/'+f).read() for f in os.listdir(A+'java/id/ayoberteman'))
for m in re.finditer(r'(?:s\.ucap|UcapSaatMuncul)\(',kode):
    for t in re.findall(r'"((?:[^"\\]|\\.)*)"',kode[m.end():kode.index('\n',m.end())]):
        if '$' not in t and re.search(r'[.!?]$|^Tarik|^Buang',t): P.add(t.replace('\\"','"'))
P={t for t in P if re.search(r'\w',t)}
kurang=[t for t in P if (t not in ada if ada else not os.path.exists(A+'assets/suara/'+kunci(t)+'.mp3'))]
print(len(P),'kalimat dipakai,',len(kurang),'tanpa rekaman');[print('  ',t) for t in kurang];sys.exit(bool(kurang))
