"""소개 페이지(docs/index.html)가 쓰는 그림과 글꼴을 만든다.
쓰는 법: python tools/blanket/site.py 원본폴더   원본폴더에는 baby01.png~baby12.png가 있다(아기 삽화 원본). 소품·이불·볕은 앱 것을 그대로 쓴다."""
import pathlib, re, sys
from fontTools import subset
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parents[2]; OUT = ROOT / 'docs/assets'; RES = ROOT / 'app/src/main/res'; BLANKET = ROOT / 'app/src/main/assets/blanket'
art = pathlib.Path(sys.argv[1]); OUT.mkdir(exist_ok=True)
for n in (1, 2, 3, 4, 6, 7, 8, 9):
    im = Image.open(art / f'baby{n:02d}.png').convert('RGB'); im.thumbnail((720, 720), Image.LANCZOS); im.save(OUT / f'baby{n}.webp', quality=80, method=6)
for p in ('bunny', 'camera', 'envelope', 'keepbox', 'rosette'):
    im = Image.open(RES / f'drawable-nodpi/prop_{p}.webp'); im.thumbnail((420, 420), Image.LANCZOS); im.save(OUT / f'{p}.webp', quality=82, method=6)
for p in ('quilt', 'gauze', 'felt'): Image.open(BLANKET / f'{p}.webp').save(OUT / f'{p}.webp', quality=74, method=6)
# 볕: 그늘(어두움)과 볕(밝음)만 남긴 흑백 그림을 곱하기로 얹는다.
sun = Image.open(BLANKET / 'sun.webp').convert('L'); sun.save(OUT / 'sun.webp', quality=80, method=6)
Image.open(ROOT / 'fastlane/metadata/android/play_store/icon_512.png').convert('RGB').resize((192, 192), Image.LANCZOS).save(OUT / 'icon.png', optimize=True)
Image.open(ROOT / 'fastlane/metadata/android/play_store/feature_graphic_1024x500.png').save(OUT / 'cover.png', optimize=True)
used = ''.join(sorted(set(re.sub(r'<(script|style)[\s\S]*?</\1>', '', (ROOT / 'docs/index.html').read_text(encoding='utf8')) + ''.join(re.findall(r"'[^']*'", (ROOT / 'docs/index.html').read_text(encoding='utf8'))) + '0123456789강결승준우')))
for name in ('suite_medium', 'suite_extrabold', 'gaegu_bold'):
    o = subset.Options(); o.flavor = 'woff2'; o.layout_features = ['*']; o.name_IDs = ['*']; f = subset.load_font(str(RES / f'font/{name}.ttf'), o); s = subset.Subsetter(o); s.populate(text=used); s.subset(f); subset.save_font(f, str(OUT / f'{name}.woff2'), o)
print(sum(p.stat().st_size for p in OUT.iterdir()) // 1024, 'KB')
