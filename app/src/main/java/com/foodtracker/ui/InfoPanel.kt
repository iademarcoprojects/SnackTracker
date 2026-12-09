package com.foodtracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foodtracker.core.ColorParams
import com.foodtracker.core.Counts
import com.foodtracker.core.Stats
import com.foodtracker.core.shortDate
import java.time.LocalDate

/**
 * Right side of the top panel: the selected day's counts, last 7 days against the
 * 7 before, how long since the last snack / meal out, and good days this month.
 * The category swatches double as the color legend.
 */
@Composable
fun InfoPanel(
    selected: LocalDate,
    selectedCounts: Counts,
    stats: Stats,
    colors: ColorParams,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    Column(
        modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("SELECTED DAY", style = sectionTitleStyle())
        Text(shortDate(selected), color = p.headline, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        CategoryLine(Color(colors.snacks), "Snacks", selectedCounts.snacks)
        CategoryLine(Color(colors.eatingOut), "Eating out", selectedCounts.eatingOut)

        HorizontalDivider(Modifier.padding(vertical = 2.dp), color = p.border)

        // Last 7 days vs the 7 before, with an arrow showing the direction.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text("LAST 7 DAYS", style = sectionTitleStyle(), modifier = Modifier.weight(1f))
            Text("prior 7", color = p.secondary, fontSize = 13.sp)
        }
        CompareLine(Color(colors.snacks), "Snacks", stats.last7.snacks, stats.prior7.snacks)
        CompareLine(Color(colors.eatingOut), "Eating out", stats.last7.eatingOut, stats.prior7.eatingOut)

        HorizontalDivider(Modifier.padding(vertical = 2.dp), color = p.border)

        Text("SINCE LAST", style = sectionTitleStyle())
        SinceLine("Snack", stats.daysSinceSnack)
        SinceLine("Eating out", stats.daysSinceEatingOut)
        if (stats.window30 > 0) {
            Text(
                "${stats.goodDays} of ${stats.window30} days clear" +
                    if (stats.window30 == 30) " (last 30)" else "",
                color = p.secondary,
                fontSize = 14.sp,
            )
        }
    }
}

@Composable
private fun Swatch(color: Color) {
    Box(
        Modifier
            .size(12.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(color),
    )
}

@Composable
private fun CategoryLine(color: Color, label: String, count: Int) {
    val p = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Swatch(color)
        Spacer(Modifier.width(8.dp))
        Text(label, color = p.headline, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Text(count.toString(), color = p.headline, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CompareLine(color: Color, label: String, now: Int, before: Int) {
    val p = LocalPalette.current
    val arrow = when {
        now < before -> "▼"
        now > before -> "▲"
        else -> "="
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Swatch(color)
        Spacer(Modifier.width(8.dp))
        Text(label, color = p.headline, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Text("$now", color = p.headline, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(
            " $arrow",
            color = p.secondary,
            fontSize = 12.sp,
        )
        Text(
            "$before",
            color = p.secondary,
            fontSize = 16.sp,
            textAlign = TextAlign.End,
            modifier = Modifier.width(36.dp),
        )
    }
}

@Composable
private fun SinceLine(label: String, days: Int?) {
    val p = LocalPalette.current
    val value = when (days) {
        null -> "none yet"
        0 -> "today"
        1 -> "1 day"
        else -> "$days days"
    }
    Row {
        Text(label, color = p.headline, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Text(value, color = p.headline, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}
