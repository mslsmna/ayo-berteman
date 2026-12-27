P=id.temandiet; mkdir -p hasil; A=diet/build/outputs/apk
adb shell settings put global hide_error_dialogs 1; sleep 25
versi() { adb shell dumpsys package $P | grep -m1 -o 'versionCode=[0-9]*'; }
data() { adb shell run-as $P sh -c "'ls -la shared_prefs files; for f in shared_prefs/*.xml; do echo == \$f; wc -c < \$f; done'" ; }
adb install lama/$A/debug/diet-debug.apk && adb install lama/$A/androidTest/debug/diet-debug-androidTest.apk
echo "Terpasang: $(versi)" | tee hasil/hasil.txt
adb shell am instrument -w -e class id.temandiet.NaikTest#isi $P.test/androidx.test.runner.AndroidJUnitRunner | tee -a hasil/hasil.txt
grep -q "^OK (" hasil/hasil.txt || { adb pull /sdcard/Android/data/$P/files/naik hasil/ ; exit 1; }
echo "== data sebelum" >> hasil/hasil.txt; data >> hasil/hasil.txt
adb shell am force-stop $P
# Menimpa tanpa uninstall, seperti pembaruan dari aplikasi.
adb install -r baru/$A/debug/diet-debug.apk | tee -a hasil/hasil.txt
adb install -r baru/$A/androidTest/debug/diet-debug-androidTest.apk
echo "Sesudah menimpa: $(versi)" | tee -a hasil/hasil.txt
echo "== data sesudah" >> hasil/hasil.txt; data >> hasil/hasil.txt
adb shell am instrument -w -e class id.temandiet.NaikTest#cek $P.test/androidx.test.runner.AndroidJUnitRunner | tee hasil/cek.txt
cat hasil/cek.txt >> hasil/hasil.txt
adb pull /sdcard/Android/data/$P/files/naik hasil/ || true
grep -q "^OK (" hasil/cek.txt
