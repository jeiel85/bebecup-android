package com.bebecup.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bebecup.app.ui.kit.GauzePanel
import com.bebecup.app.ui.kit.PlainButton
import com.bebecup.app.ui.kit.Prop
import com.bebecup.app.ui.kit.measured
import com.bebecup.app.ui.kit.onQuilt

/** 아직 아무것도 없는 자리: 소품 하나와 무엇을 하면 되는지 */
@Composable
fun EmptyState(@DrawableRes prop: Int, title: String, body: String, modifier: Modifier = Modifier, turn: Float = -6f, side: Dp = 190.dp, action: @Composable ColumnScope.() -> Unit = {}) =
    Column(modifier.widthIn(max = 420.dp).padding(vertical = 18.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
        Prop(prop, Modifier.size(side), turn); Spacer(Modifier.height(8.dp))
        Text(title, style = onQuilt(MaterialTheme.typography.headlineSmall), color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
        Text(body, style = onQuilt(MaterialTheme.typography.bodyMedium), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp)); action()
    }

/** 홈과 목록에 얹는 쪽지: 알려 줄 말과, 할 일 하나, 미루기 하나 */
@Composable
fun Note(tag: String, title: String, body: String, yes: String, onYes: () -> Unit, no: String? = null, onNo: () -> Unit = {}, yesTag: String? = null, noTag: String? = null, modifier: Modifier = Modifier) =
    GauzePanel(modifier.measured().testTag(tag), spacing = 5.dp) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.align(Alignment.End).padding(top = 2.dp)) {
            if (no != null) PlainButton(no, onNo, if (noTag != null) Modifier.testTag(noTag) else Modifier, MaterialTheme.colorScheme.onSurfaceVariant)
            PlainButton(yes, onYes, if (yesTag != null) Modifier.testTag(yesTag) else Modifier, MaterialTheme.colorScheme.primary)
        }
    }
