package com.example.potioncalc.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.potioncalc.R
import com.example.potioncalc.ui.theme.Cream
import com.example.potioncalc.ui.theme.Ink
import com.example.potioncalc.ui.theme.LineDark
import com.example.potioncalc.ui.theme.OnAccent
import com.example.potioncalc.ui.theme.PaperDark
import com.example.potioncalc.ui.theme.Red

/** Иконки предметов из официального сервиса рендера Albion */
fun itemIconUrl(itemId: String, size: Int = 128) = "https://render.albiononline.com/v1/item/$itemId.png?size=$size"

@Composable
fun ItemIcon(itemId: String, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    Box(
        modifier.size(size).clip(RoundedCornerShape(10.dp)).background(PaperDark),
        contentAlignment = Alignment.Center,
    ) {
        // Если сети нет или иконка не найдена, остаётся аккуратная пустая подложка.
        AsyncImage(model = itemIconUrl(itemId), contentDescription = null, modifier = Modifier.size(size).padding(2.dp))
    }
}

@Composable
fun TierBadge(tier: Int, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(6.dp)).background(Ink).padding(horizontal = 6.dp, vertical = 1.dp)) {
        Text(stringResource(R.string.tier_n, tier), style = MaterialTheme.typography.labelSmall, color = Cream, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Tag(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
}

/** Чип фильтра: [dark] — для тёмного фона экранов, иначе для светлых карточек и листов. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppFilterChip(selected: Boolean, onClick: () -> Unit, label: String, modifier: Modifier = Modifier, dark: Boolean = false) {
    if (dark) {
        FilterChip(
            selected = selected, onClick = onClick, modifier = modifier, label = { Text(label) },
            colors = FilterChipDefaults.filterChipColors(
                containerColor = Color.Transparent, labelColor = Cream,
                selectedContainerColor = Red, selectedLabelColor = OnAccent,
            ),
            border = FilterChipDefaults.filterChipBorder(
                enabled = true, selected = selected, borderColor = LineDark, selectedBorderColor = Red,
            ),
        )
    } else {
        FilterChip(selected = selected, onClick = onClick, modifier = modifier, label = { Text(label) })
    }
}
