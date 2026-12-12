import subprocess, time, re
P = 'br.ms.melhordesi.widgets'
def adb(*a): return subprocess.run(['adb', *a], capture_output=True, text=True, timeout=120).stdout
log = open('resultado.txt', 'a')
def say(s): print(s); log.write(s + '\n'); log.flush()
def nodes():
    adb('shell', 'uiautomator', 'dump', '/sdcard/u.xml'); x = adb('shell', 'cat', '/sdcard/u.xml')
    return [(m.group(1), tuple(map(int, m.groups()[1:]))) for m in re.finditer(r'text="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x)]
def tap(pat, tries=8, rolar=False):
    ns = []
    for i in range(tries):
        ns = nodes()
        for t, (a, b, c, d) in ns:
            if re.search(pat, t, re.I):
                adb('shell', 'input', 'tap', str((a + c) // 2), str((b + d) // 2)); say('toquei: ' + t); return True
        if rolar: adb('shell', 'input', 'swipe', '500', '1600', '500', '1000', '400')
        time.sleep(3)
    say('nao achei ' + pat + ' | na tela: ' + ' / '.join(t for t, _ in ns if t)); return False
def foto(n): open(f'fotos/{n}.png', 'wb').write(subprocess.run(['adb', 'exec-out', 'screencap', '-p'], capture_output=True).stdout)
def versao(): return re.findall(r'versionName=(\S+)', adb('shell', 'dumpsys', 'package', P))
def abrir(): adb('shell', 'am', 'start', '-n', P + '/.MainActivity'); time.sleep(8)

say('instalar: ' + adb('install', '-r', 'apks/v1.apk').strip()); abrir()
say('antes: %s' % versao()); foto('u1')
tap('^Atualizar app para', rolar=True); time.sleep(4); foto('u2')
tap('Allow from this source', 4); time.sleep(2)
adb('shell', 'input', 'keyevent', '4'); time.sleep(2); abrir()
tap('^Atualizar app para', rolar=True); time.sleep(15); foto('u3')
tap('^(Update|Install)$'); time.sleep(20); foto('u4')
say('depois: %s' % versao())
say('versao 999: ' + adb('install', '-r', 'apks/v999.apk').strip()); adb('shell', 'am', 'force-stop', P); abrir()
tap('versão mais nova', rolar=True); foto('u5')
say('erros: ' + adb('logcat', '-d', '-s', 'AndroidRuntime:E')[-3000:])
