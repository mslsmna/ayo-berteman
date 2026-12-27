# Rincian resep Rantang: takaran tiap bahan dipisah, langkah lengkap, langkah cicip.
# Hasilnya diet/src/main/assets/resep-rinci.json. Dicocokkan ke resep program lewat judul,
# dan tiap baris bahan lewat "a" (awal baris bahan asli), supaya letak dan bahan pengganti tetap jalan.
import json, sys

def B(n=None, j=None, c="", a=None):
    """n nama, j jumlah, c cara siapkan, a awalan baris asli. Tanpa n: baris asli dipakai apa adanya."""
    d = {}
    if n: d["t"] = f"{n} {j}" if j else n
    if c: d["c"] = c
    if a: d["a"] = [a] if isinstance(a, str) else a
    return d

BM = ["Bawang merah+putih", "Bawang merah"]   # baris gabungan lama, atau baris sendiri kalau sudah dipisah
BP = ["Bawang merah+putih", "Bawang putih"]
CM = ["Cabai (rawit+merah)", "Cabai merah"]
CR = ["Cabai (rawit+merah)", "Cabai rawit"]
SR = ["Bumbu (serai", "Serai"]
DJ = ["Bumbu (serai", "Daun jeruk"]
KM = ["Bumbu (serai", "Kemangi"]
JN = ["Air jeruk nipis", "Jeruk nipis"]

R = []
def resep(judul, bahan, langkah, waktu=None, mac=None, buang=None):
    d = {"judul": judul, "bahan": bahan, "langkah": langkah}
    if waktu: d["waktu"] = waktu
    if mac: d["mac"] = mac
    if buang: d["buang"] = buang
    R.append(d)

# ---------------- Sambal dan bumbu dasar ----------------
resep("Sambal Rica Dasar", [
    B("Cabai merah besar", "150 g (±15 buah)", "buang tangkainya", CM),
    B("Cabai rawit merah", "100 g (±50 buah)", "buang tangkainya", CR),
    B("Bawang merah", "100 g (±12 siung)", "kupas", BM),
    B("Bawang putih", "50 g (±10 siung)", "kupas", BP),
    B("Tomat", "1 buah (±100 g)", "potong 4", "Tomat"),
    B("Serai", "1 batang", "ambil bagian putihnya, iris tipis", SR),
    B("Daun jeruk", "6 lembar", "buang tulang daunnya", DJ),
    B("Jahe bubuk", "1 sdt (±2 g)", a="Jahe"),
    B("Terasi", "1 potong kecil (±5 g)", a="Terasi"),
    B("Garam", "1½ sdt (±8 g)", a="Garam"),
    B("Gula pasir", "1 sdt (±4 g)", "boleh diganti pemanis nol kalori"),
    B("Air jeruk nipis", "1 sdm (±1 buah)", a=JN),
    B("Minyak", "1 sdm (±15 g)", a="Minyak"),
], [
    "Bakar terasi di wajan kering api kecil, 1 menit tiap sisi, sampai harum dan agak kering. Angkat.",
    "Masukkan cabai merah, cabai rawit, bawang merah, bawang putih, tomat, serai, dan terasi bakar ke chopper. Haluskan sampai agak kasar seperti pasir basah. Kalau pisaunya macet, tambah 2 sdm air.",
    "Panaskan 1 sdm minyak di wajan anti lengket api sedang. Masukkan bumbu halus, daun jeruk, dan 1 sdt jahe bubuk. Aduk rata.",
    "Masak 20 sampai 25 menit dengan api sedang ke kecil, aduk tiap 1 sampai 2 menit biar bawahnya nggak gosong. Tutup separuh wajan kalau muncrat.",
    "Sambal matang kalau warnanya berubah dari merah terang jadi merah tua, airnya habis, minyak muncul di pinggir, dan bau bawang mentahnya hilang.",
    "Masukkan 1½ sdt garam dan 1 sdt gula, aduk 2 menit. Matikan api, lalu aduk 1 sdm air jeruk nipis.",
    "Cicipi seujung sendok. Rasanya harus pedas, gurih, dan agak asin, karena nanti dicampur ke lauk yang belum dibumbui. Kalau masih langu atau pahit, masak 5 menit lagi. Kalau hambar, tambah ½ sdt garam.",
    "Dinginkan sampai suhu ruang. Isi cetakan es batu, 1 kotak ±20 g (1 sdm munjung). Bekukan semalam, lalu pindahkan ke kantong klip berlabel.",
], waktu="45 menit")

resep("Sambal Tomat Rebus Tanpa Minyak", [
    B("Tomat merah matang", "300 g (±3 buah)", "biarkan utuh", "Tomat"),
    B("Cabai merah besar", "120 g (±12 buah)", "buang tangkainya", CM),
    B("Cabai rawit", "60 g (±30 buah)", "buang tangkainya", CR),
    B("Bawang merah", "70 g (±9 siung)", "kupas", BM),
    B("Bawang putih", "40 g (±8 siung)", "kupas", BP),
    B("Terasi", "1 potong kecil (±3 g)", a="Terasi"),
    B("Air jeruk nipis", "2 sdm (±2 buah)", a=JN),
    B("Garam", "1 sdt (±6 g)", a="Garam"),
    B("Gula pasir", "1 sdt (±4 g)", "boleh diganti pemanis nol kalori"),
], [
    "Bakar terasi di wajan kering api kecil 1 menit sampai harum. Angkat.",
    "Didihkan 500 ml air. Rebus tomat utuh, cabai, bawang merah, dan bawang putih 8 menit, sampai kulit tomat pecah dan bawangnya lunak. Tiriskan, sisakan 3 sdm air rebusannya.",
    "Blender kasar dengan terasi, 1 sdt garam, 1 sdt gula, dan 3 sdm air rebusan. Jangan terlalu halus, sambal tomat lebih enak kalau masih ada teksturnya.",
    "Tuang ke wajan, masak api sedang 8 sampai 10 menit sambil diaduk, sampai kental dan nggak berair. Tutup separuh wajan biar nggak muncrat.",
    "Matikan api, lalu aduk 2 sdm air jeruk nipis. Jeruk masuk paling akhir supaya segarnya tetap terasa.",
    "Cicipi. Rasanya harus asam segar, pedas, dan cukup asin. Kalau terlalu asam, tambah gula sejumput. Kalau hambar, tambah ¼ sdt garam. Kalau masih encer, masak 3 menit lagi.",
    "Dinginkan, isi cetakan es batu, 1 kotak ±25 g. Bekukan semalam, lalu pindahkan ke kantong klip berlabel.",
], waktu="30 menit")

