package com.tn.imagic.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tn.imagic.data.StudioStep
import com.tn.imagic.ui.theme.ImagicColors

@Composable
fun StepPillIndicator(
    currentStep: StudioStep,
    onStepSelected: (StudioStep) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(50))
            .background(ImagicColors.NavyBlue)
            .border(
                width = 1.dp,
                color = ImagicColors.OutlineSubtle,
                shape = RoundedCornerShape(50)
            )
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StudioStep.entries.forEach { step ->
            val isSelected = step == currentStep
            val isMotionStep = step == StudioStep.MOTION
            val activeBrush = if (isMotionStep) {
                Brush.horizontalGradient(listOf(ImagicColors.Gold, Color(0xFFD97706)))
            } else {
                Brush.horizontalGradient(listOf(ImagicColors.Emerald, ImagicColors.CorporateDarkGreen))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .then(
                        if (isSelected) Modifier.background(activeBrush)
                        else Modifier.background(Color.Transparent)
                    )
                    .clickable { onStepSelected(step) }
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = step.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = when {
                        isSelected && isMotionStep -> Color(0xFF1F1400)
                        isSelected -> ImagicColors.TextPrimary
                        else -> ImagicColors.TextMuted
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
