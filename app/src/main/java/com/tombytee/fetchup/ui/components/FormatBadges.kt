package com.tombytee.fetchup.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tombytee.fetchup.domain.model.AssetFileType
import com.tombytee.fetchup.domain.model.ChecksumStatus
import com.tombytee.fetchup.domain.model.CompatibilityRank
import com.tombytee.fetchup.domain.model.CpuArch
import com.tombytee.fetchup.ui.theme.FetchUpTheme

@Composable
fun PillBadge(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(backgroundColor)
            .padding(horizontal = 8.dp, vertical = 3.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.5.sp
            ),
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
fun CompatibilityBadge(rank: CompatibilityRank, modifier: Modifier = Modifier) {
    val colors = FetchUpTheme.colors
    val (bg, fg) = when (rank) {
        CompatibilityRank.BEST_MATCH -> colors.successSoft to colors.success
        CompatibilityRank.UNIVERSAL -> colors.accentSoft to colors.accent
        CompatibilityRank.SECONDARY_MATCH -> colors.teal.copy(alpha = 0.16f) to colors.teal
        CompatibilityRank.INCOMPATIBLE_ABI -> colors.warningSoft to colors.warning
        CompatibilityRank.OTHER_ANDROID -> colors.indigo.copy(alpha = 0.15f) to colors.indigo
        CompatibilityRank.CHECKSUM -> colors.cardSecondary to colors.labelSecondary
        CompatibilityRank.OTHER -> colors.cardSecondary to colors.labelSecondary
    }
    PillBadge(text = rank.label, backgroundColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun ArchBadge(arch: CpuArch, modifier: Modifier = Modifier) {
    if (arch == CpuArch.NOT_APPLICABLE) return
    val colors = FetchUpTheme.colors
    PillBadge(
        text = arch.shortLabel,
        backgroundColor = colors.cardSecondary,
        contentColor = colors.labelPrimary.copy(alpha = 0.8f),
        modifier = modifier
    )
}

@Composable
fun FileTypeBadge(fileType: AssetFileType, modifier: Modifier = Modifier) {
    val colors = FetchUpTheme.colors
    val (bg, fg) = when (fileType) {
        AssetFileType.APK -> colors.accentSoft to colors.accent
        AssetFileType.APKS, AssetFileType.AAB -> colors.indigo.copy(alpha = 0.14f) to colors.indigo
        AssetFileType.CHECKSUM -> colors.successSoft to colors.success
        else -> colors.cardSecondary to colors.labelSecondary
    }
    PillBadge(text = fileType.label, backgroundColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun ChecksumStatusBadge(status: ChecksumStatus, modifier: Modifier = Modifier) {
    val colors = FetchUpTheme.colors
    when (status) {
        ChecksumStatus.VERIFIED -> PillBadge(
            text = "SHA-256 Verified",
            backgroundColor = colors.successSoft,
            contentColor = colors.success,
            icon = Icons.Rounded.CheckCircle,
            modifier = modifier
        )
        ChecksumStatus.MISMATCH -> PillBadge(
            text = "Corrupted",
            backgroundColor = colors.dangerSoft,
            contentColor = colors.danger,
            icon = Icons.Rounded.ErrorOutline,
            modifier = modifier
        )
        ChecksumStatus.PENDING -> PillBadge(
            text = "SHA-256 Check",
            backgroundColor = colors.accentSoft,
            contentColor = colors.accent,
            icon = Icons.Rounded.Shield,
            modifier = modifier
        )
        ChecksumStatus.UNAVAILABLE -> PillBadge(
            text = "No Checksum",
            backgroundColor = colors.warningSoft,
            contentColor = colors.warning,
            icon = Icons.Rounded.WarningAmber,
            modifier = modifier
        )
        ChecksumStatus.NOT_CHECKED -> Unit
    }
}
