package com.bebecup.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.bebecup.app.R
import com.bebecup.app.ui.kit.LampFilter
import com.bebecup.app.ui.theme.LocalNight

/**
 * A parent's photo, cropped to fill. When the photo can no longer be opened
 * (deleted from the gallery, access revoked) the sleeping rabbit is shown
 * instead of a blank print.
 */
@Composable
fun BabyPhotoIllustration(uriString: String, modifier: Modifier = Modifier, onShape: ((Float) -> Unit)? = null) {
    var isError by remember(uriString) { mutableStateOf(false) }
    Box(modifier.testTag("baby_photo_illustration_${uriString}").background(MaterialTheme.colorScheme.surfaceVariant), Alignment.Center) {
        if (isError) Image(painterResource(R.drawable.prop_bunny), "열 수 없는 사진", Modifier.fillMaxSize().padding(14.dp), contentScale = ContentScale.Fit, alpha = 0.55f)
        else AsyncImage(uriString, "아기 사진", Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = if (LocalNight.current) LampFilter else null, onSuccess = { s -> val z = s.painter.intrinsicSize; if (z.isSpecified && z.height > 0f) onShape?.invoke(z.width / z.height) }, onError = { isError = true })
    }
}
