"""스토어 그림을 만든다: 대표 이미지(1024x500), 아이콘 복사, 휴대전화 스크린샷.

쓰는 법: python fastlane/scripts/generate_store_assets.py 원본폴더
  원본폴더   아기 삽화 원본(baby01.png~baby12.png). 실제 아기 사진은 쓰지 않는다.
먼저 해 둘 것:
  python tools/blanket/icon.py 원본폴더 .                      아이콘(play_store/icon_512.png)
  ScreenGalleryTest를 -Proborazzi.test.record=true로 실행      스크린샷(app/build/outputs/roborazzi/gallery_*.png)
대표 이미지는 앱과 같은 셰이더(tools/blanket/preview.py)로 그린다.
"""
import json, pathlib, re, shutil, subprocess, sys, tempfile
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = pathlib.Path(__file__).resolve().parents[2]; META = ROOT / 'fastlane/metadata/android'; PLAY = META / 'play_store'; SHOTS = ROOT / 'app/build/outputs/roborazzi'; RES = ROOT / 'app/src/main/res'
LOCALES = {'ko-KR': ('베베컵', '아기 사진 월드컵'), 'en-US': ('Bebecup', 'Baby photo cup')}
# 스토어에 보이는 차례. 대표 화면이 맨 앞이다.
PHONE = ['duel_day', 'home_day', 'result_day', 'setup_day', 'winner_day', 'box_day', 'print_day', 'duel_later_night']


def feature(art):
    w, h = 2048, 1000; pic = lambda n: str(art / f'baby{n:02d}.png'); prop = lambda n: str(RES / f'drawable-nodpi/prop_{n}.webp')
    # 자리와 너비는 그림 크기에 대한 비율이다.
    items = [dict(img=prop('socks'), x=.055, y=.90, w=.13, rot=-14, tall=8, prop=1), dict(img=pic(1), x=.50, y=.60, w=.235, rot=-9, curl=[1, 1, .3, 24], bend=[20, 4]), dict(img=pic(4), x=.885, y=.53, w=.235, rot=8, curl=[-1, 1, .3, 26], bend=[10, 4]), dict(img=pic(7), x=.695, y=.50, w=.27, rot=-3, z=46, bend=[60, 20], tilt=[-16, 10], curl=[1, 1, .2, 16])]
    with tempfile.TemporaryDirectory() as t:
        scene, out = pathlib.Path(t) / 's.json', pathlib.Path(t) / 'o.png'; scene.write_text(json.dumps([dict(w=w, h=h, dp=3.3, night=0, t=3, glow=0, items=items)]), encoding='utf8')
        subprocess.run([sys.executable, str(ROOT / 'tools/blanket/preview.py'), str(scene), str(out)], check=True); base = Image.open(out).convert('RGB').copy()
    for loc, (name, line) in LOCALES.items():
        im = base.copy(); big = ImageFont.truetype(str(RES / 'font/suite_extrabold.ttf'), 190 if loc == 'ko-KR' else 168); small = ImageFont.truetype(str(RES / 'font/suite_bold.ttf'), 66); glow = Image.new('L', im.size, 0); g = ImageDraw.Draw(glow)
        g.text((120, 300), name, 255, big, stroke_width=16); g.text((128, 540), line, 255, small, stroke_width=12); im.paste((247, 250, 228), (0, 0), glow.filter(ImageFilter.GaussianBlur(26)).point(lambda v: min(215, int(v * 1.15))))
        d = ImageDraw.Draw(im); d.text((120, 300), name, (149, 47, 32), big); d.text((128, 540), line, (34, 51, 43), small); im = im.resize((1024, 500), Image.LANCZOS)
        out = META / loc / 'images/featureGraphic/featureGraphic.png'; im.save(out, optimize=True); print(out)
        if loc == 'ko-KR': im.save(PLAY / 'feature_graphic_1024x500.png', optimize=True)


def fewer(im):
    """256색으로 줄인다. 글자는 차지하는 자리가 좁아 그냥 줄이면 먹색이 갈색이 된다. 글자와 단추의 색을 팔레트에 먼저 넣는다."""
    inks = [tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) for c in re.findall(r'Color\(0xFF([0-9A-F]{6})\)', (ROOT / 'app/src/main/java/com/bebecup/app/ui/theme/Color.kt').read_text(encoding='utf8'))]
    rest = im.quantize(256 - len(inks), kmeans=2).getpalette()[:3 * (256 - len(inks))]; key = Image.new('P', (1, 1)); key.putpalette([v for c in inks for v in c] + rest)
    return im.quantize(palette=key, dither=Image.Dither.FLOYDSTEINBERG)


def screenshots():
    for loc in LOCALES:
        folder = META / loc / 'images/phoneScreenshots'
        for old in folder.glob('*.png'): old.unlink()
        for i, n in enumerate(PHONE, 1): fewer(Image.open(SHOTS / f'gallery_{n}.png').convert('RGB').resize((1080, 2340), Image.LANCZOS)).save(folder / f'{i}_{n}.png', optimize=True)
        shutil.copyfile(PLAY / 'icon_512.png', META / loc / 'images/icon.png')


if __name__ == '__main__':
    art = pathlib.Path(sys.argv[1]); only = sys.argv[2:] or ['feature', 'screenshots']
    if 'feature' in only: feature(art)
    if 'screenshots' in only: screenshots()
