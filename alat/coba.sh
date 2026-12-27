# Dipanggil di emulator oleh .github/workflows/coba-*.yml. Argumen: modul, nama paket
M=$1; P=$2
mkdir -p potret
adb shell settings put global hide_error_dialogs 1
adb shell settings put system font_scale "${HURUF:-1.0}"   # huruf HP yang diperbesar
adb install -r "$M/build/outputs/apk/debug/$M-debug.apk"
adb install -r "$M/build/outputs/apk/androidTest/debug/$M-debug-androidTest.apk"
# Ayo Berteman memakai mikrofon untuk hewan yang mendengar. Diizinkan dulu supaya pertanyaan izinnya tidak menghalangi uji.
adb shell pm grant "$P" android.permission.RECORD_AUDIO 2>/dev/null || true
adb logcat -c
timeout 2100 adb shell am instrument -w "$P.test/androidx.test.runner.AndroidJUnitRunner" | tee potret/hasil.txt
adb pull /sdcard/Android/data/$P/files/potret potret/ || true
adb logcat -d '*:W' | grep -E "AndroidRuntime|MediaPlayer|${P#id.}" | tail -200 > potret/logcat.txt || true
LOLOS=0; grep -q "^OK (" potret/hasil.txt || LOLOS=1
# Ketukan acak di semua layar. Apa pun yang diketuk, aplikasinya tidak boleh tertutup.
adb shell am force-stop "$P"
adb shell monkey -p "$P" --pct-syskeys 0 --pct-appswitch 1 --pct-majornav 4 --ignore-timeouts --throttle 40 -s 11 "${KETUK:-4000}" > potret/ketuk.txt 2>&1
if grep -A 25 "// CRASH: $P" potret/ketuk.txt; then exit 1; fi
echo "Ketukan acak selesai, tidak ada yang tertutup"
exit $LOLOS
