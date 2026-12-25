package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.BannerType
import com.example.domain.StatusBanner
import com.example.ui.theme.RoadTripTheme

@Composable
fun StatusBannerCard(
    banner: StatusBanner?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RoadTripTheme.colors

    AnimatedVisibility(
        visible = banner != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        if (banner != null) {
            val (bgColor, borderColor, textColor, iconTint, icon) = when (banner.type) {
                BannerType.INFO -> BannerStyle(
                    colors.infoBg,
                    colors.infoBorder,
                    colors.infoText,
                    colors.accent,
                    Icons.Rounded.Info
                )
                BannerType.ERROR -> BannerStyle(
                    colors.hazardBg,
                    colors.hazardBorder,
                    colors.hazardText,
                    colors.hazardText,
                    Icons.Rounded.WarningAmber
                )
                BannerType.SUCCESS -> BannerStyle(
                    colors.clearBg,
                    colors.clearBorder,
                    colors.clearText,
                    colors.clearText,
                    Icons.Rounded.CheckCircle
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("status_banner")
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                    .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = banner.message,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = textColor,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_status_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_banner),
                        tint = colors.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private data class BannerStyle(
    val bg: Color,
    val border: Color,
    val text: Color,
    val iconTint: Color,
    val icon: ImageVector
)
