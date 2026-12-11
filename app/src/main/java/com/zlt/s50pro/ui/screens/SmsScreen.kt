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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zlt.s50pro.data.AppTab
import com.zlt.s50pro.data.RouterUiState
import com.zlt.s50pro.data.ScrollDirective
import com.zlt.s50pro.data.SmsMessage
import com.zlt.s50pro.ui.components.CyberCard
import com.zlt.s50pro.ui.components.GradientActionButton
import com.zlt.s50pro.ui.components.ScrollPageHeader
import com.zlt.s50pro.ui.components.SectionHeader
import com.zlt.s50pro.ui.components.SegmentedTabRow
import com.zlt.s50pro.ui.components.cyberInputColors
import com.zlt.s50pro.ui.theme.CyberColors
import com.zlt.s50pro.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlin.math.ceil

@Composable
fun SmsScreen(
    state: RouterUiState,
    tabIdx: Int,
    onSelectTab: (Int) -> Unit,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    scrollDirective: ScrollDirective? = null,
    onConsumeScroll: (Long) -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onFetchBox: (isOutbox: Boolean, page: Int?) -> Unit,
    onMarkRead: (index: String) -> Unit,
    onDeleteSms: (index: String, isOutbox: Boolean) -> Unit,
    onSendSms: (phone: String, content: String, onSuccess: () -> Unit) -> Unit
) {
    val listState = rememberLazyListState()
    var phoneInput by remember { mutableStateOf("") }
    var contentInput by remember { mutableStateOf("") }
    var readingMsg by remember { mutableStateOf<Pair<SmsMessage, Boolean>?>(null) }
    var confirmClearBox by remember { mutableStateOf<Boolean?>(null) }

    val clipboard = LocalClipboardManager.current

    LaunchedEffect(scrollDirective?.id, tabIdx) {
        if (scrollDirective != null && scrollDirective.tab == AppTab.SMS) {
            delay(80)
            listState.animateScrollToItem(if (scrollDirective.sectionKey == "sms_main") 2 else 0)
            onConsumeScroll(scrollDirective.id)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(CyberColors.BgMain),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "page_header") {
            ScrollPageHeader(
                title = "SMS",
                subtitle = "SMSC ${state.smsSmsc} · ${state.smsInboxTotal} Inbox, ${state.smsOutboxTotal} Outbox",
                badgeText = if (state.smsUnread > 0) "${state.smsUnread} Unread" else null,
                badgeColor = CyberColors.Primary,
                onSearchClick = onOpenSearch
            )
        }

        item(key = "sms_subtabs") {
            SegmentedTabRow(
                items = listOf(
                    "Inbox (${state.smsInboxTotal})" to Icons.Rounded.Inbox,
                    "Outbox (${state.smsOutboxTotal})" to Icons.Rounded.Outbox,
                    "Compose" to Icons.Rounded.Edit
                ),
                selectedIndex = tabIdx,
                accent = CyberColors.Primary,
                onSelect = onSelectTab
            )
        }

        item(key = "sms_main") {
            CyberCard {
                SectionHeader(
                    title = "MESSAGES",
                    icon = Icons.Rounded.Sms,
                    iconTint = CyberColors.Primary,
                    trailing = {
                        Button(
                            onClick = {
                                onFetchBox(false, null)
                                onFetchBox(true, null)
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberColors.BgCardElevated)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CyberColors.TextMain, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Reload", color = CyberColors.TextMain, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                )

                if (state.smsActionMsg.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(state.smsActionMsg, color = CyberColors.Primary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = CyberColors.BorderSubtle)
                Spacer(modifier = Modifier.height(12.dp))

                if (tabIdx == 2) {
                    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { phoneInput = it },
                            label = { Text("Recipient Number", fontSize = 13.sp) },
                            placeholder = { Text("e.g. 0760519801 or 5555", fontSize = 13.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(11.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = cyberInputColors()
                        )

                        OutlinedTextField(
                            value = contentInput,
                            onValueChange = { if (it.length <= state.smsMaxLen) contentInput = it },
                            label = { Text("Message Content", fontSize = 13.sp) },
                            minLines = 4,
                            maxLines = 6,
                            shape = RoundedCornerShape(11.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = cyberInputColors()
                        )

                        Text(
                            "${contentInput.length} / ${state.smsMaxLen} chars",
                            color = CyberColors.TextMuted,
                            fontSize = 12.5.sp
                        )

                        GradientActionButton(
                            text = if (state.isSendingSms) "Sending SMS..." else "Send SMS",
                            icon = Icons.Rounded.Send,
                            colors = listOf(CyberColors.PrimaryDark, CyberColors.Primary),
                            enabled = !state.isSendingSms,
                            onClick = {
                                onSendSms(phoneInput, contentInput) {
                                    contentInput = ""
                                    onSelectTab(1)
                                }
                            }
                        )
                    }
                } else {
                    val isOutbox = tabIdx == 1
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
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(9.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Secondary.copy(alpha = 0.16f))
                            ) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = null, tint = CyberColors.Secondary, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Read All", color = CyberColors.Secondary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = { confirmClearBox = isOutbox },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Danger.copy(alpha = 0.16f))
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CyberColors.Danger, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Clear ${if (isOutbox) "Outbox" else "Inbox"}", color = CyberColors.Danger, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (items.isEmpty()) {
                        Text(
                            text = "No SMS messages in ${if (isOutbox) "Outbox" else "Inbox"}.",
                            color = CyberColors.TextMuted,
                            fontSize = 13.5.sp,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            items.forEach { msg ->
                                val unread = !isOutbox && !msg.read
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (unread) CyberColors.Primary.copy(alpha = 0.06f) else CyberColors.BgInner)
                                        .border(
                                            1.dp,
                                            if (unread) CyberColors.Primary.copy(alpha = 0.35f) else CyberColors.BorderSubtle,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            readingMsg = msg to isOutbox
                                            if (unread) onMarkRead(msg.index)
                                        }
                                        .padding(13.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            if (unread) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(CyberColors.Primary.copy(alpha = 0.18f))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text("NEW", color = CyberColors.Primary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                                }
                                            }
                                            Text(
                                                text = msg.number,
                                                color = CyberColors.TextMain,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(msg.datetime, color = CyberColors.TextMuted, fontSize = 11.5.sp, softWrap = false)
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = msg.content.replace(Regex("\\s+"), " "),
                                        color = if (unread) Color.White else CyberColors.TextSecondary,
                                        fontSize = 13.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Page $page of $totalPages ($total msgs)", color = CyberColors.TextMuted, fontSize = 12.5.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onFetchBox(isOutbox, page - 1) },
                                enabled = page > 1,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(9.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyberColors.BgCardElevated)
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = CyberColors.TextMain, modifier = Modifier.size(18.dp))
                                Text("Prev", color = CyberColors.TextMain, fontSize = 12.5.sp)
                            }
                            Button(
                                onClick = { onFetchBox(isOutbox, page + 1) },
                                enabled = page < totalPages,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(9.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyberColors.BgCardElevated)
                            ) {
                                Text("Next", color = CyberColors.TextMain, fontSize = 12.5.sp)
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = CyberColors.TextMain, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    readingMsg?.let { (msg, isOutbox) ->
        AlertDialog(
            onDismissRequest = { readingMsg = null },
            containerColor = CyberColors.BgCard,
            title = {
                Column {
                    Text(
                        text = if (isOutbox) "To: ${msg.number}" else "From: ${msg.number}",
                        color = CyberColors.Primary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${if (isOutbox) "Outbox" else "Inbox"} · ${msg.datetime}",
                        color = CyberColors.TextMuted,
                        fontSize = 12.sp
                    )
                }
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(CyberColors.BgMain)
                        .border(1.dp, CyberColors.Border, RoundedCornerShape(11.dp))
                        .padding(13.dp)
                ) {
                    Text(msg.content, color = CyberColors.TextMain, fontSize = 14.sp, lineHeight = 21.sp)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { clipboard.setText(AnnotatedString(msg.content)) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = CyberColors.Primary, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy", color = CyberColors.Primary, fontSize = 13.5.sp)
                    }
                    if (!isOutbox) {
                        TextButton(onClick = {
                            phoneInput = msg.number
                            onSelectTab(2)
                            readingMsg = null
                        }) {
                            Icon(Icons.Rounded.Reply, contentDescription = null, tint = CyberColors.Secondary, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reply", color = CyberColors.Secondary, fontSize = 13.5.sp)
                        }
                    }
                    TextButton(onClick = {
                        onDeleteSms(msg.index, isOutbox)
                        readingMsg = null
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CyberColors.Danger, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete", color = CyberColors.Danger, fontSize = 13.5.sp)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { readingMsg = null }) {
                    Text("Close", color = CyberColors.TextMuted, fontSize = 13.5.sp)
                }
            }
        )
    }

    confirmClearBox?.let { isOutbox ->
        AlertDialog(
            onDismissRequest = { confirmClearBox = null },
            containerColor = CyberColors.BgCard,
            title = { Text("Clear ${if (isOutbox) "Outbox" else "Inbox"}?", color = CyberColors.Danger, fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = { Text("Delete ALL messages in ${if (isOutbox) "Outbox" else "Inbox"}?", color = CyberColors.TextMain, fontSize = 14.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSms("DELETE ALL", isOutbox)
                        confirmClearBox = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.DangerDark)
                ) { Text("Delete All", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearBox = null }) { Text("Cancel", color = CyberColors.TextMuted, fontSize = 14.sp) }
            }
        )
    }
}
