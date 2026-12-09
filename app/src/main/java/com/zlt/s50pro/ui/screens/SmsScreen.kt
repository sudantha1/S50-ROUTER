package com.zlt.s50pro.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Outbox
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zlt.s50pro.data.RouterUiState
import com.zlt.s50pro.data.SmsMessage
import com.zlt.s50pro.ui.components.CyberCard
import com.zlt.s50pro.ui.components.SectionHeader
import com.zlt.s50pro.ui.theme.CyberColors
import com.zlt.s50pro.viewmodel.MainViewModel
import kotlin.math.ceil

@Composable
fun SmsScreen(
    state: RouterUiState,
    onFetchBox: (isOutbox: Boolean, page: Int?) -> Unit,
    onMarkRead: (index: String) -> Unit,
    onDeleteSms: (index: String, isOutbox: Boolean) -> Unit,
    onSendSms: (phone: String, content: String, onSuccess: () -> Unit) -> Unit
) {
    var activeTab by remember { mutableStateOf("inbox") }
    var phoneInput by remember { mutableStateOf("") }
    var contentInput by remember { mutableStateOf("") }
    var readingMsg by remember { mutableStateOf<Pair<SmsMessage, Boolean>?>(null) }
    var confirmClearBox by remember { mutableStateOf<Boolean?>(null) }

    val clipboard = LocalClipboardManager.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberColors.BgMain),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CyberCard(borderColor = CyberColors.Cyan.copy(alpha = 0.25f)) {
                SectionHeader(
                    title = "SMS CENTER",
                    icon = Icons.Rounded.Sms,
                    iconTint = CyberColors.Cyan,
                    trailing = {
                        Button(
                            onClick = {
                                onFetchBox(false, null)
                                onFetchBox(true, null)
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberColors.BgCardElevated)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CyberColors.TextMain, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reload", color = CyberColors.TextMain, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "SMSC: ${state.smsSmsc} · Unread: ${state.smsUnread}",
                    color = CyberColors.TextMuted,
                    fontSize = 11.5.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Modern Icon Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SmsTabButton(
                        label = "Inbox (${state.smsInboxTotal})",
                        icon = Icons.Rounded.Inbox,
                        selected = activeTab == "inbox",
                        modifier = Modifier.weight(1f)
                    ) {
                        activeTab = "inbox"
                        onFetchBox(false, null)
                    }
                    SmsTabButton(
                        label = "Outbox (${state.smsOutboxTotal})",
                        icon = Icons.Rounded.Outbox,
                        selected = activeTab == "outbox",
                        modifier = Modifier.weight(1f)
                    ) {
                        activeTab = "outbox"
                        onFetchBox(true, null)
                    }
                    SmsTabButton(
                        label = "Compose",
                        icon = Icons.Rounded.Edit,
                        selected = activeTab == "compose",
                        modifier = Modifier.weight(1f)
                    ) {
                        activeTab = "compose"
                    }
                }

                if (state.smsActionMsg.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(state.smsActionMsg, color = CyberColors.Cyan, fontSize = 11.5.sp)
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = CyberColors.BorderSubtle)
                Spacer(modifier = Modifier.height(12.dp))

                if (activeTab == "compose") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { phoneInput = it },
                            label = { Text("Recipient Number", fontSize = 12.sp) },
                            placeholder = { Text("e.g. 0760519801 or 5555", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = cyberInputColors()
                        )

                        OutlinedTextField(
                            value = contentInput,
                            onValueChange = { if (it.length <= state.smsMaxLen) contentInput = it },
                            label = { Text("Message Content", fontSize = 12.sp) },
                            minLines = 4,
                            maxLines = 6,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = cyberInputColors()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${contentInput.length} / ${state.smsMaxLen} chars",
                                color = CyberColors.TextMuted,
                                fontSize = 11.5.sp
                            )
                            Button(
                                onClick = {
                                    onSendSms(phoneInput, contentInput) {
                                        contentInput = ""
                                        activeTab = "outbox"
                                    }
                                },
                                enabled = !state.isSendingSms,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Blue)
                            ) {
                                Icon(Icons.Rounded.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (state.isSendingSms) "Sending..." else "Send SMS",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    val isOutbox = activeTab == "outbox"
                    val items = if (isOutbox) state.smsOutbox else state.smsInbox
                    val total = if (isOutbox) state.smsOutboxTotal else state.smsInboxTotal
                    val page = if (isOutbox) state.smsOutboxPage else state.smsInboxPage
                    val totalPages = maxOf(1, ceil(total.toDouble() / MainViewModel.SMS_PAGE_SIZE).toInt())

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!isOutbox) {
                            Button(
                                onClick = { onMarkRead("READ ALL") },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Green.copy(alpha = 0.18f))
                            ) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = null, tint = CyberColors.GreenLight, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Read All", color = CyberColors.GreenLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = { confirmClearBox = isOutbox },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Red.copy(alpha = 0.18f))
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CyberColors.RedLight, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Clear ${if (isOutbox) "Outbox" else "Inbox"}", color = CyberColors.RedLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (items.isEmpty()) {
                        Text(
                            text = "No SMS messages in ${if (isOutbox) "Outbox" else "Inbox"}.",
                            color = CyberColors.TextMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items.forEach { msg ->
                                val unread = !isOutbox && !msg.read
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (unread) CyberColors.Cyan.copy(alpha = 0.06f) else CyberColors.BgInner)
                                        .border(
                                            1.dp,
                                            if (unread) CyberColors.Cyan.copy(alpha = 0.35f) else CyberColors.BorderSubtle,
                                            RoundedCornerShape(11.dp)
                                        )
                                        .clickable {
                                            readingMsg = msg to isOutbox
                                            if (unread) onMarkRead(msg.index)
                                        }
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (unread) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(5.dp))
                                                        .background(CyberColors.Cyan.copy(alpha = 0.18f))
                                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                                ) {
                                                    Text("NEW", color = CyberColors.Cyan, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                                }
                                            }
                                            Text(
                                                text = msg.number,
                                                color = CyberColors.TextMain,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(msg.datetime, color = CyberColors.TextMuted, fontSize = 10.5.sp)
                                    }

                                    Spacer(modifier = Modifier.height(5.dp))

                                    Text(
                                        text = msg.content.replace(Regex("\\s+"), " "),
                                        color = if (unread) Color.White else CyberColors.TextSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Page $page of $totalPages ($total msgs)",
                            color = CyberColors.TextMuted,
                            fontSize = 11.5.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onFetchBox(isOutbox, page - 1) },
                                enabled = page > 1,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyberColors.BgCardElevated)
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = CyberColors.TextMain, modifier = Modifier.size(15.dp))
                                Text("Prev", color = CyberColors.TextMain, fontSize = 11.sp)
                            }
                            Button(
                                onClick = { onFetchBox(isOutbox, page + 1) },
                                enabled = page < totalPages,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyberColors.BgCardElevated)
                            ) {
                                Text("Next", color = CyberColors.TextMain, fontSize = 11.sp)
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = CyberColors.TextMain, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Read Full SMS Dialog
    readingMsg?.let { (msg, isOutbox) ->
        AlertDialog(
            onDismissRequest = { readingMsg = null },
            containerColor = CyberColors.BgCard,
            title = {
                Column {
                    Text(
                        text = if (isOutbox) "To: ${msg.number}" else "From: ${msg.number}",
                        color = CyberColors.Cyan,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${if (isOutbox) "Outbox" else "Inbox"} · ${msg.datetime}",
                        color = CyberColors.TextMuted,
                        fontSize = 11.sp
                    )
                }
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(CyberColors.BgMain)
                        .border(1.dp, CyberColors.Border, RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Text(msg.content, color = CyberColors.TextMain, fontSize = 13.sp, lineHeight = 19.sp)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { clipboard.setText(AnnotatedString(msg.content)) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = CyberColors.Cyan, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy", color = CyberColors.Cyan)
                    }
                    if (!isOutbox) {
                        TextButton(onClick = {
                            phoneInput = msg.number
                            activeTab = "compose"
                            readingMsg = null
                        }) {
                            Icon(Icons.Rounded.Reply, contentDescription = null, tint = CyberColors.PurpleLight, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reply", color = CyberColors.PurpleLight)
                        }
                    }
                    TextButton(onClick = {
                        onDeleteSms(msg.index, isOutbox)
                        readingMsg = null
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CyberColors.RedLight, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete", color = CyberColors.RedLight)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { readingMsg = null }) {
                    Text("Close", color = CyberColors.TextMuted)
                }
            }
        )
    }

    // Confirm Clear All Dialog
    confirmClearBox?.let { isOutbox ->
        AlertDialog(
            onDismissRequest = { confirmClearBox = null },
            containerColor = CyberColors.BgCard,
            title = { Text("Clear ${if (isOutbox) "Outbox" else "Inbox"}?", color = CyberColors.RedLight, fontWeight = FontWeight.Bold) },
            text = { Text("Delete ALL messages in ${if (isOutbox) "Outbox" else "Inbox"}?", color = CyberColors.TextMain) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSms("DELETE ALL", isOutbox)
                        confirmClearBox = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Red)
                ) {
                    Text("Delete All", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearBox = null }) {
                    Text("Cancel", color = CyberColors.TextMuted)
                }
            }
        )
    }
}

@Composable
private fun SmsTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val bg = if (selected) CyberColors.Cyan.copy(alpha = 0.14f) else CyberColors.BgInner
    val border = if (selected) CyberColors.Cyan.copy(alpha = 0.5f) else CyberColors.Border
    val fg = if (selected) CyberColors.Cyan else CyberColors.TextMuted

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(9.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}