resep("Bumbu Kuning Dasar", [
    B("Bawang merah", "110 g (±14 siung)", "kupas", BM),
    B("Bawang putih", "60 g (±12 siung)", "kupas", BP),
    B("Cabai merah besar", "50 g (±5 buah)", "buang tangkainya", CM),
    B("Cabai rawit", "30 g (±15 buah)", "buang tangkainya", CR),
    B("Kemiri", "2 butir", "sangrai dulu", "Kemiri"),
    B("Kunyit bubuk", "2 sdt (±6 g)", a="Kunyit"),
    B("Jahe bubuk", "1 sdt (±2 g)", a="Jahe"),
    B("Lengkuas bubuk", "½ sdt", a="Lengkuas"),
    B("Ketumbar bubuk", "½ sdt", a="Ketumbar"),
    B("Serai", "2 batang", "memarkan", SR),
    B("Daun jeruk", "4 lembar", "", DJ),
    B("Daun salam", "2 lembar", a="Daun salam"),
    B("Cengkeh", "2 butir", a="Cengkeh"),
    B("Garam", "1½ sdt (±8 g)", a="Garam"),
    B("Gula pasir", "1 sdt (±4 g)", "boleh diganti pemanis nol kalori"),
    B("Minyak", "1 sdm (±13 g)"),
], [
    "Sangrai kemiri di wajan kering api kecil 3 sampai 4 menit sampai kecokelatan. Kemiri yang nggak disangrai bikin bumbu getir.",
    "Blender bawang merah, bawang putih, cabai, dan kemiri dengan 100 ml air sampai halus.",
    "Panaskan 1 sdm minyak di wajan api sedang. Tumis bumbu halus 3 menit sambil diaduk.",
    "Masukkan 2 sdt kunyit, 1 sdt jahe, ½ sdt lengkuas, dan ½ sdt ketumbar bubuk. Aduk 2 menit. Bumbu bubuk perlu kena minyak panas supaya wanginya keluar dan nggak terasa seperti bedak.",
    "Masukkan serai memar, daun jeruk, daun salam, dan cengkeh. Masak api kecil 10 sampai 12 menit, aduk sesekali.",
    "Bumbu matang kalau airnya habis, warnanya kuning tua, minyaknya muncul di pinggir, dan bau langunya hilang.",
    "Masukkan 1½ sdt garam dan 1 sdt gula, aduk 1 menit, matikan api.",
    "Cicipi seujung sendok. Rasanya harus gurih, hangat, dan agak asin, karena nanti diencerkan jadi kuah. Kalau pahit kunyitnya kuat, masak 3 menit lagi. Kalau hambar, tambah ½ sdt garam.",
    "Ambil serai, daun salam, dan cengkehnya. Dinginkan, isi cetakan es batu per 30 g (2 sdm munjung). Resep kuah dan woku memakai 2 kotak, jadi 1 adonan cukup untuk 5 kali masak.",
], waktu="35 menit", mac=[34, 1, 4, 1], buang=["Daun kunyit", "Kemangi"])

# ---------------- Lauk ----------------
resep("Ayam Rica Oven", [
    B("Ayam fillet dada beku", "300 g", "cairkan semalam di kulkas bawah", "Ayam"),
    B("Sambal Rica Dasar", "3 kotak (±60 g)", "biarkan lembek 10 menit kalau masih beku", "Sambal Rica"),
    B("Bawang putih", "2 siung (±10 g)", "parut"),
    B("Air jeruk nipis", "1 sdm (±1 buah)", a=JN),
    B("Lemon cui", "1 buah", "peras", "Lemon cui"),
    B("Garam", "½ sdt (±3 g)"),
    B("Minyak", "1 sdt (±5 g)", a="Minyak"),
    B("Serai", "1 batang", "memarkan", SR),
    B("Daun jeruk", "3 lembar", "sobek", DJ),
    B("Kemangi", "1 genggam (±10 g)", "petik daunnya", KM),
    B("Daun salam", "2 lembar", a="Daun salam"),
    B("Daun bawang", "1 batang", "iris"),
], [
    "Keringkan ayam pakai tisu sampai benar-benar kering, biar bumbunya menempel dan permukaannya bisa kecokelatan.",
    "Iris ayam melintang setebal 2 cm, jadi ±10 potong.",
    "Di mangkuk, campur 3 kotak sambal rica, bawang putih parut, 1 sdm air jeruk nipis, perasan lemon cui, ½ sdt garam, 1 sdt minyak, serai memar, dan daun jeruk sobek. Aduk ayam sampai rata. Diamkan 15 menit, atau sampai 2 jam di kulkas.",
    "Panaskan oven 200°C selama 10 menit. Alasi loyang dengan kertas roti, taruh daun salam, lalu tata ayam satu lapis dan beri jarak. Ratakan sisa bumbu di mangkuk ke atas ayam.",
    "Panggang di rak tengah 15 menit. Balik ayam, lalu panggang 5 sampai 7 menit lagi di rak paling atas sampai pinggirnya kecokelatan dan bumbunya agak kering.",
    "Ayam matang kalau bagian tengah potongan paling tebal sudah putih, nggak merah muda, dan airnya bening. Diamkan 5 menit di loyang supaya airnya nggak keluar waktu dipotong.",
    "Cicipi satu potong. Rasanya harus pedas, gurih, dan segar asam. Kalau hambar, tabur garam seujung sendok teh dan peras lemon cui lagi. Kalau terlalu pedas, makan dengan timun.",
    "Aduk kemangi dan daun bawang ke ayam selagi panas. Bagi 2: satu buat makan malam, satu ke kotak bekal.",
], waktu="45 menit", mac=[215, 34, 2, 6])

resep("Ayam Suwir Sambal Tomat", [
    B("Ayam fillet dada beku", "300 g", "cairkan semalam di kulkas bawah", "Ayam"),
    B("Serai", "1 batang", "memarkan", SR),
    B("Daun jeruk", "3 lembar", "", DJ),
    B("Daun salam", "2 lembar", a="Daun salam"),
    B("Bawang putih", "2 siung (±10 g)", "geprek"),
    B("Garam", "¾ sdt (±4 g)", "½ sdt buat air rebusan, ¼ sdt waktu menumis"),
    B(c="biarkan lembek 10 menit kalau masih beku", a="Sambal Tomat"),
    B("Jamur kaleng, tiriskan", "80 g", "iris", "Jamur"),
    B("Kaldu jamur bubuk", "¼ sdt"),
    B("Daun bawang", "1 batang", "iris"),
    B("Nori", "1 lembar", "buat bungkus bekal", "Nori"),
], [
    "Didihkan 600 ml air dengan serai memar, daun jeruk, daun salam, bawang putih geprek, dan ½ sdt garam.",
    "Masukkan ayam, kecilkan api sampai airnya cuma bergetar pelan, jangan mendidih keras. Rebus 15 menit, matikan api, lalu diamkan ayam di air 5 menit. Cara ini bikin dada ayam tetap lembap.",
    "Angkat ayam, suwir kasar pakai 2 garpu. Sisihkan ½ gelas air rebusannya.",
    "Panaskan wajan anti lengket api sedang. Masukkan 2 kotak sambal tomat dan 3 sdm air rebusan, masak 1 menit sampai mendidih.",
    "Masukkan ayam suwir, jamur, ¼ sdt garam, dan ¼ sdt kaldu jamur. Aduk 4 sampai 5 menit sampai sambalnya meresap dan agak kering.",
    "Cicipi. Rasanya harus gurih, pedas, dan asam tomat. Kalau hambar atau terlalu kering, tambah 2 sdm air rebusan dan garam sejumput.",
    "Tabur daun bawang. Buat bekal, bungkus nasi dan ayam suwir pakai nori sebelum masuk kotak.",
], waktu="35 menit")

