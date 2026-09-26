package com.taicedtea.timely.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.taicedtea.timely.theme.Emphasis
import com.taicedtea.timely.theme.SurfaceColors
import com.taicedtea.timely.theme.TimelyColors
import com.taicedtea.timely.theme.TimelyTheme

// TODO(design): shared shell for the Add Client / Add Job sheets. No frames exist yet,
// so this borrows the notes box and SUBMIT bar from the "Timer - End" frame.

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelySheet(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = TimelyColors.Paper,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        contentWindowInsets = { WindowInsets(0) },
    ) {
        Column(Modifier.fillMaxWidth()) { content() }
    }
}

/**
 * The sheet's title doubles as its name field: "New client" is shown softened until the
 * user taps it and types the real name in its place.
 */
@Composable
fun EditableSheetTitle(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
) {
    val style = TimelyTheme.type.header.copy(color = TimelyColors.Ink.copy(alpha = Emphasis.Title))
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(TimelyColors.Ink),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 8.dp),
        decorationBox = { field ->
            Box {
                if (value.isEmpty()) {
                    Text(placeholder, style = style.copy(color = TimelyColors.Ink.copy(alpha = 0.4f)))
                }
                field()
            }
        },
    )
}

/** A soft rounded text box with placeholder text, like the notes box in the frames. */
@Composable
fun TimelyTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    colors: SurfaceColors,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minHeight: Dp = if (singleLine) 52.dp else 110.dp,
) {
    val style = TimelyTheme.type.body.copy(color = colors.text)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        textStyle = style,
        cursorBrush = SolidColor(colors.text),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 8.dp),
        decorationBox = { field ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight)
                    .background(colors.background, RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 15.dp),
            ) {
                if (value.isEmpty()) {
                    Text(placeholder, style = style.copy(color = colors.muted))
                }
                field()
            }
        },
    )
}

/** Full-width bar button, styled like END / SUBMIT. Sits flush with the bottom of the sheet. */
@Composable
fun BarButton(
    label: String,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .padding(top = 16.dp)
            .fillMaxWidth()
            .background(if (enabled) color else color.copy(alpha = 0.4f))
            .clickable(enabled = enabled, onClick = onClick)
            .navigationBarsPadding()
            .heightIn(min = 97.dp), // 131pt in the frame, including the home indicator
    ) {
        Text(label, style = TimelyTheme.type.button, color = TimelyColors.Paper)
    }
}
