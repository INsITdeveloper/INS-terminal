package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.TelemetryState
import com.example.ui.theme.*

/**
 * Komponen UI dasar dengan satu bahasa desain:
 * permukaan gelap netral, garis tipis, radius kecil, aksen tunggal, tipografi tenang.
 */

@Composable
fun InsCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val base = modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(SleekSurfaceCard)
        .border(1.dp, SleekBorder, RoundedCornerShape(14.dp))
    Column(
        modifier = (if (onClick != null) base.clickable { onClick() } else base).padding(padding),
        content = content
    )
}

/** Alias lama supaya layar lain tidak perlu diubah sekaligus. */
@Composable
fun CyberCard(
    modifier: Modifier = Modifier,
    borderColor: Color = SleekBorder,
    glowEffect: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    InsCard(modifier = modifier, content = content)
}

@Composable
fun SectionLabel(text: String, trailing: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text.uppercase(),
            color = SleekTextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.4.sp,
            fontFamily = Lexend
        )
        if (trailing != null) {
            Text(
                text = trailing,
                color = SleekTextSubtle,
                fontSize = 10.sp,
                fontFamily = Mono
            )
        }
    }
}

/** Alias lama untuk judul seksi bergaya ikon. */
@Composable
fun CyberSectionTitle(
    title: String,
    icon: ImageVector,
    accentColor: Color = SleekIceBlue
) {
    Row(
        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = SleekTextSubtle, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(7.dp))
        Text(
            text = title.uppercase(),
            color = SleekTextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.4.sp,
            fontFamily = Lexend
        )
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Accent,
            contentColor = OnAccent,
            disabledContainerColor = SleekSurfaceCardElevated,
            disabledContentColor = SleekTextSubtle
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = Lexend)
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    danger: Boolean = false
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (danger) SleekCoral.copy(alpha = 0.5f) else SleekBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = SleekSurface,
            contentColor = if (danger) SleekCoral else SleekTextPrimary,
            disabledContainerColor = SleekSurface,
            disabledContentColor = SleekTextSubtle
        ),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = Lexend)
    }
}

@Composable
fun StatusDot(ok: Boolean, label: String, neutral: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(
                    when {
                        neutral -> SleekTextSubtle
                        ok -> SleekMint
                        else -> SleekAmber
                    }
                )
        )
        Spacer(Modifier.width(6.dp))
        Text(label, color = SleekTextSecondary, fontSize = 11.sp, fontFamily = Mono)
    }
}

@Composable
fun InsChip(
    text: String,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val base = Modifier
        .clip(RoundedCornerShape(999.dp))
        .background(if (selected) Accent else SleekSurface)
        .border(1.dp, if (selected) Accent else SleekBorder, RoundedCornerShape(999.dp))
        .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
        .padding(horizontal = 11.dp, vertical = 6.dp)
    Text(
        text = text,
        color = if (selected) OnAccent else SleekTextSecondary,
        fontSize = 11.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        fontFamily = Mono
    )
}

@Composable
fun SettingRow(
    title: String,
    subtitle: String? = null,
    value: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = SleekTextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, fontFamily = Lexend)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    color = SleekTextSecondary,
                    fontSize = 11.5.sp,
                    fontFamily = Lexend,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (value != null) {
            Spacer(Modifier.width(10.dp))
            Text(value, color = SleekTextSecondary, fontSize = 12.sp, fontFamily = Mono)
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        } else if (onClick != null) {
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = SleekTextSubtle, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun DividerLine() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(SleekBorder)
    )
}

/** Header ringkas: brand + status akses + aksi reset. */
@Composable
fun InsTopBar(
    accessLabel: String,
    accessOk: Boolean,
    onOpenAccess: () -> Unit,
    onResetStockClicked: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SleekBackground)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(SleekSurfaceCard)
                .border(1.dp, SleekBorder, RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(">_", color = Accent, fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "INS Terminal",
                color = SleekTextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = Lexend,
                letterSpacing = (-0.2).sp
            )
            Spacer(Modifier.height(1.dp))
            Text(
                accessLabel,
                color = if (accessOk) SleekTextSecondary else SleekAmber,
                fontSize = 10.5.sp,
                fontFamily = Mono,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = "Reset",
            color = SleekTextSecondary,
            fontSize = 12.sp,
            fontFamily = Lexend,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(SleekSurface)
                .border(1.dp, SleekBorder, RoundedCornerShape(8.dp))
                .clickable { onResetStockClicked() }
                .padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

/** Kompatibilitas: header lama tetap bisa dipanggil, tapi kini memakai InsTopBar. */
@Composable
fun CyberTopHeader(
    telemetry: TelemetryState,
    isVolatileGuard: Boolean,
    onResetStockClicked: () -> Unit
) {
    InsTopBar(
        accessLabel = telemetry.deviceModel,
        accessOk = true,
        onOpenAccess = {},
        onResetStockClicked = onResetStockClicked
    )
}
