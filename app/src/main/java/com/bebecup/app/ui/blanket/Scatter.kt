package com.bebecup.app.ui.blanket

import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

/** [images]를 [area]에 서로 너무 가리지 않게 흩어 놓는다. 같은 사진은 몇 장이 놓이든 같은 쪽으로 삐뚤어진다. */
fun LooseScene.scatter(images: List<String>, area: Area, most: Float = 0.5f, side: Float = 16f): List<Thing> {
    if (images.isEmpty()) return emptyList()
    val w = area.wide - 2 * side * area.dp; val n = images.size; val cols = ceil(sqrt(n * w / area.tall * 1.05f)).toInt().coerceIn(if (n in 2..3) n else 1, n); val rows = (n + cols - 1) / cols
    val cellW = w / cols; val cellH = area.tall / rows; val widest = min(cellW * 1.12f, area.wide * most)
    return images.mapIndexed { i, image ->
        val row = i / cols; val inRow = if (row == rows - 1) n - row * cols else cols; val luck = Random(image.hashCode()); fun jig(a: Float) = (luck.nextFloat() * 2f - 1f) * a
        Thing(image, image, side * area.dp + (w - inRow * cellW) / 2f + cellW * (i % cols + 0.5f) + jig(cellW * 0.06f), area.top + cellH * (row + 0.5f) + jig(cellH * 0.05f), Body.fit(widest, cellH * 1.04f, shapeOf(image)), jig(8f), i)
    }
}
