"""누빔 이불 그림을 가로세로로 이어 붙는 타일로 만든다. 무늬를 반듯한 격자에 맞춰 펴고, 이음매를 실이 겹치는 자리에서 잇고, 솜이 부푼 음영을 더한다.
쓰는 법: python tools/blanket/tile.py 이불.png 나올.webp   (양파 두 칸 x 네 줄, 704x1088. GLSL·Compose의 CELL=352x272와 맞춘다)"""
import sys
import cv2
import numpy as np
CW, CH, COLS, ROWS = 352, 272, 2, 4      # 양파 한 칸의 폭, 잘록한 자리끼리의 세로 사이, 타일에 드는 칸 수
# 그림에서 줄 두 개가 가장 가까워지는 자리(화소). 줄 i는 짝수면 x=j, 홀수면 j+0.5 칸에 있다.
PINCH = {0: [(0, 145, 42), (1, 501, 42), (2, 853, 42)], 1: [(0, 326, 315), (1, 677, 315)], 2: [(0, 153, 592), (1, 502, 590), (2, 856, 588)], 3: [(0, 337, 860), (1, 686, 860)], 4: [(0, 166, 1132), (1, 510, 1135), (2, 862, 1133)], 5: [(0, 339, 1410), (1, 687, 1408)]}


def smooth(a, s): return cv2.GaussianBlur(np.tile(a, (3, 3) + (1,) * (a.ndim - 2)), (0, 0), s)[a.shape[0]:2 * a.shape[0], a.shape[1]:2 * a.shape[1]]


def dome(x, y):
    """격자 자리(칸)에서 가장 가까운 박음질 줄까지의 거리와 솜의 높이."""
    p = np.cos(np.pi * y); d = np.full(np.broadcast(x, y).shape, 9.0)
    for k in range(-3, 2 * COLS + 4):
        s = -1 if k % 2 == 0 else 1; c = k * 0.5 + 0.25 + s * 0.222 * p; slope = 0.222 * np.pi * np.sin(np.pi * y) * CW / CH; d = np.minimum(d, np.abs(x - c) / np.sqrt(1 + slope ** 2))
    return d, 1 - np.exp(-(d / 0.13) ** 1.3)


def main():
    src = cv2.imread(sys.argv[1]).astype(np.float32) / 255; h, w = src.shape[:2]
    at, to = [], []
    for r, row in PINCH.items():
        for j, px, py in row: at.append((j + (0.5 if r % 2 else 0), r)); to.append((px, py))
    at, to = np.array(at, float), np.array(to, float); basis = lambda a: np.stack([np.ones(len(a)), a[:, 0], a[:, 1], a[:, 0] * a[:, 1], a[:, 1] ** 2, a[:, 0] ** 2, a[:, 1] ** 3], 1)
    k = np.linalg.lstsq(basis(at), to, rcond=None)[0]; print('맞춤 오차(화소)', np.abs(basis(at) @ k - to).max(0).round(1))
    # 그림 전체의 밝기 기울기를 없앤다. 타일이 반복돼도 얼룩이 보이지 않는다.
    low = cv2.GaussianBlur(src, (0, 0), 120, borderType=cv2.BORDER_REFLECT); flat = src / low * low.mean((0, 1))
    over = 96; W, H = CW * COLS, CH * ROWS; x0, y0 = -0.10, 0.38
    gx, gy = np.meshgrid((np.arange(W + over) + .5) / CW + x0, (np.arange(H + over) + .5) / CH + y0)
    m = (basis(np.stack([gx.ravel(), gy.ravel()], 1)) @ k).astype(np.float32); big = cv2.remap(flat, m[:, 0].reshape(gx.shape), m[:, 1].reshape(gx.shape), cv2.INTER_LANCZOS4, borderMode=cv2.BORDER_REFLECT)

    def join(a):       # 겹친 띠에서 차이가 가장 적은 길을 따라 잇는다(세로 방향 이음).
        n = a.shape[1] - over; left, right = a[:, n:], a[:, :over]; cost = smooth(np.abs(left - right).sum(2), 2); cost = cost + 0.02; acc = cost.copy()
        for i in range(1, len(acc)): q = np.pad(acc[i - 1], 1, constant_values=9e9); acc[i] += np.minimum(np.minimum(q[:-2], q[1:-1]), q[2:])
        j = int(acc[-1].argmin()); mask = np.zeros(cost.shape, np.float32)
        for i in range(len(acc) - 1, -1, -1):
            mask[i, :j] = 1
            if i: lo = max(0, j - 1); j = lo + int(acc[i - 1][lo:j + 2].argmin())
        mask = cv2.GaussianBlur(mask, (0, 0), 3)[..., None]; out = a[:, :n].copy(); out[:, :over] = left * mask + right * (1 - mask); return out
    tile = join(big); tile = join(tile.transpose(1, 0, 2)).transpose(1, 0, 2)
    gx, gy = gx[:H, :W], gy[:H, :W]; d, hgt = dome(gx, gy); z = hgt * 0.085 * CW
    zx, zy = (np.roll(z, -1, 1) - np.roll(z, 1, 1)) / 2, (np.roll(z, -1, 0) - np.roll(z, 1, 0)) / 2; zx, zy = smooth(zx, 7), smooth(zy, 7)
    n = np.stack([-zx, -zy, np.ones_like(zx)], -1); n /= np.linalg.norm(n, axis=-1, keepdims=True); l = np.array([-.55, -.62, .62]); l /= np.linalg.norm(l)
    lit = (n @ l) / l[2]; lit = 1 + (lit - 1) * 0.31; dip = 1 - 0.13 * np.exp(-(d / 0.045) ** 2)
    lum = tile.mean(2, keepdims=True); tile = lum + (tile - lum) * 0.80           # 물 빠진 색으로
    sun, sky = np.array([0.90, 1.0, 1.06]), np.array([1.0, 1.0, 0.95]); mix = np.clip((lit - 0.7) / 0.6, 0, 1)[..., None]      # BGR: 볕은 따뜻하게, 그늘은 서늘하게
    out = tile * (lit * dip)[..., None] * (sky * (1 - mix) + sun * mix); out = out * (np.array([0.735, 0.835, 0.805]) / out.mean((0, 1)))
    out = out + 0.5 * (out - smooth(out, 1.4)); mid = out.mean((0, 1)); out = np.clip(mid + (out - mid) * 0.74, 0, 1);          # 바탕이 사진과 글자보다 앞서지 않게 대비를 낮춘다
    out = np.roll(out, (int(round(y0 * CH)), int(round(x0 * CW))), (0, 1))      # (0,0)이 짝수 줄의 잘록한 자리
    img = (out * 255 + .5).astype(np.uint8); cv2.imwrite(sys.argv[2], img, [cv2.IMWRITE_WEBP_QUALITY, 88]); print('타일', img.shape, '평균 BGR', out.mean((0, 1)).round(3))
    if len(sys.argv) > 3: cv2.imwrite(sys.argv[3], np.tile(img, (2, 2, 1))[:1900, :1100])


main()
