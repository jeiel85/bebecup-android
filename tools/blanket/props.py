"""소품 그림의 빈 둘레를 잘라 앱에 넣을 크기로 줄인다.
쓰는 법: python tools/blanket/props.py 원본폴더 앱res폴더"""
import pathlib, sys
from PIL import Image
SRC, OUT = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2])
for n, side in [('bunny', 720), ('bunnypeek', 640), ('rattle', 480), ('socks', 480), ('camera', 560), ('rosette', 560), ('envelope', 640), ('keepbox', 800)]:
    im = Image.open(SRC / f'{n}.png').convert('RGBA'); box = im.getchannel('A').point(lambda a: 255 if a > 8 else 0).getbbox(); im = im.crop(box); im.thumbnail((side, side), Image.LANCZOS)
    pad = 0 if n == 'bunnypeek' else 6; out = Image.new('RGBA', (im.width + 2 * pad, im.height + 2 * pad), (0, 0, 0, 0)); out.paste(im, (pad, pad)); out.save(OUT / f'prop_{n}.webp', quality=86, method=6); print(n, out.size, (OUT / f'prop_{n}.webp').stat().st_size // 1024, 'KB')
for n, k in [('baby01', 'bath'), ('baby02', 'sleep'), ('baby05', 'hat'), ('baby04', 'step'), ('baby07', 'peek'), ('baby08', 'ginkgo')]:
    im = Image.open(SRC / f'{n}.png').convert('RGB'); im.thumbnail((760, 760), Image.LANCZOS); im.save(OUT / f'art_{k}.webp', quality=80, method=6); print(k, im.size, (OUT / f'art_{k}.webp').stat().st_size // 1024, 'KB')
