package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.SyncStatus
import com.example.ui.theme.Amber
import com.example.ui.theme.AmberBg
import com.example.ui.theme.AmberBorder
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderObsidian
import com.example.ui.theme.Emerald
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.JetBlack
import com.example.ui.theme.MutedSurface
import com.example.ui.theme.MutedText
import com.example.ui.theme.Obsidian
import com.example.ui.theme.Rose
import com.example.ui.theme.RoseBg
import com.example.ui.theme.RoseBorder
import com.example.ui.theme.SurfaceWhite
import com.example.util.QrCodeGenerator

@Composable
fun CoinsLogoBadge(
    size: Dp = 36.dp,
    iconSize: Dp = 20.dp,
    cornerRadius: Dp = 10.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Obsidian)
            .border(1.dp, BorderObsidian, RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_coins_logo),
            contentDescription = "IBOS Logo",
            tint = AmberGold,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun IbosCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    cornerRadius: Dp = 16.dp,
    containerColor: Color = SurfaceWhite,
    borderColor: Color = BorderHairline,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

@Composable
fun IbosHeroCard(
    modifier: Modifier = Modifier,
    padding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Obsidian,
        border = BorderStroke(1.dp, BorderObsidian),
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

@Composable
fun StatusTag(
    text: String,
    bgColor: Color,
    textColor: Color,
    borderColor: Color? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bgColor,
        border = borderColor?.let { BorderStroke(1.dp, it) }
    ) {
        Text(
            text = text,
            color = textColor,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.2.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun EmeraldTag(text: String, darkSurface: Boolean = false) {
    StatusTag(
        text = text,
        bgColor = if (darkSurface) Emerald.copy(alpha = 0.20f) else EmeraldBg,
        textColor = if (darkSurface) Color(0xFF34D399) else Emerald,
        borderColor = if (darkSurface) Emerald.copy(alpha = 0.45f) else EmeraldBorder
    )
}

@Composable
fun AmberTag(text: String, darkSurface: Boolean = false) {
    StatusTag(
        text = text,
        bgColor = if (darkSurface) Amber.copy(alpha = 0.22f) else AmberBg,
        textColor = if (darkSurface) AmberGold else Amber,
        borderColor = if (darkSurface) AmberGold.copy(alpha = 0.45f) else AmberBorder
    )
}

@Composable
fun RoseTag(text: String, darkSurface: Boolean = false) {
    StatusTag(
        text = text,
        bgColor = if (darkSurface) Rose.copy(alpha = 0.20f) else RoseBg,
        textColor = if (darkSurface) Color(0xFFFB7185) else Rose,
        borderColor = if (darkSurface) Rose.copy(alpha = 0.45f) else RoseBorder
    )
}

@Composable
fun SegmentedToggle(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MutedSurface)
            .border(1.dp, BorderHairline, RoundedCornerShape(12.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) SurfaceWhite else Color.Transparent)
                    .border(
                        width = if (selected) 1.dp else 0.dp,
                        color = if (selected) BorderHairline else Color.Transparent,
                        shape = RoundedCornerShape(9.dp)
                    )
                    .clickable { onSelect(idx) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) JetBlack else MutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ConnectivityPill(status: SyncStatus) {
    val (dotColor, label) = when (status) {
        SyncStatus.CONNECTED -> Emerald to "Connected"
        SyncStatus.OFFLINE -> Rose to "Offline"
        SyncStatus.SYNCING -> AmberGold to "Syncing"
        SyncStatus.DONE -> Emerald to "Synced"
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(MutedSurface)
            .border(1.dp, BorderHairline, RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .semantics { contentDescription = "Connection status: $label" }
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = JetBlack
        )
    }
}

@Composable
fun QrCodeImage(
    payload: String,
    sizeDp: Dp = 88.dp,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(payload) { QrCodeGenerator.generate(payload, 512) }
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceWhite)
            .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "QR code for $payload",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Text("QR", style = MaterialTheme.typography.labelSmall, color = MutedText)
        }
    }
}
