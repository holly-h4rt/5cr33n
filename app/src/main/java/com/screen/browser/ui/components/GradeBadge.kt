package com.screen.browser.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.screen.browser.privacy.PrivacyGrade
import com.screen.browser.ui.theme.Amber
import com.screen.browser.ui.theme.Mint
import com.screen.browser.ui.theme.Rose
import com.screen.browser.ui.theme.Sky

fun gradeColor(grade: PrivacyGrade): Color = when (grade) {
    PrivacyGrade.A -> Mint
    PrivacyGrade.B -> Sky
    PrivacyGrade.C -> Amber
    PrivacyGrade.D -> Rose
}

@Composable
fun GradeBadge(
    grade: PrivacyGrade,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = gradeColor(grade)
    Surface(
        onClick = onClick,
        modifier = modifier
            .size(38.dp)
            .testTag("privacy-grade"),
        shape = CircleShape,
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = grade.letter,
                color = color,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
