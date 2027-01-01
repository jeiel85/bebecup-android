package com.bebecup.app.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bebecup.app.ui.kit.Ask
import com.bebecup.app.ui.kit.Caption
import com.bebecup.app.ui.kit.GauzeButton
import com.bebecup.app.ui.kit.PlainButton
import com.bebecup.app.ui.kit.SmallLabel
import com.bebecup.app.domain.profile.BabyAge
import com.bebecup.app.domain.profile.CalendarDate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Asks for a child's name and (optionally) birthday. [onSave] gets the trimmed
 * name and the birthday as "yyyy-MM-dd" or null. The name is required: with
 * more than one child it is how the app tells them apart. [onDelete] adds a
 * "이 아이 지우기" button (editing an existing child).
 */
@Composable
fun ChildProfileDialog(
    title: String,
    initialName: String,
    initialBirthDate: String,
    onSave: (name: String, birthDate: String?) -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var name by remember { mutableStateOf(initialName) }
    var birth by remember { mutableStateOf(CalendarDate.parse(initialBirthDate)) }
    var pickingBirth by remember { mutableStateOf(false) }
    var confirmingDelete by remember { mutableStateOf(false) }

    if (pickingBirth) {
        BirthDatePickerDialog(
            initial = birth,
            onPick = { birth = it; pickingBirth = false },
            onDismiss = { pickingBirth = false }
        )
    }
    if (confirmingDelete && onDelete != null) Ask("${initialName.ifBlank { "이 아이" }} 정보를 지울까요?", { confirmingDelete = false }, "지우기", { confirmingDelete = false; onDelete() }) { Text("사진은 그대로예요. 이 아이로 알려 주신 얼굴은 다시 '누구인지 모름'이 돼요.") }

    Ask(title, onDismiss, "저장", { onSave(name.trim(), birth?.toString()) }, yesTag = "baby_profile_save_btn", yesEnabled = name.isNotBlank()) {
        OutlinedTextField(name, { name = it.take(20) }, Modifier.fillMaxWidth().testTag("baby_name_field"), label = { Text("이름이나 태명") }, singleLine = true, shape = MaterialTheme.shapes.small)
        GauzeButton(birth?.let { "생일 ${it.year}년 ${it.month}월 ${it.day}일" } ?: "생일 고르기 (선택)", { pickingBirth = true }, Modifier.fillMaxWidth().testTag("baby_birth_btn"))
        Caption("이 기기 안에만 저장돼요. 생일을 알려 주시면 사진마다 몇 개월 때인지 적어 드려요.")
        Row {
            if (birth != null) PlainButton("생일 지우기", { birth = null }, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (onDelete != null) PlainButton("이 아이 지우기", { confirmingDelete = true }, Modifier.testTag("child_delete_btn"), MaterialTheme.colorScheme.error)
        }
    }
}

/**
 * The app-themed (Material 3) calendar for the birthday. Days after today
 * cannot be picked. The picker speaks UTC midnight millis; [CalendarDate]
 * converts through epoch days, so no time zone can shift the date.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BirthDatePickerDialog(
    initial: CalendarDate?,
    onPick: (CalendarDate) -> Unit,
    onDismiss: () -> Unit
) {
    val today = remember { CalendarDate.parse(SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())) }
    val lastDayMillis = (today?.epochDay ?: Long.MAX_VALUE / DAY_MILLIS) * DAY_MILLIS
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial?.let { it.epochDay * DAY_MILLIS },
        yearRange = 1900..(today?.year ?: 2100),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= lastDayMillis
            override fun isSelectableYear(year: Int): Boolean = today == null || year <= today.year
        }
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { onPick(CalendarDate.fromEpochDay(Math.floorDiv(it, DAY_MILLIS))) }
                },
                enabled = state.selectedDateMillis != null,
                modifier = Modifier.testTag("baby_birth_confirm_btn")
            ) { Text("확인") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } }
    ) {
        DatePicker(state = state, modifier = Modifier.testTag("baby_birth_picker"))
    }
}

private const val DAY_MILLIS = 24L * 60L * 60L * 1000L

/** A small "4개월" cloth label laid over a photo. */
@Composable
fun AgeBadge(age: BabyAge, modifier: Modifier = Modifier) =
    SmallLabel(modifier) { Text(age.shortLabel, Modifier.testTag("age_badge"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface) }
