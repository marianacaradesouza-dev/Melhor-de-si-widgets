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
  for f in conta170 agua170 agua150 projeto360; do adb exec-out run-as $P cat files/img_$f.png > fotos/$f.png; done
  adb shell am start -W -n $P/.MainActivity; sleep 4
  adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb pull /sdcard/u.xml u.xml >/dev/null
  XY=$(python3 -c "import re;s=open('u.xml').read();m=re.search(r'text=\"\+  Frase do dia\"[^>]*bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]',s);a=list(map(int,m.groups())) if m else None;print((a[0]+a[2])//2,(a[1]+a[3])//2) if a else None")
  echo "botao + em: $XY" >> resultado.txt
  adb shell input tap $XY; sleep 5; adb exec-out screencap -p > fotos/pin.png
done
true