resep("Sapi Cincang Balado Jamur", [
    B("Daging sapi cincang", "300 g", "cairkan semalam di kulkas bawah", "Daging sapi"),
    B("Sambal Rica Dasar", "3 kotak (±60 g)", "biarkan lembek 10 menit kalau masih beku", "Sambal Rica"),
    B("Bawang bombay", "½ buah (±60 g)", "iris tipis", "Bawang bombay"),
    B("Jamur kaleng, tiriskan", "80 g", "iris tebal", "Jamur"),
    B("Kol", "100 g", "iris kasar", "Kol"),
    B("Saus tiram", "1 sdt (±6 g)", a="Saus tiram"),
    B("Garam", "½ sdt (±3 g)"),
    B("Air jeruk nipis", "1 sdt"),
    B("Daun bawang", "1 batang", "iris"),
], [
    "Panaskan wajan anti lengket tanpa minyak di api besar 2 menit sampai benar-benar panas.",
    "Masukkan daging, tekan rata pakai spatula, biarkan 3 menit tanpa diaduk sampai bagian bawahnya cokelat. Baru aduk dan hancurkan, masak 3 menit lagi. Bagian cokelat ini sumber gurihnya.",
    "Miringkan wajan, buang minyak yang keluar dari daging, sisakan ±1 sdt buat menumis.",
    "Kecilkan api ke sedang. Masukkan bombay iris, tumis 2 menit sampai layu dan bening.",
    "Masukkan 3 kotak sambal rica, ½ sdt garam, dan 1 sdt saus tiram. Aduk 2 sampai 3 menit sampai sambalnya wangi dan menempel di daging. Kalau mulai lengket, tambah 2 sdm air.",
    "Masukkan jamur dan kol, aduk 3 menit. Kol matang tapi masih agak renyah.",
    "Cicipi. Rasanya harus pedas, gurih, dan sedikit manis dari bombay. Kalau hambar, tambah garam sejumput. Kalau terlalu asin, tambah 1 sdt air jeruk nipis dan 2 sdm air.",
    "Matikan api, tabur daun bawang. Bagi 2 porsi: makan malam dan bekal besok.",
], waktu="25 menit", mac=[376, 28, 5, 26])

resep("Bola Daging Sapi Tahu Oven", [
    B("Daging sapi cincang", "300 g", "cairkan semalam di kulkas bawah", "Daging sapi"),
    B("Tahu", "150 g", "peras airnya", "Tahu"),
    B("Wortel", "100 g", "parut halus", "Wortel"),
    B("Telur", "1 butir (±55 g)", a="Telur"),
    B("Bawang putih", "2 siung (±10 g)", "cincang halus", BP),
    B("Bawang merah", "1 siung (±8 g)", "cincang halus", BM),
    B("Bawang bombay", "½ buah (±60 g)", "cincang halus", "Bawang bombay"),
    B("Garam", "¾ sdt (±4 g)"),
    B("Lada putih bubuk", "¼ sdt", a="Lada putih"),
    B("Pala bubuk", "sejumput", a="Pala"),
    B("Kaldu jamur bubuk", "¼ sdt"),
    B("Yogurt tawar", "2 sdm", "buat saus cocolan", "Yogurt"),
    B("Sambal Tomat", "1 kotak", "buat saus cocolan"),
], [
    "Panaskan oven 200°C. Peras tahu pakai tisu atau kain sampai airnya keluar, biar adonan nggak lembek.",
    "Hancurkan tahu pakai garpu atau chopper, campur wortel parut.",
    "Di mangkuk, campur daging, tahu, wortel, telur, bawang putih, bawang merah, bombay, ¾ sdt garam, ¼ sdt lada putih, sejumput pala, dan ¼ sdt kaldu jamur. Aduk pakai tangan 1 menit sampai lengket.",
    "Tes rasa dulu: panggang 1 sdt adonan di wajan 1 menit, cicipi. Kalau hambar, tambah ¼ sdt garam ke adonan.",
    "Basahi tangan, bentuk 12 bola seukuran bola pingpong. Tata di loyang beralas kertas roti, beri jarak.",
    "Panggang 18 sampai 20 menit, balik di menit ke-10. Matang kalau luarnya kecokelatan dan tengahnya nggak merah muda waktu dibelah.",
    "Saus cocolan: aduk 2 sdm yogurt dengan 1 kotak sambal tomat yang sudah cair. Cicipi, tambah garam sejumput kalau kurang.",
], waktu="40 menit")

resep("Tuna Panggang Dabu-dabu", [
    B("Tuna", "400 g", "potong 4 steak setebal 2 cm", "Tuna"),
    B("Air jeruk nipis", "4 sdt (±1½ buah)", "1 sdm buat lumuran, 1 sdt buat dabu-dabu", JN),
    B("Garam", "¾ sdt", "½ sdt buat ikan, ¼ sdt buat dabu-dabu"),
    B("Kunyit bubuk", "¼ sdt"),
    B("Bawang putih", "1 siung (±5 g)", "parut", BP),
    B("Bawang merah", "3 siung (±25 g)", "iris tipis", BM),
    B("Tomat", "1 buah (±100 g)", "buang bijinya, potong dadu kecil", "Tomat"),
    B("Cabai rawit", "15 buah (±30 g)", "iris", CR),
    B("Cabai merah besar", "1 buah (±10 g)", "iris", CM),
    B("Kemangi", "1 genggam kecil", "petik daunnya", KM),
    B("Lemon cui", "1 buah", "peras", "Lemon cui"),
    B("Gula pasir", "sejumput", "boleh diganti pemanis nol kalori"),
    B("Minyak", "1 sdt (±5 g)", a="Minyak"),
    B("Ikan roa suwir", "10 g", a="Ikan roa"),
], [
    "Keringkan tuna pakai tisu. Lumuri dengan 1 sdm air jeruk nipis, ½ sdt garam, ¼ sdt kunyit bubuk, dan bawang putih parut. Diamkan 10 menit, jangan lebih dari 20 menit biar dagingnya nggak lembek kena asam.",
    "Panaskan oven 220°C selama 10 menit. Tata tuna di loyang beralas kertas roti.",
    "Panggang di rak atas 8 sampai 10 menit. Tuna matang kalau dagingnya pucat sampai tengah dan gampang dipisah pakai garpu, tapi masih lembap. Lebih lama dari itu bikin tuna kering.",
    "Sambil menunggu, sangrai roa suwir di wajan kering api kecil 1 menit sampai harum. Angkat.",
    "Dabu-dabu: di mangkuk, campur tomat, bawang merah, cabai rawit, cabai merah, ¼ sdt garam, sejumput gula, 1 sdt air jeruk nipis, dan perasan lemon cui.",
    "Panaskan 1 sdt minyak sampai berasap tipis, siramkan ke dabu-dabu sampai mendesis. Aduk, lalu masukkan kemangi.",
    "Cicipi dabu-dabunya. Rasanya harus segar asam, pedas, dan asinnya pas. Kalau hambar, tambah garam sejumput. Kalau terlalu asam, tambah gula sejumput.",
    "Siram dabu-dabu ke tuna, tabur roa sangrai. Buat bekal, taruh dabu-dabu di wadah kecil terpisah.",
], waktu="30 menit")

