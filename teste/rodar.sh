P=br.ms.melhordesi.widgets
mkdir -p fotos
for v in depois; do
  echo "===== $v =====" >> resultado.txt
  adb uninstall $P.test >/dev/null 2>&1; adb uninstall $P >/dev/null 2>&1
  adb install -r apks/$v-app.apk; adb install -r apks/$v-test.apk
  adb shell appwidget grantbind --package $P --user 0
  adb logcat -c
  timeout 150 adb shell am instrument -w -r $P.test/$P.Teste | grep -v '^INSTRUMENTATION_STATUS_CODE\|INSTRUMENTATION_STATUS: stream=$' | sed 's/^INSTRUMENTATION_STATUS: stream=//' >> resultado.txt
  echo "--- erros do Android" >> resultado.txt
  adb logcat -d | grep -E -A14 "FATAL EXCEPTION|ANR in $P" | head -50 >> resultado.txt
  for f in sonho sonhoviagem sonhodinheiro sonhonamorada sonhocasamento sonhocarro sonhocasa sonhoestudo; do adb exec-out run-as $P cat files/img_$f.png > fotos/$f.png; done
done
true
