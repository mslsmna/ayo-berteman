P=id.ayoberteman; mkdir -p hasil; A=ayo/build/outputs/apk
versi() { adb shell dumpsys package $P | grep -m1 -o 'versionCode=[0-9]*'; }
adb shell settings put global hide_error_dialogs 1 || true
adb install lama/$A/debug/ayo-debug.apk && adb install lama/$A/androidTest/debug/ayo-debug-androidTest.apk
echo "Terpasang: $(versi)" | tee hasil/hasil.txt
adb shell am instrument -w -e class id.ayoberteman.NaikAyoTest#isi $P.test/androidx.test.runner.AndroidJUnitRunner | tee -a hasil/hasil.txt
grep -q "^OK (" hasil/hasil.txt || { adb pull /sdcard/Android/data/$P/files/naik hasil/ ; exit 1; }
adb shell am force-stop $P
# Menimpa tanpa hapus, seperti pembaruan dari aplikasi.
adb install -r baru/$A/debug/ayo-debug.apk | tee -a hasil/hasil.txt
adb install -r baru/$A/androidTest/debug/ayo-debug-androidTest.apk
echo "Sesudah menimpa: $(versi)" | tee -a hasil/hasil.txt
adb shell am instrument -w -e class id.ayoberteman.NaikAyoTest#cek $P.test/androidx.test.runner.AndroidJUnitRunner | tee hasil/cek.txt
cat hasil/cek.txt >> hasil/hasil.txt
adb pull /sdcard/Android/data/$P/files/naik hasil/ || true
grep -q "^OK (" hasil/cek.txt