resep("Cakalang Kuah Asam Pedas Maluku", [
    B("Cakalang", "400 g", "potong 4 sampai 6", "Cakalang"),
    B("Air jeruk nipis", "2 sdm (±2 buah)", "1 sdm buat lumuran, 1 sdm di akhir", JN),
    B("Garam", "1 sdt (±6 g)", "¼ sdt buat lumuran, ¾ sdt di kuah"),
    B("Bumbu Kuning Dasar", "2 kotak (±60 g)", "langsung dari beku", "Bumbu Kuning"),
    B("Bawang merah", "4 siung (±30 g)", "iris", BM),
    B("Bawang putih", "2 siung (±10 g)", "geprek", BP),
    B("Tomat", "1 buah (±100 g)", "potong 6", "Tomat"),
    B("Cabai rawit", "10 buah (±20 g)", "biarkan utuh", CR),
    B("Cabai merah besar", "2 buah (±20 g)", "iris miring", CM),
    B("Serai", "1 batang", "memarkan", SR),
    B("Daun jeruk", "3 lembar", "", DJ),
    B("Kemangi", "1 genggam", "petik daunnya", KM),
    B("Asam jawa", "1 sdt", "larutkan di 2 sdm air", "Asam jawa"),
    B("Daun salam", "2 lembar", a="Daun salam"),
    B("Cengkeh", "2 butir", a="Cengkeh"),
    B("Kaldu jamur bubuk", "¼ sdt", a="Kaldu jamur"),
], [
    "Lumuri cakalang dengan 1 sdm air jeruk nipis dan ¼ sdt garam, diamkan 10 menit, lalu bilas. Ini menghilangkan amis.",
    "Didihkan 500 ml air di panci. Masukkan 2 kotak bumbu kuning, bawang merah, bawang putih, serai, daun jeruk, daun salam, dan cengkeh. Rebus 5 menit di api sedang sampai kuahnya wangi.",
    "Masukkan ikan. Jangan diaduk dulu biar ikannya nggak hancur. Masak 8 menit dengan kuah bergolak pelan. Buang busa yang muncul.",
    "Masukkan air asam jawa, ¾ sdt garam, ¼ sdt kaldu jamur, tomat, cabai rawit utuh, dan cabai merah iris. Masak 2 menit.",
    "Ikan matang kalau dagingnya sudah pucat sampai tengah dan gampang lepas dari tulang. Matikan api, masukkan kemangi dan 1 sdm air jeruk nipis.",
    "Cicipi kuahnya. Rasanya harus asam segar, pedas, gurih, dan cukup asin. Kalau hambar, tambah ¼ sdt garam. Kalau kurang asam, peras jeruk nipis lagi. Mau lebih pedas, pecahkan 2 cabai rawit di kuah.",
    "Buat bekal, kuah dan ikan di wadah terpisah dari kentang.",
], waktu="30 menit", mac=[292, 52, 10, 4])

resep("Ikan Karang Kuah Kuning", [
    B("Ikan karang atau ikan dasar", "250 g", "bersihkan, potong 2 sampai 3", "Ikan karang"),
    B("Air jeruk nipis", "1 sdm (±1 buah)", "setengah buat lumuran, setengah di akhir", JN),
    B("Garam", "½ sdt (±3 g)"),
    B("Bumbu Kuning Dasar", "2 kotak (±60 g)", "langsung dari beku", "Bumbu Kuning"),
    B("Kemiri", "2 butir", "sangrai, ulek halus", "Kemiri"),
    B("Tomat", "½ buah (±50 g)", "potong 4", "Tomat"),
    B("Serai", "1 batang", "memarkan", SR),
    B("Daun jeruk", "2 lembar", "", DJ),
    B("Kemangi", "1 genggam kecil", "petik daunnya", KM),
    B("Daun salam", "2 lembar", a="Daun salam"),
    B("Cengkeh", "2 butir", a="Cengkeh"),
    B("Daun bawang dan seledri", "1 batang", "iris", "Daun bawang"),
], [
    "Lumuri ikan dengan setengah air jeruk nipis dan sejumput garam, diamkan 10 menit, lalu bilas.",
    "Sangrai kemiri di wajan kering 3 menit sampai kecokelatan. Ulek halus, larutkan dengan 2 sdm air. Kemiri bikin kuahnya sedikit kental dan gurih.",
    "Didihkan 300 ml air. Masukkan 2 kotak bumbu kuning, kemiri, serai, daun jeruk, daun salam, dan cengkeh. Rebus 5 menit sampai kuahnya wangi dan kuning rata.",
    "Masukkan ikan, masak api sedang 6 sampai 7 menit tanpa diaduk. Siram-siram kuah ke atas ikan pakai sendok.",
    "Masukkan tomat dan sisa garam (±¼ sdt), masak 1 menit. Ikan matang kalau dagingnya putih sampai tengah dan gampang lepas dari tulang.",
    "Matikan api. Masukkan kemangi, sisa air jeruk nipis, daun bawang, dan seledri.",
    "Cicipi. Kuahnya harus gurih, hangat kunyit, dan segar asam. Kalau hambar, tambah garam sejumput. Kalau terasa pahit, tambah perasan jeruk nipis dan sejumput gula.",
], waktu="25 menit", mac=[304, 52, 8, 6], buang=["Daun kunyit"])

resep("Udang Tumis Cabai Jeruk Nipis", [
    B("Udang beku", "200 g", "kupas kalau masih berkulit", "Udang"),
    B("Bawang putih", "2 siung (±10 g)", "cincang", BP),
    B("Bawang merah", "1 siung (±8 g)", "iris", BM),
    B("Bawang bombay", "½ buah (±50 g)", "iris", "Bawang bombay"),
    B("Cabai rawit", "8 buah (±15 g)", "iris", CR),
    B("Cabai merah besar", "1½ buah (±15 g)", "iris miring", CM),
    B("Minyak", "1 sdt (±5 g)", a="Minyak"),
    B("Saus tiram", "1 sdt (±6 g)", a="Saus tiram"),
    B("Air jeruk nipis", "1 sdm (±1 buah)", a=JN),
    B("Garam", "sejumput"),
    B("Teri kering sangrai", "10 g", "buat tumis kangkung", "Teri"),
], [
    "Rendam kantong udang di air dingin 20 menit sampai cair. Keringkan benar-benar pakai tisu. Udang yang basah jadi rebus, bukan tumis.",
    "Panaskan wajan api besar sampai berasap tipis. Masukkan 1 sdt minyak, tumis bawang putih, bawang merah, dan bombay 1 menit sampai harum dan bombay mulai layu.",
    "Masukkan cabai rawit dan cabai merah, aduk 30 detik.",
    "Masukkan udang, ratakan satu lapis. Masak 1½ menit tanpa diaduk, balik, lalu 1 menit lagi. Udang matang kalau sudah oranye dan melengkung seperti huruf C. Kalau sudah melengkung rapat seperti huruf O, artinya kematangan dan bakal alot.",
    "Matikan api, aduk 1 sdt saus tiram dan 1 sdm air jeruk nipis.",
    "Cicipi. Rasanya harus pedas, gurih asin dari saus tiram, dan segar asam. Kalau hambar, tambah garam sejumput. Kalau terlalu asin, tambah perasan jeruk.",
    "Angkat udang. Di wajan yang sama, tumis kangkung 1 menit, lalu tabur teri sangrai.",
], waktu="15 menit")

