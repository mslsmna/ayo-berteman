# Dipanggil di emulator oleh .github/workflows/coba-ayo.yml
mkdir -p potret
adb shell settings put global hide_error_dialogs 1
adb install -r ayo/build/outputs/apk/debug/ayo-debug.apk
adb install -r ayo/build/outputs/apk/androidTest/debug/ayo-debug-androidTest.apk
adb logcat -c
timeout 720 adb shell am instrument -w id.ayoberteman.test/androidx.test.runner.AndroidJUnitRunner | tee potret/hasil.txt
adb pull /sdcard/Android/data/id.ayoberteman/files/potret potret/ || true
adb logcat -d '*:W' | grep -E "AndroidRuntime|MediaPlayer|ayoberteman" | tail -200 > potret/logcat.txt || true
grep -q "^OK (" potret/hasil.txt
