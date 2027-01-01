"""펠트·거즈·나무 그림을 이어 붙는 회색 결 타일로 만든다. 빛깔은 앱이 물들인다(ui/kit/Cloth.kt).
쓰는 법: python tools/blanket/stuff.py 그림폴더 앱assets/blanket"""
import pathlib, sys
import cv2
import numpy as np
SRC, OUT, MEAN = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2]), 0.82
for n, side, depth in [('felt', 512, 0.055), ('gauze', 640, 0.030), ('wood', 512, 0.045)]:
    a = cv2.cvtColor(cv2.imread(str(SRC / f'{n}.png')), cv2.COLOR_BGR2GRAY).astype(np.float32) / 255; a = a / cv2.GaussianBlur(a, (0, 0), 90, borderType=cv2.BORDER_REFLECT)
    k = side * 1.25 / a.shape[0]; a = cv2.resize(a, None, fx=k, fy=k, interpolation=cv2.INTER_AREA); m = a.shape[0] - side
    for _ in range(2):          # 겹친 띠를 부드럽게 섞어 가로, 세로를 차례로 잇는다. 섞이며 흐려진 결은 대비를 되살린다.
        t = np.linspace(0, np.pi / 2, m, dtype=np.float32)[None]; body = a[:, :side].copy(); body[:, :m] = 1 + (a[:, :m] - 1) * np.sin(t) + (a[:, side:side + m] - 1) * np.cos(t); a = body.T
    a = (a - a.mean()) / a.std() * depth; out = np.clip(MEAN + a, 0, 1); cv2.imwrite(str(OUT / f'{n}.webp'), (out * 255).astype(np.uint8), [cv2.IMWRITE_WEBP_QUALITY, 84]); print(n, out.shape, out.min().round(2), out.max().round(2), (OUT / f'{n}.webp').stat().st_size // 1024, 'KB')