resep("Tahu Tempe Telur Bumbu Rica", [
    B("Tahu", "100 g", "potong dadu 2 cm", "Tahu"),
    B("Tempe", "75 g", "potong dadu 2 cm", "Tempe"),
    B("Telur", "1 butir (±55 g)", a="Telur"),
    B("Jamur kaleng, tiriskan", "50 g", "iris", "Jamur"),
    B(c="biarkan lembek 10 menit kalau masih beku", a="Sambal Rica"),
    B("Terasi", "1 potong kecil (±2 g)", "bakar sebentar, hancurkan", "Terasi"),
    B("Kecap asin", "½ sdt", a="Kecap asin"),
    B("Minyak", "1 sdt (±5 g)", "½ sdt buat tahu tempe, ½ sdt buat telur", "Minyak"),
    B("Garam", "sejumput"),
    B("Air jeruk nipis", "1 sdt"),
    B("Daun bawang", "1 batang", "iris"),
], [
    "Kukus tahu dan tempe 10 menit. Tempe yang dikukus jadi lebih lembut dan nggak pahit.",
    "Panaskan wajan anti lengket api sedang dengan ½ sdt minyak. Tata tahu dan tempe, biarkan 2 menit tiap sisi sampai kecokelatan. Angkat.",
    "Masukkan ½ sdt minyak lagi. Orak-arik telur dengan sejumput garam sampai setengah matang, masukkan jamur, aduk 1 menit. Angkat.",
    "Masukkan 1 kotak sambal rica, terasi, ½ sdt kecap asin, dan 2 sdm air ke wajan. Masak 1 menit sampai mendidih dan wangi.",
    "Kembalikan tahu, tempe, telur, dan jamur. Aduk 2 menit sampai bumbunya menempel.",
    "Cicipi. Rasanya harus pedas, gurih, dan ada wangi terasi. Kalau hambar, tambah ¼ sdt kecap asin. Matikan api, peras 1 sdt air jeruk nipis, tabur daun bawang.",
], waktu="25 menit")

resep("Omelet Oven Tahu Jamur Pedas", [
    B("Telur", "3 butir (±165 g)", a="Telur"),
    B("Tahu", "100 g", "hancurkan, peras airnya", "Tahu"),
    B("Jamur kaleng, tiriskan", "50 g", "iris", "Jamur"),
    B("Cabai rawit", "4 buah (±8 g)", "iris", CR),
    B("Cabai merah besar", "1 buah kecil (±7 g)", "iris", CM),
    B("Kemangi", "beberapa lembar", "sobek kasar", KM),
    B("Daun bawang dan seledri", "1 batang", "iris", "Daun bawang"),
    B("Garam", "½ sdt (±3 g)"),
    B("Lada putih bubuk", "¼ sdt"),
    B("Kaldu jamur bubuk", "sejumput"),
    B("Nori", "½ lembar", "gunting kecil", "Nori"),
], [
    "Panaskan oven 190°C. Peras tahu pakai tisu sampai airnya keluar, biar omeletnya nggak berair.",
    "Kocok telur dengan ½ sdt garam, ¼ sdt lada putih, dan sejumput kaldu jamur sampai rata dan sedikit berbusa.",
    "Aduk tahu, jamur, cabai, kemangi, daun bawang, dan seledri ke telur.",
    "Tuang ke loyang kecil (±15 cm) beralas kertas roti. Tabur nori di atasnya.",
    "Panggang 15 sampai 18 menit. Omelet matang kalau tengahnya padat dan nggak bergoyang waktu loyangnya digoyang, dan pinggirnya kecokelatan.",
    "Cicipi satu sudut. Rasanya harus gurih, pedas, dan wangi kemangi. Kalau hambar, makan dengan 1 kotak sambal tomat sebagai cocolan.",
], waktu="25 menit")

resep("Ayam Bakar Kecap Jahe", [
    B("Ayam fillet dada beku", "300 g", "belah melebar setebal 1,5 cm", "Ayam"),
    B("Kecap asin", "1 sdm (±15 g)", a="Kecap asin"),
    B("Jahe bubuk", "½ sdt (±1 g)", a="Jahe"),
    B("Bawang putih", "2 siung (±10 g)", "parut", BP),
    B("Bawang merah", "1 siung (±8 g)", "parut", BM),
    B("Air jeruk nipis", "1 sdm (±1 buah)", a=JN),
    B("Pemanis nol kalori", "sedikit", a="Pemanis"),
    B("Lada putih bubuk", "sejumput"),
    B("Minyak", "1 sdt (±5 g)", a="Minyak"),
    B("Daun bawang", "1 batang", "iris miring", "Daun bawang"),
    B(c="buat cocolan", a="Sambal Rica"),
], [
    "Belah dada ayam melebar (butterfly) setebal 1,5 cm, biar matangnya rata dan dagingnya tetap lembap.",
    "Marinasi 20 menit dengan 1 sdm kecap asin, ½ sdt jahe bubuk, bawang putih, bawang merah, 1 sdm air jeruk nipis, sejumput lada putih, dan sedikit pemanis. Kecap asin sudah asin, jadi nggak perlu garam.",
    "Panaskan wajan anti lengket sampai berasap tipis, oles 1 sdt minyak. Taruh ayam, jangan digeser 4 menit sampai bergaris cokelat. Balik, masak 3 sampai 4 menit lagi.",
    "Ayam matang kalau bagian paling tebal sudah putih dan airnya bening waktu ditusuk.",
    "Tuang sisa marinasi ke wajan, didihkan 1 menit sampai mengental, lalu oleskan ke ayam.",
    "Diamkan 5 menit, iris miring, tabur daun bawang.",
    "Cicipi. Rasanya harus gurih, hangat jahe, sedikit manis, dengan kulit luar yang agak karamel. Kalau kurang asin, oles ¼ sdt kecap asin. Sambal rica di samping buat pedasnya.",
], waktu="40 menit")

resep("Tuna Pepes Kemangi Kukus", [
    B("Tuna", "400 g", "potong 2 bagian", "Tuna"),
    B("Air jeruk nipis", "1 sdm (±1 buah)", a=JN),
    B("Garam", "½ sdt (±3 g)"),
    B("Bumbu Kuning Dasar", "2 kotak (±60 g)", "cairkan dulu 10 menit", "Bumbu Kuning"),
    B("Bawang merah", "3 siung (±25 g)", "iris", BM),
    B("Bawang putih", "1 siung (±5 g)", "iris tipis", BP),
    B("Tomat", "1 buah kecil (±80 g)", "potong dadu", "Tomat"),
    B("Cabai rawit", "10 buah (±20 g)", "biarkan utuh", CR),
    B("Serai", "1 batang", "memarkan", SR),
    B("Daun jeruk", "2 lembar", "", DJ),
    B("Kemangi", "2 genggam", "separuh buat bungkus, separuh di akhir", KM),
    B("Daun salam", "2 lembar", a="Daun salam"),
    B("Lemon cui", "½ buah", "peras", "Lemon cui"),
    B("Daun pisang", "2 lembar", "kalau nggak ada, pakai mangkuk tahan panas bertutup", "Daun pisang"),
], [
    "Lumuri tuna dengan 1 sdm air jeruk nipis dan ¼ sdt garam, diamkan 10 menit biar segar dan nggak amis.",
    "Di mangkuk, aduk 2 kotak bumbu kuning, bawang merah, bawang putih, tomat, cabai rawit utuh, ¼ sdt garam, daun salam, serai, daun jeruk, dan segenggam kemangi.",
    "Cicipi campuran bumbunya sebelum dibungkus. Rasanya harus sedikit lebih asin dan asam dari yang kamu mau, karena ikannya belum berbumbu. Kalau kurang, tambah garam sejumput.",
    "Tata tuna di daun pisang atau mangkuk, tutup rapat dengan bumbu. Lipat daun dan semat lidi, atau tutup mangkuknya.",
    "Kukus 15 menit dari air yang sudah mendidih. Tuna matang kalau dagingnya pucat sampai tengah.",
    "Buka, tambah kemangi segar dan perasan lemon cui. Kalau pakai daun pisang, panggang bungkusnya di wajan kering 2 menit biar wangi daunnya keluar.",
], waktu="40 menit", mac=[271, 49, 8, 4])

