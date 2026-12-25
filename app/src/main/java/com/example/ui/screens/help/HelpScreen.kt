package com.example.ui.screens.help

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.domain.model.StaticCatalogData
import com.example.ui.components.EmeraldTag
import com.example.ui.components.IbosCard
import com.example.ui.theme.AppBackground
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.JetBlack
import com.example.ui.theme.MutedSurface
import com.example.ui.theme.MutedText
import com.example.ui.theme.Obsidian
import com.example.ui.theme.SurfaceWhite

@Composable
fun HelpScreen() {
    var search by remember { mutableStateOf("") }
    var expandedIndex by remember { mutableStateOf<Int?>(0) }
    var showDeskChat by remember { mutableStateOf(false) }

    val filtered = remember(search) {
        if (search.isBlank()) StaticCatalogData.faqs
        else StaticCatalogData.faqs.filter {
            it.first.contains(search, true) || it.second.contains(search, true)
        }
    }

    if (showDeskChat) {
        OperatorDeskDialog(onDismiss = { showDeskChat = false })
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        item {
            Column {
                Text(
                    text = "OPERATOR GUIDE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.0.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MutedText
                )
                Text(
                    "Help & Support",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = JetBlack
                )
                Spacer(Modifier.height(4.dp))
                Text("Search operational guides or contact the Operator Desk.", style = MaterialTheme.typography.bodySmall, color = MutedText)
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Search FAQs...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filtered.isEmpty()) {
            item {
                IbosCard(padding = 20.dp) {
                    Text("No matching guides", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = JetBlack)
                    Spacer(Modifier.height(4.dp))
                    Text("Try searching for POS, SARS, sync, or stokvel — or open the live Operator Desk below.", style = MaterialTheme.typography.bodySmall, color = MutedText)
                }
            }
        } else {
            itemsIndexed(filtered) { idx, (q, a) ->
                val isOpen = expandedIndex == idx
                val chevronRotation by animateFloatAsState(
                    targetValue = if (isOpen) 180f else 0f,
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                    label = "faq_chevron"
                )
                IbosCard(
                    padding = 16.dp,
                    modifier = Modifier.clickable { expandedIndex = if (isOpen) null else idx }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(q, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = JetBlack, modifier = Modifier.weight(1f))
                        Icon(
                            imageVector = Icons.Default.ExpandMore,
                            contentDescription = if (isOpen) "Collapse" else "Expand",
                            tint = MutedText,
                            modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                        )
                    }
                    AnimatedVisibility(
                        visible = isOpen,
                        enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(200)),
                        exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
                    ) {
                        Text(
                            text = a,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedText,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = { showDeskChat = true },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Obsidian),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open Operator Desk Live Chat")
            }
        }

        item { Spacer(Modifier.height(92.dp)) }
    }
}

@Composable
private fun OperatorDeskDialog(onDismiss: () -> Unit) {
    val messages = remember {
        mutableStateListOf(
            "Desk" to "Hello operator. Share your question about POS settlement, sync queue, or SARS tax statements."
        )
    }
    var draft by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, BorderHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Operator Desk", style = MaterialTheme.typography.titleLarge, color = JetBlack)
                        EmeraldTag("Ticket Queue Active")
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    messages.forEach { (sender, text) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (sender == "You") Obsidian else MutedSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = text,
                                color = if (sender == "You") SurfaceWhite else JetBlack,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Type message...") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (draft.isNotBlank()) {
                                messages.add("You" to draft.trim())
                                messages.add("Desk" to "Logged for review. For instant operational advice, use the Voice Assistant in the top bar.")
                                draft = ""
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Obsidian)
                    }
                }
            }
        }
    }
}
