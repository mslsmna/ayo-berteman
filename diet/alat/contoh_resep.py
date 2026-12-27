# Isi resep contoh (build debug, kode UJICOBA) dengan judul dan bahan resep asli Rantang, supaya tangkapan layar
# memperlihatkan rincian resep. Bagian lain contoh (menu, belanja, berat) tetap isian acak.
import json, gzip, os, re, struct, sys
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
from cryptography.hazmat.primitives.kdf.pbkdf2 import PBKDF2HMAC
from cryptography.hazmat.primitives import hashes

asli_path, contoh_path, kunci_lama, keluar = sys.argv[1:5]
asli = json.load(open(asli_path)); c = json.load(open(contoh_path))
NAMA = set()
def walk(x):
    if isinstance(x, list):
        if len(x) >= 3 and isinstance(x[0], str) and isinstance(x[1], str) and isinstance(x[2], (int, float)): NAMA.add(x[0])
        for y in x: walk(y)
    elif isinstance(x, dict):
        for y in x.values(): walk(y)
walk(c['belanja'])

PETA = {'utama': ['Ayam Rica Oven', 'Ayam Suwir Sambal Tomat', 'Tuna Panggang Dabu-dabu', 'Tuna Pepes Kemangi Kukus', 'Cakalang Kuah Asam Pedas Maluku', 'Cakalang Bakar Colo-colo',
    'Ikan Karang Bakar Dabu-dabu Roa', 'Ikan Karang Kuah Kuning', 'Udang Tumis Cabai Jeruk Nipis', 'Udang Bakar Rica Lemon Cui', 'Sapi Cincang Balado Jamur', 'Sapi Cincang Rica Daun Jeruk',
    'Tahu Tempe Telur Bumbu Rica', 'Omelet Oven Tahu Jamur Pedas', 'Ayam Bakar Kecap Jahe', 'Udang Kuah Asam Kemangi', 'Udang Saus Tiram Bombay', 'Sapi Cincang Woku Kemangi', 'Bola Daging Sapi Tahu Oven'],
    'sambal': ['Sambal Rica Dasar (batch 2 minggu)', 'Sambal Tomat Rebus Tanpa Minyak', 'Bumbu Kuning Dasar (kuah kuning, ikan, ayam)'],
    'minuman': ['Es Kopi Protein', 'Es Teh Susu Kedelai', 'Overnight Oats Protein', 'Tonik Cuka Apel Jeruk Nipis', 'Puding Cokelat Susu Kedelai', 'Smoothie Pepaya Pisang Protein']}
KEL = {'Ayam': 'ayam', 'Tuna': 'tuna', 'Cakalang': 'cakalang', 'Ikan': 'ikan', 'Udang': 'udang', 'Sapi': 'sapi', 'Bola': 'sapi', 'Tahu': 'tahu', 'Omelet': 'telur'}
UTAMA = {'ayam': 'Ayam fillet dada beku', 'tuna': 'Tuna', 'cakalang': 'Cakalang', 'ikan': 'Ikan karang', 'udang': 'Udang beku', 'sapi': 'Daging sapi cincang', 'tahu': 'Tahu', 'telur': 'Telur'}
cari = {r['judul']: r for g in asli['resep'].values() for r in g}

def barang(b):
    x = b.lower()
    if x.startswith('+'): return []
    if x.startswith('cabai (rawit'): return [['Cabai rawit']]
    if x.startswith('bawang merah+putih'): return [['Bawang merah'], ['Bawang putih']]
    if x.startswith('bumbu (serai'): return [['Serai dan daun jeruk'], ['Kemangi']]
    if 'jahe' in x or 'kunyit' in x or 'lengkuas' in x: return [['Kunyit, jahe, lengkuas bubuk']]
    if x.startswith('air jeruk'): return [['Jeruk nipis']]
    if x.startswith('minyak'): return [['Minyak goreng']]
    for n in sorted(NAMA, key=len, reverse=True):
        if x.startswith(n.lower().split(',')[0].split(' (')[0]): return [[n]]
    w = x.split(' ')[0]
    hit = [n for n in NAMA if n.lower().split(' ')[0] == w]
    return [[hit[0]]] if hit else []

def letak(b, utama):
    x = b.lower()
    if x.startswith('+'): return 'b'
    if utama and x.startswith(utama.lower().split(' ')[0]): return 'p'
    if x.startswith(('jamur', 'bumbu (serai')): return 'p'
    if x.startswith(('kol', 'wortel', 'kangkung')): return 'v'
    return 's'

ganti = {}
for g, daftar in PETA.items():
    for i, judul in enumerate(daftar):
        lama = c['resep'][g][i]; baru = cari[judul]
        bahan = [b for b in baru['bahan'] if '{' not in b]
        o = dict(lama); o.update(judul=baru['judul'], porsi=str(baru['porsi']), waktu=baru.get('waktu', ''), bahan=bahan, langkah=baru['langkah'], mac=baru['mac'],
                                pasangan=baru.get('pasangan', ''), simpan=baru.get('simpan', ''))
        if 'catatan' in baru: o['catatan'] = baru['catatan']
        o['barang'] = [barang(b) for b in bahan]
        if g == 'utama':
            k = KEL[baru['judul'].split(' ')[0]]; u = UTAMA[k]
            o.update(kelompok=k, utama=[[u]] if k != 'tahu' else [['Tahu', 'Tempe']], tempat=''.join(letak(b, u) for b in bahan))
        ganti[lama['judul']] = re.sub(r'\s*\(.*\)$', '', baru['judul'])
        c['resep'][g][i] = o

def ubah(t):
    for a, b in ganti.items():
        t = t.replace(a, b).replace(a[0] + a[1:].lower(), b[0] + b[1:].lower())
    return t
def jalan(x):
    if isinstance(x, dict): return {k: (ubah(v) if k == 'judul' and isinstance(v, str) else jalan(v)) for k, v in x.items()}
    if isinstance(x, list): return [jalan(y) for y in x]
    return x
for k in ('minggu1', 'minggu2', 'cadangan'): c[k] = jalan(c[k])

data = open(kunci_lama, 'rb').read(); kepala = data[:7]; garam = data[7:23]
kunci = PBKDF2HMAC(hashes.SHA256(), 32, garam, 210000).derive(b'UJICOBA')
iv = os.urandom(12)
isi = AESGCM(kunci).encrypt(iv, gzip.compress(json.dumps(c, ensure_ascii=False).encode(), mtime=0), kepala)
open(keluar, 'wb').write(kepala + garam + iv + isi)
json.dump(c, open(keluar + '.json', 'w'), ensure_ascii=False)
print('versi', struct.unpack('>i', kepala[3:7])[0], 'resep diganti', len(ganti))