resep("Cakalang Bakar Colo-colo", [
    B("Cakalang", "400 g", "kerat miring 3 kali tiap sisi", "Cakalang"),
    B("Air jeruk nipis", "1½ sdm (±1½ buah)", "1 sdm buat lumuran, ½ sdm buat colo-colo", JN),
    B("Garam", "½ sdt (±3 g)"),
    B("Kunyit bubuk", "¼ sdt"),
    B("Bawang putih", "1 siung (±5 g)", "parut", BP),
    B("Bawang merah", "4 siung (±35 g)", "iris tipis", BM),
    B("Tomat", "1 buah (±100 g)", "potong dadu kecil", "Tomat"),
    B("Cabai rawit", "15 buah (±30 g)", "iris", CR),
    B("Kemangi", "1 genggam kecil", "petik daunnya"),
    B("Kecap asin", "2 sdt (±10 g)", a="Kecap asin"),
    B("Pemanis nol kalori", "sejumput", "pengganti kecap manis di colo-colo"),
    B("Minyak", "1 sdt (±5 g)", a="Minyak"),
    B("Lemon cui", "1 buah", "peras", "Lemon cui"),
], [
    "Kerat ikan miring 3 kali tiap sisi supaya bumbunya masuk dan matangnya rata.",
    "Lumuri dengan 1 sdm air jeruk nipis, ½ sdt garam, ¼ sdt kunyit bubuk, dan bawang putih parut. Diamkan 10 menit.",
    "Panggang di oven 220°C, rak paling atas, 12 sampai 15 menit. Atau pakai wajan anti lengket panas 4 menit tiap sisi. Cakalang matang kalau dagingnya nggak bening lagi dan pinggirnya agak gosong.",
    "Colo-colo: campur tomat, bawang merah, cabai rawit, kemangi, perasan lemon cui, ½ sdm air jeruk nipis, 2 sdt kecap asin, dan sejumput pemanis.",
    "Panaskan 1 sdt minyak sampai berasap tipis, siramkan ke colo-colo sampai mendesis, aduk.",
    "Cicipi colo-colonya. Rasanya harus asam segar, pedas, asin gurih, dan sedikit manis. Kalau terlalu asam, tambah tomat. Kalau hambar, tambah ½ sdt kecap asin.",
    "Siram colo-colo ke ikan selagi panas biar bumbunya meresap. Buat bekal, taruh colo-colo di wadah kecil terpisah.",
], waktu="35 menit")

resep("Sapi Cincang Rica Daun Jeruk", [
    B("Daging sapi cincang", "300 g", "cairkan semalam di kulkas bawah", "Daging sapi"),
    B("Sambal Rica Dasar", "3 kotak (±60 g)", "biarkan lembek 10 menit kalau masih beku", "Sambal Rica"),
    B("Daun jeruk", "4 lembar", "sobek", DJ),
    B("Serai", "1 batang", "memarkan", SR),
    B("Kemangi", "1 genggam", "petik daunnya", KM),
    B("Jamur kaleng, tiriskan", "80 g", "iris", "Jamur"),
    B("Kol", "100 g", "iris", "Kol"),
    B("Kaldu jamur bubuk", "¼ sdt", a="Kaldu jamur"),
    B("Garam", "½ sdt (±3 g)"),
    B("Air jeruk nipis", "1 sdt"),
], [
    "Panaskan wajan tanpa minyak sampai sangat panas. Ratakan daging cincang, biarkan 3 menit tanpa diaduk sampai bawahnya kecokelatan dan garing, baru diaduk. Kerak ini sumber rasa gurihnya.",
    "Buang minyak yang keluar dari daging, sisakan ±1 sdt.",
    "Masukkan 3 kotak sambal rica, ½ sdt garam, daun jeruk sobek, serai memar, dan ¼ sdt kaldu jamur. Tumis 2 menit sampai wangi.",
    "Masukkan jamur dan kol, masak 3 menit. Kol masih renyah.",
    "Cicipi. Rasanya harus pedas, gurih, dan wangi daun jeruk. Kalau hambar, tambah garam sejumput.",
    "Matikan api, masukkan kemangi dan 1 sdt air jeruk nipis.",
], waktu="20 menit", mac=[378, 28, 6, 26])

resep("Ikan Karang Bakar Dabu-dabu Roa", [
    B("Ikan karang atau ikan dasar", "250 g", "bersihkan, kerat tiap sisi", "Ikan karang"),
    B("Air jeruk nipis", "1 sdm (±1 buah)", "setengah buat lumuran, setengah buat dabu-dabu", JN),
    B("Garam", "½ sdt", "¼ sdt buat ikan, ¼ sdt buat dabu-dabu"),
    B("Bawang putih", "1 siung (±5 g)", "parut", BP),
    B("Bawang merah", "2 siung (±15 g)", "iris tipis", BM),
    B("Tomat", "½ buah (±60 g)", "potong dadu kecil", "Tomat"),
    B("Cabai rawit", "7 buah (±15 g)", "iris", CR),
    B("Kemangi", "1 genggam kecil", "petik daunnya"),
    B("Ikan roa suwir", "10 g", a="Ikan roa"),
    B("Gula pasir", "sejumput", "boleh diganti pemanis nol kalori"),
    B("Minyak", "½ sdt (±3 g)", a="Minyak"),
    B("Lemon cui", "½ buah", "peras", "Lemon cui"),
], [
    "Kerat ikan. Lumuri dengan setengah air jeruk nipis, ¼ sdt garam, dan bawang putih parut, diamkan 10 menit. Keringkan pakai tisu.",
    "Panggang di oven 220°C 12 sampai 15 menit, atau di wajan anti lengket panas sampai kulitnya garing. Ikan matang kalau dagingnya putih sampai tengah dan gampang lepas dari tulang.",
    "Sangrai roa suwir di wajan kering 1 menit sampai harum.",
    "Dabu-dabu: campur tomat, bawang merah, cabai rawit, kemangi, ¼ sdt garam, sejumput gula, sisa air jeruk nipis, dan perasan lemon cui.",
    "Panaskan ½ sdt minyak sampai berasap tipis, siramkan ke dabu-dabu, lalu campur roa.",
    "Cicipi dabu-dabunya. Rasanya harus berasap dari roa, asam, pedas, dan cukup asin. Kalau hambar, tambah garam sejumput.",
    "Siram dabu-dabu ke ikan yang masih panas.",
], waktu="30 menit")

