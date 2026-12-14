package com.musoplayer.app.ui.components

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musoplayer.app.ui.theme.MusoColors

/**
 * Lets the user change a song's or playlist's image: pick from the phone gallery,
 * paste an image link (downloaded and cached for offline use), or reset to the default.
 *
 * onPickFromGallery should close this dialog and launch the Photo Picker.
 * onLinkSubmit receives the raw text and calls back with an error message, or null on success.
 */
@Composable
fun ArtworkEditorDialog(
    title: String,
    hasCustomArtwork: Boolean,
    onPickFromGallery: () -> Unit,
    onLinkSubmit: (rawLink: String, onDone: (String?) -> Unit) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    var linkMode by remember { mutableStateOf(false) }
    var link by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = MusoColors.Background,
        title = { Text(title, color = MusoColors.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!linkMode) {
                    ArtworkOptionRow(Icons.Filled.PhotoLibrary, "Choose from gallery", onPickFromGallery)
                    ArtworkOptionRow(Icons.Filled.Link, "Add from link") { linkMode = true }
                    if (hasCustomArtwork) {
                        ArtworkOptionRow(Icons.Filled.Restore, "Reset to default") {
                            onReset()
                            onDismiss()
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = link,
                        onValueChange = {
                            link = it
                            error = null
                        },
                        singleLine = true,
                        enabled = !busy,
                        isError = error != null,
                        placeholder = { Text("https://example.com/cover.jpg", color = MusoColors.TextSecondary) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MusoColors.TextPrimary,
                            unfocusedTextColor = MusoColors.TextPrimary,
                            focusedBorderColor = MusoColors.TextPrimary,
                            unfocusedBorderColor = MusoColors.Border,
                            cursorColor = MusoColors.TextPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    error?.let {
                        Text(it, color = MusoColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                    if (busy) {
                        Row(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                color = MusoColors.TextPrimary,
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Downloading image…", color = MusoColors.TextSecondary, fontSize = 13.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (linkMode) {
                TextButton(
                    enabled = !busy && link.isNotBlank(),
                    onClick = {
                        busy = true
                        error = null
                        onLinkSubmit(link) { message ->
                            busy = false
                            if (message == null) onDismiss() else error = message
                        }
                    },
                ) {
                    Text("Save", color = MusoColors.TextPrimary)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (linkMode) {
                    if (!busy) {
                        linkMode = false
                        error = null
                    }
                } else {
                    onDismiss()
                }
            }) {
                Text(if (linkMode) "Back" else "Cancel", color = MusoColors.TextSecondary)
            }
        },
    )
}

@Composable
private fun ArtworkOptionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MusoColors.TextPrimary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, color = MusoColors.TextPrimary, fontSize = 15.sp)
    }
}

/** Short toast after an artwork change: the error message, or a confirmation when it worked. */
fun showArtworkResult(context: Context, error: String?) {
    Toast.makeText(context, error ?: "Image updated", Toast.LENGTH_SHORT).show()
}
