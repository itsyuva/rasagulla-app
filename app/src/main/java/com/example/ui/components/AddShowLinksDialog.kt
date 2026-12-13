package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.ExtractionPhase
import com.example.model.ExtractionStatusItem
import com.example.ui.theme.FailoverAmber
import com.example.ui.theme.JuicyGlassBorder
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.RasagullaIcons

@Composable
fun AddShowLinksDialog(
    statuses: List<ExtractionStatusItem>,
    isExtracting: Boolean,
    onDismiss: () -> Unit,
    onExtract: (String) -> Unit,
    onUpdateItemTitle: (url: String, title: String) -> Unit,
    onCommitLinks: (groupIntoSingleShow: Boolean, groupShowTitle: String) -> Unit
) {
    var draftUrls by rememberSaveable { mutableStateOf("") }
    var groupIntoSingleShow by rememberSaveable { mutableStateOf(false) }
    var groupShowTitle by rememberSaveable { mutableStateOf("My Custom Show") }

    val readyItems = statuses.filter { it.phase == ExtractionPhase.READY && it.extractedShow != null }
    val hasPendingSave = readyItems.isNotEmpty()
    val inputFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(80L)
        runCatching { inputFocusRequester.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 640.dp)
                .padding(12.dp)
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.Escape) {
                        onDismiss()
                        true
                    } else false
                }
                .testTag("add_show_links_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xF00B0B12),
            border = BorderStroke(1.dp, JuicyGlassBorder)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = RasagullaIcons.AddLink,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = "UNIVERSAL STREAM & SHOW EXTRACTOR",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF38BDF8)
                            )
                            Text(
                                text = "+ Add Show & Stream Links",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .tvFocusGlow(shape = CircleShape, focusedScale = 1.08f)
                            .testTag("add_links_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color.White
                        )
                    }
                }

                Text(
                    text = "Paste one or multiple URLs (one per line): luplaylu.com/e/..., embed hosts, TamilDhool shows, direct .m3u8/.mp4 links, or .m3u IPTV live playlists.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f)
                )

                OutlinedTextField(
                    value = draftUrls,
                    onValueChange = { draftUrls = it },
                    placeholder = {
                        Text(
                            text = "https://luplaylu.com/e/...\nhttps://www.tamildhool.tech/...\nhttps://example.com/live/stream.m3u8",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.38f)
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF38BDF8),
                        unfocusedBorderColor = JuicyGlassBorder,
                        focusedContainerColor = Color.Black.copy(alpha = 0.65f),
                        unfocusedContainerColor = Color.Black.copy(alpha = 0.55f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(inputFocusRequester)
                        .tvFocusGlow(shape = RoundedCornerShape(14.dp), focusedScale = 1.01f, includeChildFocus = true)
                        .testTag("add_links_input")
                )

                // Batch grouping mode toggle when 2+ links are ready to save
                if (readyItems.size >= 2) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(14.dp))
                            .padding(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            BatchModeChip(
                                label = "Save Separately",
                                selected = !groupIntoSingleShow,
                                onClick = { groupIntoSingleShow = false },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("add_links_mode_separate")
                            )
                            BatchModeChip(
                                label = "Combine into 1 Show",
                                selected = groupIntoSingleShow,
                                onClick = { groupIntoSingleShow = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("add_links_mode_group")
                            )
                        }
                        if (groupIntoSingleShow) {
                            OutlinedTextField(
                                value = groupShowTitle,
                                onValueChange = { groupShowTitle = it },
                                label = { Text("Combined Show Title", style = MaterialTheme.typography.labelSmall) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF38BDF8),
                                    unfocusedBorderColor = JuicyGlassBorder,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedLabelColor = Color(0xFF38BDF8),
                                    unfocusedLabelColor = Color.White.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_links_group_title_input")
                            )
                        }
                    }
                }

                if (statuses.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        statuses.forEach { status ->
                            val (label, badgeColor) = when (status.phase) {
                                ExtractionPhase.FETCHING -> "Extracting..." to Color(0xFF38BDF8)
                                ExtractionPhase.PARSING -> "Parsing..." to FailoverAmber
                                ExtractionPhase.READY -> {
                                    val b = status.statusBadge.ifBlank { "Direct HD" }
                                    b to badgeColorFor(b)
                                }
                                ExtractionPhase.ADDED -> {
                                    val b = status.statusBadge.ifBlank { "Added" }
                                    "Saved • $b" to LiveEmerald
                                }
                                ExtractionPhase.ERROR -> "Failed" to Color(0xFFF87171)
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (status.phase == ExtractionPhase.READY) status.url else status.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (status.phase == ExtractionPhase.READY) Color.White.copy(alpha = 0.62f) else Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .background(badgeColor.copy(alpha = 0.18f), RoundedCornerShape(999.dp))
                                            .padding(horizontal = 9.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeColor
                                        )
                                    }
                                }

                                // Inline editable title before saving (especially for bare embed links like luplaylu.com)
                                if (status.phase == ExtractionPhase.READY) {
                                    OutlinedTextField(
                                        value = status.editableTitle,
                                        onValueChange = { onUpdateItemTitle(status.url, it) },
                                        label = {
                                            Text(
                                                text = if (status.needsUserTitle) "Name this video before saving" else "Title (editable)",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = if (status.needsUserTitle) FailoverAmber else Color(0xFF38BDF8),
                                            unfocusedBorderColor = if (status.needsUserTitle) FailoverAmber.copy(alpha = 0.65f) else JuicyGlassBorder,
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedLabelColor = if (status.needsUserTitle) FailoverAmber else Color(0xFF38BDF8),
                                            unfocusedLabelColor = Color.White.copy(alpha = 0.62f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("add_links_inline_title_${status.url.hashCode()}")
                                    )
                                } else if (status.phase == ExtractionPhase.ERROR && !status.errorMessage.isNullOrBlank()) {
                                    Text(
                                        text = status.errorMessage,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFF87171)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, JuicyGlassBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .tvFocusGlow(shape = RoundedCornerShape(12.dp))
                            .testTag("add_links_cancel_button")
                    ) {
                        Text("Close", color = Color.White)
                    }
                    Spacer(modifier = Modifier.width(10.dp))

                    if (hasPendingSave && !isExtracting) {
                        Button(
                            onClick = { onCommitLinks(groupIntoSingleShow, groupShowTitle) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LiveEmerald,
                                contentColor = Color(0xFF03140D)
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .tvFocusGlow(shape = RoundedCornerShape(12.dp))
                                .testTag("add_links_save_button")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (groupIntoSingleShow && readyItems.size >= 2) {
                                    "Save Show (${readyItems.size} links)"
                                } else {
                                    "Save to Library (${readyItems.size})"
                                }
                            )
                        }
                    } else {
                        Button(
                            onClick = { onExtract(draftUrls) },
                            enabled = !isExtracting && draftUrls.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .tvFocusGlow(shape = RoundedCornerShape(12.dp))
                                .testTag("add_links_submit_button")
                        ) {
                            if (isExtracting) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(if (isExtracting) "Extracting..." else "Extract Links")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) Color(0xFF38BDF8).copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
        border = BorderStroke(
            1.dp,
            if (selected) Color(0xFF38BDF8) else JuicyGlassBorder
        ),
        modifier = modifier
            .height(44.dp)
            .tvFocusGlow(shape = RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.78f),
                maxLines = 1
            )
        }
    }
}

private fun badgeColorFor(badge: String): Color = when {
    badge.contains("Live", ignoreCase = true) -> Color(0xFFEF4444)
    badge.contains("Direct", ignoreCase = true) -> LiveEmerald
    badge.contains("Embed", ignoreCase = true) -> FailoverAmber
    else -> Color(0xFFF87171)
}