resep("Udang Kuah Asam Kemangi", [
    B("Udang beku", "200 g", "kupas, simpan kulit dan kepalanya", "Udang"),
    B("Bawang merah", "2 siung (±15 g)", "iris", BM),
    B("Bawang putih", "1 siung (±5 g)", "geprek", BP),
    B("Tomat", "1 buah kecil (±80 g)", "potong 6", "Tomat"),
    B("Cabai rawit", "7 buah (±15 g)", "biarkan utuh", CR),
    B("Serai", "1 batang", "memarkan", SR),
    B("Daun jeruk", "2 lembar", "", DJ),
    B("Kemangi", "1 genggam", "petik daunnya", KM),
    B("Daun salam", "2 lembar", a="Daun salam"),
    B("Asam jawa", "1 sdt", "larutkan di 2 sdm air", "Asam jawa"),
    B("Air jeruk nipis", "1 sdm (±1 buah)", a=JN),
    B("Garam", "¾ sdt (±4 g)"),
    B("Kaldu jamur bubuk", "sejumput", "kalau udangnya sudah dikupas"),
], [
    "Kaldu: rebus kulit dan kepala udang di 500 ml air 10 menit sampai tinggal ±400 ml, lalu saring. Kalau udangnya sudah dikupas dari sananya, pakai 400 ml air dan sejumput kaldu jamur.",
    "Didihkan kaldu dengan bawang merah, bawang putih, serai, daun jeruk, daun salam, dan tomat. Rebus 3 menit.",
    "Masukkan air asam jawa dan ¾ sdt garam.",
    "Masukkan udang, masak 2 menit saja, sampai berubah oranye. Lebih lama bikin alot.",
    "Matikan api, tambah kemangi, cabai rawit, dan 1 sdm air jeruk nipis.",
    "Cicipi. Kuahnya harus asam segar, pedas, dan gurih udang. Kalau hambar, tambah garam sejumput. Kalau terlalu asam, tambah 3 sdm air panas.",
], waktu="25 menit")

resep("Udang Bakar Rica Lemon Cui", [
    B("Udang beku", "200 g", "kupas kalau masih berkulit, keringkan", "Udang"),
    B("Sambal Rica Dasar", "2 kotak (±40 g)", "biarkan lembek 10 menit kalau masih beku", "Sambal Rica"),
    B("Lemon cui", "1 buah", "peras, setengah buat marinasi", "Lemon cui"),
    B("Air jeruk nipis", "1 sdm (±1 buah)", a=JN),
    B("Garam", "¼ sdt"),
    B("Minyak", "1 sdt (±5 g)", a="Minyak"),
    B("Bawang putih", "2 siung (±10 g)", "cincang", BP),
    B("Bawang merah", "1 siung kecil (±5 g)", "iris", BM),
    B("Cabai rawit", "10 buah (±20 g)", "iris", CR),
    B("Daun bawang", "1 batang", "iris", "Daun bawang"),
], [
    "Keringkan udang pakai tisu. Lumuri dengan 2 kotak sambal rica, setengah perasan lemon cui, ¼ sdt garam, dan ½ sdt minyak. Diamkan 10 menit.",
    "Panaskan wajan anti lengket sampai sangat panas. Tata udang satu lapis.",
    "Bakar 1 sampai 1½ menit tiap sisi sampai ada bagian yang gosong tipis. Udang matang kalau sudah oranye dan melengkung seperti huruf C. Angkat.",
    "Kecilkan api. Masukkan ½ sdt minyak, tumis bawang putih, bawang merah, dan cabai rawit 30 detik sampai harum. Kembalikan udang, aduk cepat.",
    "Matikan api, peras sisa lemon cui dan 1 sdm air jeruk nipis, tabur daun bawang.",
    "Cicipi. Rasanya harus pedas, berasap, dan asam segar. Kalau hambar, tabur garam sejumput.",
], waktu="20 menit", mac=[253, 41, 7, 7])

resep("Udang Saus Tiram Bombay", [
    B("Udang beku", "200 g", "kupas kalau masih berkulit, keringkan", "Udang"),
    B("Bawang bombay", "½ buah kecil (±50 g)", "iris", "Bawang bombay"),
    B("Bawang putih", "2 siung (±10 g)", "cincang", BP),
    B("Cabai rawit", "5 buah (±10 g)", "iris", CR),
    B("Saus tiram", "1½ sdt (±10 g)", a="Saus tiram"),
    B("Lada putih bubuk", "sejumput"),
    B("Minyak", "1 sdt (±5 g)", a="Minyak"),
    B("Daun bawang", "1 batang", "iris", "Daun bawang"),
], [
    "Keringkan udang pakai tisu. Panaskan wajan sampai sangat panas, masukkan ½ sdt minyak, lalu udang satu lapis. Masak 1 menit tiap sisi, angkat. Udang belum perlu matang penuh di sini.",
    "Di wajan yang sama, masukkan ½ sdt minyak lagi. Tumis bawang putih dan bombay 2 menit sampai layu dan manis.",
    "Masukkan 1½ sdt saus tiram, cabai rawit, sejumput lada putih, dan 2 sdm air. Aduk sampai mengilap.",
    "Kembalikan udang ke wajan, aduk 30 detik sampai udang oranye dan melengkung seperti huruf C. Tabur daun bawang.",
    "Cicipi. Rasanya harus gurih manis dari saus tiram dan bombay, dengan pedas rawit. Kalau terlalu asin, tambah 1 sdm air. Kalau hambar, tambah ½ sdt saus tiram.",
], waktu="15 menit")

resep("Sapi Cincang Woku Kemangi", [
    B("Daging sapi cincang", "300 g", "cairkan semalam di kulkas bawah", "Daging sapi"),
    B("Bumbu Kuning Dasar", "2 kotak (±60 g)", "cairkan dulu 10 menit", "Bumbu Kuning"),
    B("Serai", "2 batang", "memarkan", SR),
    B("Daun jeruk", "5 lembar", "sobek", DJ),
    B("Kemangi", "2 genggam", "petik daunnya", KM),
    B("Tomat", "½ buah (±60 g)", "potong 4", "Tomat"),
    B("Jamur kaleng, tiriskan", "80 g", "iris", "Jamur"),
    B("Kol", "100 g", "iris", "Kol"),
    B("Daun bawang", "2 batang", "iris", "Daun bawang"),
    B("Garam", "½ sdt (±3 g)"),
    B("Kaldu jamur bubuk", "¼ sdt"),
    B("Air jeruk nipis", "1 sdt"),
], [
    "Sangrai daging cincang di wajan panas tanpa minyak. Ratakan, biarkan 3 menit sampai bawahnya kecokelatan, baru diaduk. Buang minyak yang keluar.",
    "Masukkan 2 kotak bumbu kuning, serai memar, dan daun jeruk sobek. Tumis 2 menit sampai wangi. Serai dan daun jeruknya dibuat lebih banyak sebagai pengganti daun kunyit.",
    "Tambah tomat, 50 ml air, ½ sdt garam, dan ¼ sdt kaldu jamur. Masak 3 menit.",
    "Masukkan jamur dan kol, masak 3 menit.",
    "Cicipi. Rasanya harus gurih, pedas, dan wangi daun. Kalau hambar, tambah garam sejumput. Kalau terasa berat, tambah 1 sdt air jeruk nipis.",
    "Matikan api, masukkan kemangi dan daun bawang. Aduk sampai layu.",
], waktu="25 menit", mac=[402, 30, 8, 28], buang=["Daun kunyit"])

