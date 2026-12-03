package com.example.nisehaplanner.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.nisehaplanner.ui.theme.EthiopicSerifFamily
import com.example.nisehaplanner.ui.theme.GoldBorder
import com.example.nisehaplanner.ui.theme.EthiopicSerifFamily
import com.example.nisehaplanner.ui.theme.GoldBorderDark
import com.example.nisehaplanner.ui.theme.LocalIsDarkTheme
import com.example.nisehaplanner.ui.theme.QuoteCardDarkBg
import com.example.nisehaplanner.ui.theme.QuoteCardLightBg

@Composable
fun QuoteCard(
    verseTextAm: String,
    verseReferenceAm: String,
    modifier: Modifier = Modifier
) {
    if (verseTextAm.isBlank()) return

    val isDark = LocalIsDarkTheme.current
    val bgColor = if (isDark) QuoteCardDarkBg.copy(alpha = 0.62f) else QuoteCardLightBg.copy(alpha = 0.78f)
    val accentColor = if (isDark) GoldBorderDark else GoldBorder
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(shape)
            .background(bgColor)
            .border(1.dp, accentColor.copy(alpha = 0.42f), shape)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(accentColor)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.FormatQuote,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = verseReferenceAm,
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "« $verseTextAm »",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = EthiopicSerifFamily
                ),
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
