package com.bebecup.app.ui.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bebecup.app.ui.blanket.Quilt
import com.bebecup.app.ui.theme.LocalNight

/** 화면 가득 깔린 이불. 안의 목록을 밀면 이불도 함께 밀린다. */
@Composable
fun QuiltGround(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    var pushed by rememberSaveable { mutableFloatStateOf(0f) }; val quilt = Quilt.of(LocalContext.current); val night = LocalNight.current
    val follow = remember { object : NestedScrollConnection { override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset { pushed -= consumed.y; return Offset.Zero } } }
    Box(modifier.fillMaxSize().nestedScroll(follow)) { Canvas(Modifier.fillMaxSize()) { with(quilt) { quilt(pushed, night) } }; content() }
}

/** 시스템 막대를 피하고 둘레를 비운 여백 */
@Composable
fun pagePadding(side: Dp = 20.dp, top: Dp = 10.dp, bottom: Dp = 28.dp): PaddingValues {
    val safe = WindowInsets.safeDrawing.asPaddingValues(); val dir = LocalLayoutDirection.current
    return PaddingValues(safe.calculateStartPadding(dir) + side, safe.calculateTopPadding() + top, safe.calculateEndPadding(dir) + side, safe.calculateBottomPadding() + bottom)
}

/**
 * 안쪽 화면 하나. 제목도 이불 위에 놓여 함께 밀린다.
 * @param bottom 늘 보이는 아래쪽 단추. 목록이 그 밑에 가려지지 않는다.
 */
@Composable
fun QuiltPage(
    tag: String, title: String, onBack: (() -> Unit)?, subtitle: String? = null, trailing: @Composable () -> Unit = {}, bottom: (@Composable () -> Unit)? = null,
    spacing: Dp = 16.dp, state: LazyListState = rememberLazyListState(), content: LazyListScope.() -> Unit,
) = QuiltGround {
    var foot by remember { mutableIntStateOf(0) }; val under = with(LocalDensity.current) { foot.toDp() }; val around = pagePadding(); val dir = LocalLayoutDirection.current
    LazyColumn(
        Modifier.fillMaxSize().testTag(tag), state, if (bottom == null) around else PaddingValues(around.calculateStartPadding(dir), around.calculateTopPadding(), around.calculateEndPadding(dir), under + 12.dp),
        verticalArrangement = Arrangement.spacedBy(spacing), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "title") { PageTitle(title, onBack, subtitle, trailing = trailing) }
        content()
    }
    if (bottom != null) Foot({ foot = it }, bottom)
}

/** 모든 것을 한꺼번에 놓는 안쪽 화면. 길지 않은 글과 설정에 쓴다. */
@Composable
fun QuiltColumn(tag: String, title: String, onBack: (() -> Unit)?, subtitle: String? = null, bottom: (@Composable () -> Unit)? = null, spacing: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) = QuiltGround {
    var foot by remember { mutableIntStateOf(0) }; val under = with(LocalDensity.current) { foot.toDp() }; val around = pagePadding(); val dir = LocalLayoutDirection.current
    Column(
        Modifier.fillMaxSize().testTag(tag).verticalScroll(rememberScrollState()).padding(if (bottom == null) around else PaddingValues(around.calculateStartPadding(dir), around.calculateTopPadding(), around.calculateEndPadding(dir), under + 12.dp)),
        Arrangement.spacedBy(spacing), Alignment.CenterHorizontally,
    ) { PageTitle(title, onBack, subtitle); content() }
    if (bottom != null) Foot({ foot = it }, bottom)
}

/** 늘 보이는 아래쪽 단추 자리. 이불 가장자리를 두른 단 위에 놓인다. */
@Composable
fun BoxScope.Foot(onTall: (Int) -> Unit = {}, content: @Composable () -> Unit) =
    Box(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().onSizeChanged { onTall(it.height) }.binding().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)).padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 14.dp),
        Alignment.Center,
    ) { Box(Modifier.widthIn(max = WIDE)) { content() } }

/** 나무 단추와 제목 */
@Composable
fun PageTitle(title: String, onBack: (() -> Unit)?, subtitle: String? = null, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) =
    Row(modifier.widthIn(max = WIDE).fillMaxWidth().padding(bottom = 6.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        if (onBack != null) WoodButton(Icons.AutoMirrored.Filled.ArrowBack, "뒤로", onBack)
        Column(Modifier.weight(1f)) {
            Text(title, Modifier.semantics { heading() }, style = onQuilt(MaterialTheme.typography.headlineMedium), color = MaterialTheme.colorScheme.onBackground)
            if (subtitle != null) Text(subtitle, style = onQuilt(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing()
    }

/** 글과 설정은 넓은 화면에서도 이보다 넓어지지 않는다. */
val WIDE = 620.dp
/** 목록 안에서 폭을 [WIDE]로 묶는다. */
fun Modifier.measured() = widthIn(max = WIDE).fillMaxWidth()
