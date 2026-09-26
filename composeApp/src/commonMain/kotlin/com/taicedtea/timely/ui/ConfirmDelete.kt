package com.taicedtea.timely.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.taicedtea.timely.theme.TimelyColors
import com.taicedtea.timely.theme.TimelyTheme

/** What's about to be deleted, and what goes with it. */
data class ConfirmDelete(val title: String, val message: String)

// TODO(design): delete confirmation. No frame yet.
/** "Delete Totim?" with what it takes with it. Deleting clients and jobs can't be undone. */
@Composable
fun ConfirmDeleteDialog(confirm: ConfirmDelete, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TimelyColors.Paper,
        title = { Text(confirm.title, style = TimelyTheme.type.panelLabel, color = TimelyColors.Ink) },
        text = { Text(confirm.message, style = TimelyTheme.type.body, color = TimelyColors.Ink) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", style = TimelyTheme.type.body, color = TimelyColors.DeleteText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", style = TimelyTheme.type.body, color = TimelyColors.Ink)
            }
        },
    )
}
