package com.bebecup.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.bebecup.app.ui.kit.GauzePanel
import com.bebecup.app.ui.kit.coralInk
import com.bebecup.app.ui.kit.measured

/**
 * "새 버전이 나왔어요" on home. Tapping it starts the update (the Play listing,
 * or the GitHub build's own download); the close button hides it until an even
 * newer version comes out.
 */
@Composable
fun UpdateBannerContent(
    onClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "새 버전이 나왔어요",
    subtitle: String = "눌러서 Play 스토어에서 업데이트하세요",
) = GauzePanel(modifier.measured().testTag("update_banner").clickable(role = Role.Button, onClick = onClick), PaddingValues(start = 20.dp, top = 10.dp, bottom = 10.dp, end = 8.dp), MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.titleSmall); Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Text("업데이트", style = MaterialTheme.typography.labelMedium, color = coralInk)
        IconButton(onClick = onDismiss, modifier = Modifier.testTag("update_banner_dismiss")) { Icon(Icons.Filled.Close, contentDescription = "이 버전 알림 닫기", modifier = Modifier.size(18.dp)) }
    }
}
