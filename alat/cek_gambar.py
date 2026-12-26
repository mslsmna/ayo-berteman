"""Pastikan tiap gambar yang dipanggil aplikasi ada berkasnya."""
import json,re,sys,os
A=sys.argv[1]+'/ayo/src/main/';D=A+'assets/gambar/';I=json.load(open(A+'assets/isi.json'))
kode=''.join(open(A+'java/id/ayoberteman/'+f).read() for f in os.listdir(A+'java/id/ayoberteman'))
P={x for x in re.findall(r'(?:Lukisan|muat)\((?:ctx, )?"([a-z_0-9]+)"',kode)}|{'ic_'+x for x in re.findall(r'(?:Ikon\(|ikon = )"([a-z_0-9]+)"',kode)}
daftar=re.search(r'val permainan = listOf\((.*?)\)\n',kode).group(1);P|={'main_'+x for x in re.findall(r'"(\w+)" to "',daftar+re.search(r'val NAMA_MAIN = (.*)',kode).group(1))}
P|={'hewan_'+x[0] for x in I['HEWAN']}|{'makan_'+x[0] for x in I['MAKANAN']}|{'benda_'+x[0] for x in I['BENDA']}|{'lokasi_'+x for x in re.findall(r'Lokasi\("(\w+)"',kode)}
for f in I['F']: P|={f'anak_{f}_{r}' for r in ('happy','sad','angry','scared')}
kurang=sorted(x for x in P if not os.path.exists(D+x+'.webp'));print(len(P),'gambar dipakai,',len(kurang),'tidak ada',kurang);sys.exit(bool(kurang))