# ---------------- Minuman dan sarapan ----------------
resep("Es Kopi Protein", [
    B("Kopi seduh", "150 ml", "1 sdm kopi bubuk dan 150 ml air panas", "Kopi"),
    B("Whey Pro Ripped", "1 sendok takar (±30 g)", a="Whey"),
    B("Susu low-fat", "100 ml", a="Susu"),
    B("Kakao bubuk murni", "1 sdt", a="Kakao"),
    B("Kayu manis bubuk", "sejumput", a="Kayu manis"),
    B("Es batu", "5 buah"),
], [
    "Seduh 1 sdm kopi bubuk dengan 150 ml air panas, diamkan 4 menit, saring. Dinginkan 5 menit. Whey yang kena kopi panas jadi menggumpal.",
    "Di botol shaker atau toples, kocok whey, susu, kakao, dan kayu manis sampai nggak ada gumpalan.",
    "Isi gelas dengan es batu, tuang campuran whey, lalu tuang kopi di atasnya.",
    "Cicipi. Rasanya harus seperti mocha dingin, pahitnya lembut. Kalau terlalu pahit, tambah 2 sdm susu. Kalau kurang manis, tambah pemanis nol kalori sedikit.",
])

resep("Es Teh Susu Kedelai", [
    B("Teh celup", "2 kantong", a="Teh"),
    B("Air panas", "150 ml"),
    B("Susu kedelai tawar", "150 ml", a="Susu kedelai"),
    B(c="simpulkan. Kalau nggak ada, pakai kayu manis sejumput", a=["Daun pandan", "{pandan}"]),
    B("Pemanis nol kalori", "sedikit", a="Pemanis"),
    B("Es batu", "1 gelas penuh"),
], [
    "Seduh 2 kantong teh dan daun pandan dengan 150 ml air panas, diamkan 5 menit. Angkat kantong teh tanpa diperas, biar nggak sepat.",
    "Aduk pemanis selagi teh masih hangat.",
    "Isi gelas penuh es, tuang teh, lalu tambah 150 ml susu kedelai.",
    "Cicipi. Rasanya harus teh yang kuat dengan rasa susu kacang yang lembut. Kalau terlalu encer, pakai 3 kantong teh lain kali.",
])

resep("Overnight Oats Protein", [
    B("Oat kemasan", "40 g (±4 sdm)", a="Oat"),
    B("Whey Pro Ripped", "1 sendok takar (±30 g)", a="Whey"),
    B("Chia seed", "1 sdm (±10 g)", a="Chia"),
    B("Susu low-fat", "150 ml", a="Susu"),
    B("Pisang", "½ buah (±50 g)", "iris atau lumatkan", "Pisang"),
    B("Kakao bubuk murni", "1 sdt", a="Kakao"),
    B("Kayu manis bubuk", "sejumput", a="Kayu manis"),
    B("Kacang tanah sangrai", "10 g (±1 sdm)", "taburan pagi", "Kacang"),
], [
    "Malam hari: di wadah bertutup, kocok whey, kakao, kayu manis, dan susu dulu sampai licin. Whey yang dicampur ke oat kering suka menggumpal.",
    "Masukkan oat, chia seed, dan pisang, aduk rata sampai chia-nya nggak menggumpal.",
    "Tutup, simpan di kulkas minimal 6 jam.",
    "Pagi: aduk sekali. Teksturnya harus kental lembut seperti puding. Kalau terlalu padat, tambah 2 sdm susu atau air.",
    "Cicipi. Rasanya harus manis pisang dan cokelat. Kalau kurang manis, tambah pemanis nol kalori sedikit. Tabur kacang tanah sebelum dimakan biar tetap renyah.",
])

resep("Tonik Cuka Apel Jeruk Nipis", [
    B("Cuka apel", "1 sdm (15 ml)", a="Cuka apel"),
    B("Air jeruk nipis", "2 sdt (10 ml)", a=JN),
    B("Air es", "250 ml"),
    B("Daun kemangi", "3 lembar"),
], [
    "Isi gelas dengan minimal 250 ml air es.",
    "Tambah 1 sdm cuka apel dan 2 sdt air jeruk nipis, aduk. Remas 3 lembar kemangi di tangan, lalu masukkan.",
    "Cicipi. Rasanya harus asam segar, nggak menyengat. Kalau terlalu tajam, tambah air es. Minum pakai sedotan, saat atau setelah makan.",
])

resep("Puding Cokelat Susu Kedelai", [
    B("Agar-agar bubuk tawar", "1 bungkus (±7 g)", a="Agar"),
    B("Susu kedelai tawar", "500 ml", a="Susu kedelai"),
    B("Kakao bubuk murni", "2 sdm (±10 g)", a="Kakao"),
    B(c="simpulkan. Kalau nggak ada, pakai kayu manis sejumput", a=["Daun pandan", "{pandan}"]),
    B("Pemanis nol kalori", "secukupnya"),
], [
    "Di panci, aduk kakao dengan 3 sdm susu kedelai dulu sampai jadi pasta licin. Cara ini bikin kakaonya nggak menggumpal.",
    "Masukkan sisa susu kedelai dan agar-agar, aduk rata selagi masih dingin. Masukkan daun pandan.",
    "Masak api kecil sambil terus diaduk sampai mendidih, lalu biarkan mendidih 1 menit. Ambil daun pandannya.",
    "Matikan api, aduk pemanis. Cicipi sekarang, karena manisnya susah diubah setelah puding jadi. Rasanya harus cokelat pekat dengan manis yang lembut.",
    "Tuang ke 4 wadah. Dinginkan di suhu ruang 20 menit, lalu masuk kulkas minimal 1 jam sampai set.",
])

resep("Smoothie Pepaya Pisang Protein", [
    B("Pepaya", "150 g", "potong dadu", "Pepaya"),
    B("Pisang", "½ buah (±50 g)", a="Pisang"),
    B("Whey Pro Ripped", "1 sendok takar (±30 g)", a="Whey"),
    B("Susu low-fat", "100 ml", a="Susu"),
    B("Kayu manis bubuk", "sejumput", a="Kayu manis"),
    B("Es batu", "5 buah"),
], [
    "Masukkan susu dulu ke blender, lalu pepaya, pisang, whey, kayu manis, dan es batu. Cairan di bawah bikin pisaunya nggak macet.",
    "Blender 40 detik sampai halus dan berbusa.",
    "Cicipi. Rasanya harus manis buah dan dingin. Kalau terlalu kental, tambah 3 sdm air. Kalau kurang segar, peras jeruk nipis sedikit.",
])

out = json.dumps(R, ensure_ascii=False, indent=1)
open(sys.argv[1] if len(sys.argv) > 1 else "diet/src/main/assets/resep-rinci.json", "w").write(out + "\n")
print(len(R), "resep")
