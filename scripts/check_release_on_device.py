"""R8을 거친 릴리스 APK를 기기에 설치해 '맡기기'부터 월드컵 우승까지 눌러 본다.

쓰는 법: python scripts/check_release_on_device.py 앱.apk 그림을_남길_폴더 [기기 시리얼]
R8이 반사로 만드는 클래스를 지워 얼굴 인식이 멈춘 적이 있다(v0.7.1~v0.10.0). 디버그 시험으로는 드러나지 않아 실제 릴리스 빌드로 확인한다.
사진은 저장소에 있는 삽화만 쓴다. 앱이 이미 깔린 기기에서는 멈춘다(쓰던 자료를 건드리지 않는다).
"""
import pathlib, re, struct, subprocess, sys, time
import xml.etree.ElementTree as ET

APK, OUT = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2]); ADB = ['adb'] + (['-s', sys.argv[3]] if len(sys.argv) > 3 else [])
PKG = 'com.bebecup.app'; FOLDER = '/sdcard/Pictures/bebecup-check'; ART = pathlib.Path(__file__).resolve().parents[1] / 'app/src/test/resources/baby'; OUT.mkdir(parents=True, exist_ok=True)


# 막 켜진 에뮬레이터에서 시스템 서비스가 아직 자리 잡지 않았을 때 나는 말. 앱이 낸 실패는 여기에 걸리지 않아 바로 멈춘다.
NOT_READY = re.compile(r"Broken pipe|Can't find service|device offline|DeadSystemException")


def adb(*a, check=True, raw=False):
    for left in range(5, -1, -1):
        r = subprocess.run(ADB + list(a), capture_output=True, timeout=120)
        if not (check and r.returncode and left and NOT_READY.search((r.stderr + r.stdout).decode('utf8', 'replace'))): break
        print('기기가 아직 준비되지 않아 다시:', ' '.join(a), flush=True); time.sleep(6)
    if check and r.returncode: raise SystemExit(f'adb {" ".join(a)} 실패: {r.stderr.decode("utf8", "replace")}{r.stdout.decode("utf8", "replace")}')
    return r.stdout if raw else r.stdout.decode('utf8', 'replace')


def settle(seconds=180):
    """막 켜진 기기는 부팅이 끝났다고 한 뒤에도 저장 공간과 서비스가 잠시 오락가락한다. 모두 세 번 이어서 답할 때까지 기다린다."""
    end = time.time() + seconds; good = 0
    while good < 3:
        if time.time() > end: raise SystemExit(f'기기가 {seconds}초 안에 준비되지 않음')
        asks = (['shell', 'mkdir', '-p', FOLDER], ['shell', 'pm', 'path', 'android'], ['shell', 'am', 'get-current-user'])
        ok = all(subprocess.run(ADB + a, capture_output=True, timeout=120).returncode == 0 for a in asks); good = good + 1 if ok else 0; time.sleep(3)
    print('기기 준비됨', flush=True)


def shot(name): (OUT / f'{name}.png').write_bytes(adb('exec-out', 'screencap', '-p', raw=True)); print('그림', name, flush=True)


