P=br.ms.melhordesi.widgets
mkdir -p fotos
for v in depois; do
  echo "===== $v =====" >> resultado.txt
  timeout 60 adb uninstall $P.test >/dev/null 2>&1; timeout 60 adb uninstall $P >/dev/null 2>&1
  timeout 60 adb install -r apks/$v-app.apk; timeout 60 adb install -r apks/$v-test.apk
  timeout 60 adb shell appwidget grantbind --package $P --user 0
  timeout 60 adb logcat -c
  timeout 420 adb shell am instrument -w -r $P.test/$P.Teste | grep -v '^INSTRUMENTATION_STATUS_CODE\|INSTRUMENTATION_STATUS: stream=$' | sed 's/^INSTRUMENTATION_STATUS: stream=//' >> resultado.txt
  echo "--- erros do Android" >> resultado.txt
  timeout 60 adb logcat -d | grep -E -A14 "FATAL EXCEPTION|ANR in $P" | head -50 >> resultado.txt
  for f in meta metaviagem projeto360 sonho sonhoviagem sonhodinheiro sonhonamorada sonhocasamento sonhocarro sonhocasa sonhoestudo; do timeout 30 adb exec-out run-as $P cat files/img_$f.png > fotos/$f.png; done
done
true
