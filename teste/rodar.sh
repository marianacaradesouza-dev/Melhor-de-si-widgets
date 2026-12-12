P=br.ms.melhordesi.widgets
mkdir -p fotos
adb install -r obra/app/build/outputs/apk/debug/app-debug.apk
adb install -r obra/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r $P.test/$P.Teste > resultado.txt
for f in semconexao quadrado largo vazio; do adb exec-out run-as $P cat files/$f.png > fotos/$f.png; done
true
