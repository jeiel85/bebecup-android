package com.bebecup.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * "사진첩에서 지워진 사진이 N장 있어요": kept photos whose file is gone show
 * only a placeholder. Removing them takes them out of the 보관함 and 인화함;
 * the photos themselves are already gone, so nothing else is lost.
 */
@Composable
fun MissingPhotosCard(count: Int, onRemove: () -> Unit, modifier: Modifier = Modifier) =
    Note("missing_photos_card", "사진첩에서 지워진 사진이 ${count}장 있어요", "빈 칸으로만 보여요. 목록에서 빼도 사진첩은 그대로예요.", "목록에서 빼기", onRemove, yesTag = "remove_missing_photos", modifier = modifier)
