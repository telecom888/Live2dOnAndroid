package com.bangdream.pet.ui.chat

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bangdream.pet.I18n
import com.bangdream.pet.llm.ChatTextSearch
import com.bangdream.pet.llm.Recollection

@Composable
internal fun RecollectionDialog(entry: Recollection, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(I18n.t("chat_recollection")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    I18n.t("chat_compression_stats", entry.beforeTokens, ChatTextSearch.estimateTokens(entry.diary)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(14.dp))
                SelectionContainer {
                    Text(entry.diary, style = MaterialTheme.typography.bodyLarge)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(I18n.t("chat_dismiss")) } },
    )
}
