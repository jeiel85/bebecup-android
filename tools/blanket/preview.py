"""앱의 셰이더(app/src/main/assets/blanket)로 이불 위 장면을 PC에서 그린다. Gradle 없이 몇 초면 된다.
쓰는 법: python tools/blanket/preview.py 장면.json 나올파일.png   장면은 [{w,h,dp,night,t,glow,items:[{img,x,y,w,rot,z,bend,tilt,curl,prop,tall}]}], img는 그림 파일 경로"""
import base64, json, pathlib, subprocess, sys, tempfile
ROOT = pathlib.Path(__file__).resolve().parents[2]; ASSETS = ROOT / 'app/src/main/assets/blanket'; CHROME = r'C:\Program Files\Google\Chrome\Application\chrome.exe'


def main():
    shots = json.loads(pathlib.Path(sys.argv[1]).read_text(encoding='utf8')); out = pathlib.Path(sys.argv[2]).resolve(); out.unlink(missing_ok=True)
    data = lambda p: f'data:image/{pathlib.Path(p).suffix[1:]};base64,' + base64.b64encode(pathlib.Path(p).read_bytes()).decode()
    img = {'quilt': data(ASSETS / 'quilt.webp'), 'sun': data(ASSETS / 'sun.webp')}
    for s in shots:
        for i in s['items']: img.setdefault(i['img'], data(i['img']))
    src = {p.name: p.read_text(encoding='utf8') for p in ASSETS.iterdir() if p.suffix in ('.glsl', '.vert', '.frag')}; w, h = sum(s['w'] for s in shots), max(s['h'] for s in shots)
    tags = ''.join(f'<img id="{k}" src="{v}">' for k, v in img.items())
    html = f'<meta charset=utf8><style>*{{margin:0}}body{{width:{w}px;font-size:0;background:#222}}body{{display:flex}}pre{{position:fixed;left:0;top:0;z-index:9;background:#fff;color:#a00;font:14px monospace;white-space:pre-wrap}}</style><body><div style="display:none">{tags}</div><script>const SRC={json.dumps(src)},SHOTS={json.dumps(shots)};{(ROOT / "tools/blanket/preview.js").read_text(encoding="utf8")}</script>'
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as t:
        p = pathlib.Path(t) / 'p.html'; p.write_text(html, encoding='utf8')
        r = subprocess.run([CHROME, '--headless=new', '--use-angle=d3d11', '--ignore-gpu-blocklist', '--hide-scrollbars', '--no-first-run', '--disable-extensions', f'--user-data-dir={t}/u', f'--window-size={w},{h}', '--virtual-time-budget=20000', '--timeout=60000', f'--screenshot={out}', p.as_uri()], capture_output=True, text=True, timeout=110)
        if not out.exists(): print(r.stderr[-2000:]); sys.exit(1)


main()
