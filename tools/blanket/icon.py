"""앱 아이콘과 스토어 아이콘을 만든다: 이불 타일 위에 놓인 인화 사진과 그 위로 내다보는 토끼.
쓰는 법: python tools/blanket/icon.py 원본폴더 저장소폴더"""
import pathlib, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
SRC, REPO = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2])
RES = REPO / 'app/src/main/res'
QUAD = [(294, 610), (855, 553), (915, 1027), (359, 1092)]          # icon.png 속 사진 자리의 네 귀퉁이

def warp(src, quad, size):
    """src의 네모를 quad에 맞춰 원근으로 편다."""
    w, h = src.size; a = []
    for (x, y), (u, v) in zip(quad, [(0, 0), (w, 0), (w, h), (0, h)]): a += [[x, y, 1, 0, 0, 0, -u * x, -u * y], [0, 0, 0, x, y, 1, -v * x, -v * y]]
    k = np.linalg.solve(np.array(a, float), np.array([c for p in [(0, 0), (w, 0), (w, h), (0, h)] for c in p], float))
    return src.transform(size, Image.PERSPECTIVE, k, Image.BICUBIC)

def group():
    im = Image.open(SRC / 'icon.png').convert('RGBA'); px = np.asarray(im).astype(float); alpha = np.clip((px[..., 3] - 26) / 200, 0, 1)
    face = Image.open(SRC / 'baby07.png').convert('RGB'); w, h = face.size; side = int(w * 0.94); face = face.crop(((w - side) // 2, int(h * 0.20), (w + side) // 2, int(h * 0.20) + int(side * 0.86)))
    flat = np.asarray(warp(face, QUAD, im.size)).astype(float); area = Image.new('L', im.size, 0); ImageDraw.Draw(area).polygon(QUAD, fill=255); area = np.asarray(area.filter(ImageFilter.GaussianBlur(1.2))).astype(float) / 255
    # 발이 사진을 덮은 곳은 살린다: 원래 그림의 주황 바탕과 얼굴이 아닌 털실 빛깔
    yy, xx = np.mgrid[0:im.height, 0:im.width]
    paws = np.zeros(area.shape)
    for cx, cy, rx, ry in [(402, 522, 92, 74), (824, 500, 88, 68)]: paws = np.maximum(paws, np.clip((1.0 - np.hypot((xx - cx) / rx, (yy - cy) / ry)) * 14, 0, 1))
    m = (area * (1 - paws))[..., None]; lit = 1.03 - 0.10 * ((xx + yy) / (im.width + im.height))[..., None]
    out = px.copy(); out[..., :3] = px[..., :3] * (1 - m) + np.clip(flat * lit * 1.02, 0, 255) * m; out[..., 3] = alpha * 255
    return Image.fromarray(out.clip(0, 255).astype('uint8'), 'RGBA')

def quilt(n, dp=108):
    tile = Image.open(REPO / 'app/src/main/assets/blanket/quilt.webp').convert('RGB'); k = n / dp * 74 / tile.width; t = tile.resize((int(tile.width * k), int(tile.height * k)), Image.LANCZOS); out = Image.new('RGB', (n, n))
    ox, oy = -t.width // 4, -t.height // 8
    for y in range(oy, n, t.height):
        for x in range(ox, n, t.width): out.paste(t, (x, y))
    yy, xx = np.mgrid[0:n, 0:n] / n; light = 1.17 - 0.34 * np.clip((xx * 0.55 + yy * 0.75), 0, 1.3)
    return Image.fromarray((np.asarray(out) * light[..., None] * np.array([1.02, 1.0, 0.95])).clip(0, 255).astype('uint8'))

def front(n, art, high, cx, cy):
    """n칸 그림에 art를 키 high(비율)로 놓고 그림자를 드리운다."""
    h = int(n * high); w = int(h * art.width / art.height); a = art.resize((w, h), Image.LANCZOS); at = (int(n * cx - w / 2), int(n * cy - h / 2)); out = Image.new('RGBA', (n, n), (0, 0, 0, 0))
    for blur, d, s in [(0.008, 0.006, 0.42), (0.030, 0.030, 0.40)]:
        sh = Image.new('L', (n, n), 0); sh.paste(a.getchannel('A'), (at[0] + int(n * d * 0.7), at[1] + int(n * d))); sh = sh.filter(ImageFilter.GaussianBlur(n * blur)).point(lambda v: int(v * s)); out.alpha_composite(Image.merge('RGBA', [Image.new('L', (n, n), c) for c in (32, 46, 38)] + [sh]))
    out.alpha_composite(a, at) if at[0] >= 0 and at[1] >= 0 else out.paste(Image.alpha_composite(out.crop((max(at[0], 0), max(at[1], 0), n, n)), a.crop((max(-at[0], 0), max(-at[1], 0), max(-at[0], 0) + n - max(at[0], 0), max(-at[1], 0) + n - max(at[1], 0)))), (max(at[0], 0), max(at[1], 0)))
    return out

art = group(); art = art.crop(art.getchannel('A').point(lambda v: 255 if v > 40 else 0).getbbox())
HIGH, CX, CY = 0.69, 0.500, 0.530
if __name__ == '__main__':
    n = 648; fg = front(n, art, HIGH, CX, CY); bg = quilt(n); fg.save(RES / 'drawable-nodpi/ic_launcher_foreground_art.webp', quality=88, method=6); bg.save(RES / 'drawable-nodpi/ic_launcher_quilt.webp', quality=80, method=6)
    big = 1536; full = quilt(big).convert('RGBA'); full.alpha_composite(front(big, art, HIGH, CX, CY)); m = int(big * 18 / 108); view = full.crop((m, m, big - m, big - m))      # 런처가 보여 주는 가운데 72dp
    view.convert('RGB').resize((512, 512), Image.LANCZOS).save(REPO / 'fastlane/metadata/android/play_store/icon_512.png', optimize=True)
    for d, s in [('mdpi', 48), ('hdpi', 72), ('xhdpi', 96), ('xxhdpi', 144), ('xxxhdpi', 192)]:
        for name, r in [('ic_launcher', 0.22), ('ic_launcher_round', 0.5)]:
            k = 4; mask = Image.new('L', (s * k, s * k), 0); pad = int(s * k * 0.04); ImageDraw.Draw(mask).rounded_rectangle((pad, pad, s * k - pad, s * k - pad), (s * k - 2 * pad) * r, fill=255); im = view.resize((s * k, s * k), Image.LANCZOS); im.putalpha(mask); im.resize((s, s), Image.LANCZOS).save(RES / f'mipmap-{d}/{name}.webp', quality=90, method=6)
    print('아이콘 됨')
