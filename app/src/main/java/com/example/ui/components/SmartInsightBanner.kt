package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.InsightKind
import com.example.domain.RouteMath
import com.example.domain.SmartInsight
import com.example.ui.theme.Amber500
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Sky400
import com.example.ui.theme.Sky500
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate950
import com.example.ui.theme.White

@Composable
fun SmartInsightBanner(
    insight: SmartInsight,
    onApplyShift: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (bgColor, borderColor) = when (insight.kind) {
        InsightKind.CLEAR_WINDOW -> Emerald500.copy(alpha = 0.12f) to Emerald500.copy(alpha = 0.35f)
        InsightKind.WAIT_IT_OUT -> Sky500.copy(alpha = 0.12f) to Sky500.copy(alpha = 0.42f)
        InsightKind.BEST_BET -> Amber500.copy(alpha = 0.12f) to Amber500.copy(alpha = 0.35f)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("smart_insight_banner")
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = insight.emoji,
                fontSize = 22.sp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = insight.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = insight.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate300
                )
            }
        }

        if (insight.waitDeltaMin != null && insight.suggestedOffsetMin != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Sky400)
                    .clickable(onClick = onApplyShift)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("apply_insight_shift_button")
            ) {
                Text(
                    text = "Shift +${RouteMath.formatDuration(insight.waitDeltaMin)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Slate950
                )
            }
        }
    }
}
