"""창으로 들어 이불에 떨어지는 볕. 창살과 나뭇잎 그림자가 진 밝기 그림 하나로, 화면 전체에 한 번 깔린다.
쓰는 법: python tools/blanket/sun.py 나올.webp"""
import sys
import cv2
import numpy as np
W, H, K = 512, 1024, 2          # 나올 크기, 그릴 때 키우는 배수
r = np.random.default_rng(12)


def leaf(img, x, y, a, size):
    t = np.linspace(0, 1, 18); half = 0.27 * np.sin(np.pi * t ** 0.85) * (1 - 0.25 * t); u = np.concatenate([t, t[::-1]]) ; v = np.concatenate([half, -half[::-1]]) + 0.07 * np.sin(np.pi * u)
    px = x + size * (u * np.cos(a) - v * np.sin(a)); py = y + size * (u * np.sin(a) + v * np.cos(a)); cv2.fillPoly(img, [np.stack([px, py], 1).round().astype(np.int32)], 1.0)


def branch(img, x, y, a, size, n, bend):
    for i in range(n):
        x2, y2 = x + size * 0.42 * np.cos(a), y + size * 0.42 * np.sin(a); cv2.line(img, (int(x), int(y)), (int(x2), int(y2)), 1.0, max(2, int(size * 0.05 * (1 - i / n) + 1)))
        x, y = x2, y2; a += bend + r.normal(0, 0.05); s = size * r.uniform(0.75, 1.1) * (1 - 0.45 * i / n); leaf(img, x, y, a + (0.95 if i % 2 else -0.95) + r.normal(0, 0.18), s)
    leaf(img, x, y, a, size * 0.6)


w, h = W * K, H * K; near = np.zeros((h, w), np.float32); far = near.copy()
for x, y, a, s, n, b in [(1.05, 0.10, 2.75, 0.17, 9, -0.05), (1.06, 0.30, 2.9, 0.15, 7, 0.06), (1.03, -0.03, 2.2, 0.16, 8, 0.05)]: branch(near, x * w, y * h, a, s * w, n, b)
for x, y, a, s, n, b in [(1.04, 0.52, 3.3, 0.13, 8, 0.05), (1.0, 0.16, 2.35, 0.13, 10, 0.03), (-0.04, 0.93, -0.5, 0.15, 7, 0.05), (1.05, 0.72, 3.0, 0.12, 6, -0.06)]: branch(far, x * w, y * h, a, s * w, n, b)
near, far = cv2.GaussianBlur(near, (0, 0), 7 * K), cv2.GaussianBlur(far, (0, 0), 13 * K)
# 창: 비스듬히 누운 네모 둘레가 부드럽고, 창살 그림자가 지나간다.
x, y = np.meshgrid(np.linspace(0, 1, w), np.linspace(0, 2, h)); u = x + 0.30 * (y - 1.0); v = y - 0.34 * (x - 0.5)
edge = lambda d, s: 1 / (1 + np.exp(-d / s)); pane = edge(u - 0.02, 0.022) * edge(1.02 - u, 0.030) * edge(v - 0.10, 0.030) * edge(1.80 - v, 0.045)
bars = np.exp(-((u - 0.52) / 0.030) ** 2) * 0.85 + np.exp(-((v - 0.72) / 0.034) ** 2) * 0.85 + np.exp(-((v - 1.28) / 0.040) ** 2) * 0.75
sun = pane * (1 - np.clip(bars, 0, 1)) * (1 - 0.86 * np.clip(near, 0, 1)) * (1 - 0.66 * np.clip(far, 0, 1)); sun = cv2.GaussianBlur(sun.astype(np.float32), (0, 0), 3 * K)
cv2.imwrite(sys.argv[1], (cv2.resize(sun, (W, H), interpolation=cv2.INTER_AREA) * 255).astype(np.uint8), [cv2.IMWRITE_WEBP_QUALITY, 82])