def nodes():
    """화면에 보이는 글과 그 자리. 움직이는 동안에는 못 읽을 수 있어 빈 목록을 낸다."""
    adb('shell', 'rm -f /sdcard/w.xml; uiautomator dump /sdcard/w.xml', check=False); text = adb('exec-out', 'cat', '/sdcard/w.xml', check=False)
    if '<hierarchy' not in text: return []
    found = []
    for n in ET.fromstring(text[text.index('<hierarchy'):text.rindex('>') + 1]).iter('node'):
        x0, y0, x1, y1 = map(int, re.findall(r'-?\d+', n.get('bounds'))); label = n.get('text') or n.get('content-desc')
        if label and x1 > x0 and y1 > y0: found.append((label, (x0 + x1) // 2, (y0 + y1) // 2))
    return found


def wait(pattern, seconds=60):
    end = time.time() + seconds; seen = []
    while time.time() < end:
        seen = nodes() or seen; hit = [n for n in seen if re.search(pattern, n[0])]
        if hit: return hit
        time.sleep(1)
    shot('stuck'); raise SystemExit(f'"{pattern}"이 {seconds}초 안에 보이지 않음. 보인 글: {[n[0] for n in seen]}')


def tap(pattern, seconds=60):
    label, x, y = wait(pattern, seconds)[0]; adb('shell', 'input', 'tap', str(x), str(y)); print('누름', label.replace('\n', ' '), flush=True); return label


def scroll_to(pattern):
    for _ in range(15):
        if any(re.search(pattern, n[0]) for n in nodes()): return
        adb('shell', 'input', 'swipe', str(WIDE // 2), str(TALL * 3 // 4), str(WIDE // 2), str(TALL * 2 // 5), '400'); time.sleep(1)
    shot('stuck'); raise SystemExit(f'내려도 "{pattern}"이 보이지 않음')


def brightness():
    """화면의 평균 밝기(0~255). 압축하지 않은 화면은 너비와 높이 뒤에 화소가 RGBA로 이어진다."""
    raw = adb('exec-out', 'screencap', raw=True); w, h = struct.unpack('<2I', raw[:8]); px = raw[-w * h * 4:]; some = [px[i] + px[i + 1] + px[i + 2] for i in range(0, w * h * 4, 4 * 97)]
    return sum(some) / len(some) / 3


settle(); WIDE, TALL = map(int, re.findall(r'(\d+)x(\d+)', adb('shell', 'wm', 'size'))[-1])
if PKG in adb('shell', 'pm', 'list', 'packages', PKG).replace('package:', '').split(): raise SystemExit('앱이 이미 깔려 있어 멈춤')
try:
    for i, f in enumerate(sorted(ART.glob('*.jpg'))): adb('push', str(f), f'{FOLDER}/{f.name}'); adb('shell', 'am', 'broadcast', '-a', 'android.intent.action.MEDIA_SCANNER_SCAN_FILE', '-d', f'file://{FOLDER}/{f.name}')
    adb('install', '-g', str(APK)); adb('logcat', '-c'); adb('shell', 'am', 'start', '-n', f'{PKG}/.MainActivity')
    wait('건너뛰기'); time.sleep(3); shot('release_1_first'); tap('건너뛰기'); wait('^베스트 골라보기$'); time.sleep(2); shot('release_2_home'); tap('^베스트 골라보기$'); tap('베베컵에게 맡기기'); time.sleep(2); shot('release_3_looking')
    end = wait(r'멈췄어요|받지 못했어요|골랐어요|추천 결과', 300)[0][0]; time.sleep(3); shot('release_4_result'); print('결과:', end, '|', [n[0] for n in nodes()], flush=True)
    if re.search('멈췄|못했', end): raise SystemExit('릴리스 빌드에서 맡기기가 멈춤')
    if [n for n in nodes() if re.search(r'보관하고 바로 월드컵', n[0])]:
        tap('보관하고 바로 월드컵'); wait('마음이 가는 사진'); time.sleep(4); shot('release_5_duel')
        for _ in range(20):
            now = wait('마음이 가는 사진|우승')
            if any('우승' in n[0] for n in now): break
            time.sleep(1.5); tap('^아기 사진$'); time.sleep(1)
        wait('우승'); time.sleep(3); shot('release_6_winner')
    else: print('::warning::삽화에서 얼굴을 찾지 못해 월드컵까지는 가지 못함', flush=True)
    # 어두운 화면: 글 밑에 번지는 어둠은 기기의 그래픽으로 그린 모습을 따로 본다. 기기 설정이 아니라 앱 설정을 따르므로 거기서 고른다.
    adb('shell', 'am', 'force-stop', PKG); adb('shell', 'am', 'start', '-n', f'{PKG}/.MainActivity'); wait('^설정$'); time.sleep(4); day = brightness(); tap('^설정$'); wait('^우리 아이들$')
    scroll_to('^어둡게$'); tap('^어둡게$'); time.sleep(2); adb('shell', 'input', 'keyevent', 'BACK'); wait('^베베컵$'); time.sleep(4); shot('release_7_home_night'); night = brightness(); print(f'밝기 낮 {day:.0f} 밤 {night:.0f}', flush=True)
    if night > day * 0.75: raise SystemExit('어두운 화면으로 바뀌지 않음')
    log = adb('logcat', '-d', '-v', 'brief'); bad = [l for l in log.splitlines() if re.search(r'FATAL EXCEPTION|ANR in ' + PKG + r'|E/Blanket|E/BabyCupViewModel|startAiCuration failed', l)]; (OUT / 'release_logcat.txt').write_text('\n'.join(l for l in log.splitlines() if re.search(r'Blanket|BabyCup|AndroidRuntime|mlkit|tflite', l)), encoding='utf8')
    if bad: raise SystemExit('기록에 오류가 있음:\n' + '\n'.join(bad[:20]))
    print('릴리스 빌드 확인 끝')
finally:
    adb('uninstall', PKG, check=False); adb('shell', 'rm', '-rf', FOLDER, '/sdcard/w.xml', check=False)
