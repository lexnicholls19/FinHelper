package com.lexnicholls.finhelper.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexnicholls.finhelper.*
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.util.MONTH_NAMES

@Composable
fun OledCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, OLED_BORDER, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = OLED_SURFACE,
        contentColor = OLED_TEXT_PRIMARY
    ) {
        Column(content = content)
    }
}

@Composable
fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    OledCard(modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED, fontSize = 10.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = OLED_GREEN)
        }
    }
}

@Composable
fun MonthSelectorRow(
    monthLabel: String,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onPrevMonth,
            border = BorderStroke(1.dp, OLED_BORDER),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            modifier = Modifier.height(32.dp)
        ) {
            Icon(ChevronLeftIcon, contentDescription = "Anterior", tint = OLED_TEXT_PRIMARY, modifier = Modifier.size(16.dp))
        }

        Text(
            text = monthLabel,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = OLED_TEXT_PRIMARY,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(min = 120.dp, max = 170.dp)
        )

        OutlinedButton(
            onClick = onNextMonth,
            border = BorderStroke(1.dp, OLED_BORDER),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            modifier = Modifier.height(32.dp)
        ) {
            Icon(ChevronRightIcon, contentDescription = "Siguiente", tint = OLED_TEXT_PRIMARY, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun MonthSelectorRow(
    year: Int,
    month: Int,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val monthName = MONTH_NAMES.getOrElse(month - 1) { "Mes $month" }
    MonthSelectorRow(
        monthLabel = "$monthName $year",
        onPrevMonth = onPrevMonth,
        onNextMonth = onNextMonth
    )
}

@Composable
fun MonthSelectorHeader(
    year: Int,
    month: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    MonthSelectorRow(
        year = year,
        month = month,
        onPrevMonth = onPrevious,
        onNextMonth = onNext
    )
}

@Composable
fun DropdownSelector(
    label: String,
    selectedValue: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = OLED_INPUT_BG,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(selectedValue, style = MaterialTheme.typography.bodyMedium, color = OLED_TEXT_PRIMARY)
                    Icon(ChevronDownIcon, contentDescription = null, tint = OLED_TEXT_MUTED, modifier = Modifier.size(16.dp))
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .background(Color(0xFF1C1C22))
                    .border(1.dp, OLED_BORDER, RoundedCornerShape(8.dp))
            ) {
                options.forEach { opt ->
                    DropdownMenuItem(
                        text = { Text(opt, color = OLED_TEXT_PRIMARY, fontSize = 13.sp) },
                        onClick = {
                            onSelect(opt)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun PersonFilterRow(selected: String, customDisplayName: String, onSelect: (String) -> Unit) {
    val myName = customDisplayName.ifBlank { "Mi Usuario" }
    val options = listOf("Todos", myName)
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        options.distinct().forEach { option ->
            FilterChip(
                selected = selected == option,
                onClick = { onSelect(option) },
                label = { Text(option) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = OLED_SURFACE,
                    selectedLabelColor = OLED_GREEN,
                    containerColor = OLED_BG,
                    labelColor = OLED_TEXT_MUTED
                )
            )
        }
    }
}
