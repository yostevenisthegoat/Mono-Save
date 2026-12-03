package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.domain.model.ItemType
import com.example.domain.model.PlatformType
import com.example.domain.model.SavedItem
import com.example.ui.MonoSaveUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonoFilterChip
import com.example.ui.components.SavedItemRowCard
import com.example.ui.theme.MonoTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class TimelineTypeFilter(val label: String, val type: ItemType?) {
    ALL("All", null),
    LINKS("Links", ItemType.LINK),
    SCREENSHOTS("Screenshots", ItemType.SCREENSHOT),
    RECORDINGS("Recordings", ItemType.SCREEN_RECORDING),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineScreen(
    uiState: MonoSaveUiState,
    onOpenItem: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleArchive: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MonoTheme.colors
    var selectedType by remember { mutableStateOf(TimelineTypeFilter.ALL) }
    var selectedPlatform by remember { mutableStateOf<PlatformType?>(null) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var jumpToDateMillis by remember { mutableStateOf<Long?>(null) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val filteredItems = remember(uiState.items, selectedType, selectedPlatform, selectedCategory, jumpToDateMillis) {
        uiState.items
            .filter { !it.isArchived }
            .filter { selectedType.type == null || it.itemType == selectedType.type }
            .filter { selectedPlatform == null || it.platform == selectedPlatform }
            .filter { selectedCategory == null || it.category.equals(selectedCategory, ignoreCase = true) }
            .filter { item ->
                val target = jumpToDateMillis ?: return@filter true
                item.createdAt <= target + 86_400_000L
            }
            .sortedByDescending { it.createdAt }
    }

    val groupedSections = remember(filteredItems) {
        groupByTimelineBucket(filteredItems)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.CalendarMonth,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Timeline",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.primaryText,
                modifier = Modifier.weight(1f),
            )
            if (jumpToDateMillis != null) {
                TextButton(onClick = { jumpToDateMillis = null }) {
                    Text("Clear Date")
                }
            }
            IconButton(onClick = { showDatePicker = true }) {
                Icon(Icons.Filled.CalendarMonth, contentDescription = "Jump to date", tint = colors.secondaryText)
            }
        }

        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(TimelineTypeFilter.entries) { filter ->
                MonoFilterChip(
                    label = filter.label,
                    selected = selectedType == filter,
                    onClick = { selectedType = filter },
                )
            }
            item {
                MonoFilterChip(
                    label = selectedPlatform?.displayName ?: "All Platforms",
                    selected = selectedPlatform != null,
                    onClick = {
                        val all = PlatformType.entries
                        selectedPlatform = if (selectedPlatform == null) all.first()
                        else {
                            val nextIdx = all.indexOf(selectedPlatform) + 1
                            if (nextIdx >= all.size) null else all[nextIdx]
                        }
                    },
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        if (groupedSections.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Filled.History,
                title = "Nothing on your timeline yet",
                subtitle = "Saved links, screenshots, and screen recordings will appear here grouped by date.",
            )
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                groupedSections.forEach { (bucketTitle, bucketItems) ->
                    item(key = "header_$bucketTitle") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = bucketTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.primaryText,
                            )
                        }
                    }

                    items(bucketItems, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(12.dp)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .fillMaxHeight()
                                        .background(colors.border),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Box(modifier = Modifier.weight(1f).padding(bottom = 10.dp)) {
                                SavedItemRowCard(
                                    item = item,
                                    onClick = { onOpenItem(item.id) },
                                    onToggleFavorite = { onToggleFavorite(item.id) },
                                    onToggleArchive = { onToggleArchive(item.id) },
                                    onDelete = { onDeleteItem(item.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        jumpToDateMillis = datePickerState.selectedDateMillis
                        showDatePicker = false
                        scope.launch { listState.animateScrollToItem(0) }
                    },
                ) { Text("Jump") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private fun groupByTimelineBucket(items: List<SavedItem>): List<Pair<String, List<SavedItem>>> {
    if (items.isEmpty()) return emptyList()

    val nowCal = Calendar.getInstance()
    val startOfToday = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val startOfYesterday = startOfToday - 86_400_000L
    val startOfWeek = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val startOfMonth = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val currentYear = nowCal.get(Calendar.YEAR)

    val monthFormat = SimpleDateFormat("MMMM yyyy", Locale.US)
    val yearFormat = SimpleDateFormat("yyyy", Locale.US)

    return items.groupBy { item ->
        val ts = item.createdAt
        val itemCal = Calendar.getInstance().apply { timeInMillis = ts }
        val itemYear = itemCal.get(Calendar.YEAR)
        when {
            ts >= startOfToday -> "Today"
            ts >= startOfYesterday -> "Yesterday"
            ts >= startOfWeek -> "This Week"
            ts >= startOfMonth -> "Earlier This Month"
            itemYear == currentYear -> monthFormat.format(Date(ts))
            else -> yearFormat.format(Date(ts))
        }
    }.entries.map { it.key to it.value }
}
