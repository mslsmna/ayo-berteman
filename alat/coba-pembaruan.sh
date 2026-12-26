P=$1; versi() { adb shell dumpsys package "$P" | grep -m1 -o 'versionCode=[0-9]*' | cut -d= -f2; }
LAMA=$(head -1 nomor.txt); BARU=$(tail -1 nomor.txt)
adb install lama.apk
# Izin yang di perangkat asli diberikan orang tua sekali saja.
adb shell appops set "$P" REQUEST_INSTALL_PACKAGES allow
echo "Terpasang: $(versi), terbaru di GitHub: $BARU"; test "$(versi)" = "$LAMA" || exit 1
adb shell monkey -p "$P" -c android.intent.category.LAUNCHER 1 >/dev/null
sleep 40; echo "Selagi aplikasi dibuka: $(versi)"; test "$(versi)" = "$LAMA" || { echo "GAGAL: memasang saat aplikasi dipakai"; exit 1; }
adb shell input keyevent HOME
for i in $(seq 1 24); do sleep 5; V=$(versi); [ "$V" = "$BARU" ] && { echo "BERHASIL: versi $LAMA menjadi $V sendiri, tanpa disentuh"; exit 0; }; done
echo "GAGAL: masih versi $(versi)"; adb logcat -d | grep -i -E "PackageInstaller|$P" | tail -40; exit 1
