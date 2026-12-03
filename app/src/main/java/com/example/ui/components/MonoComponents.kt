package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.DayActivity
import com.example.domain.model.ItemType
import com.example.domain.model.PlatformType
import com.example.domain.model.SavedItem
import com.example.ui.theme.MonoTheme
import com.example.ui.theme.TintAmber
import com.example.ui.theme.TintBlue
import com.example.ui.theme.TintCoral
import com.example.ui.theme.TintCyan
import com.example.ui.theme.TintEmerald
import com.example.ui.theme.TintNeutral
import com.example.ui.theme.TintOrange
import com.example.ui.theme.TintPink
import com.example.ui.theme.TintViolet
import java.io.File

@Composable
fun MonoBrandMark(size: Dp = 32.dp) {
    Image(
        painter = painterResource(id = R.drawable.img_launcher_emblem),
        contentDescription = "Mono Save emblem",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f)),
    )
}

fun resolvePlatformVisual(platform: PlatformType): Pair<ImageVector, Color> = when (platform) {
    PlatformType.YOUTUBE -> Icons.Filled.PlayCircleFilled to TintCoral
    PlatformType.TIKTOK -> Icons.Filled.MusicNote to TintCyan
    PlatformType.INSTAGRAM -> Icons.Filled.CameraAlt to TintPink
    PlatformType.FACEBOOK -> Icons.Filled.Forum to TintBlue
    PlatformType.REDDIT -> Icons.Filled.Forum to TintOrange
    PlatformType.X -> Icons.Filled.Language to TintNeutral
    PlatformType.PINTEREST -> Icons.Filled.CollectionsBookmark to TintCoral
    PlatformType.WEBSITE -> Icons.Filled.Language to TintBlue
    PlatformType.DEVICE -> Icons.Filled.Image to TintViolet
}

fun resolveCollectionVisual(iconKey: String, colorKey: String): Pair<ImageVector, Color> {
    val icon = when (iconKey) {
        "inbox" -> Icons.Filled.Inbox
        "star" -> Icons.Filled.Star
        "book" -> Icons.AutoMirrored.Filled.Article
        "play" -> Icons.Filled.PlayCircleFilled
        "image" -> Icons.Filled.Image
        "archive" -> Icons.Filled.Archive
        "video" -> Icons.Filled.Videocam
        "food" -> Icons.Filled.Restaurant
        "clock" -> Icons.Filled.Schedule
        "history" -> Icons.Filled.History
        "unsorted" -> Icons.Filled.AutoAwesome
        "gaming" -> Icons.Filled.SportsEsports
        "travel" -> Icons.Filled.TravelExplore
        "tech" -> Icons.Filled.Memory
        "memes" -> Icons.Filled.Mood
        "lock" -> Icons.Filled.Lock
        else -> Icons.Filled.Folder
    }
    val tint = when (colorKey) {
        "amber" -> TintAmber
        "emerald" -> TintEmerald
        "coral" -> TintCoral
        "violet" -> TintViolet
        "orange" -> TintOrange
        "blue" -> TintBlue
        "cyan" -> TintCyan
        "pink" -> TintPink
        "neutral" -> TintNeutral
        else -> Color(0xFFB8A9FF)
    }
    return icon to tint
}

@Composable
fun ItemThumbnail(
    item: SavedItem,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
) {
    val colors = MonoTheme.colors
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.secondarySurface),
        contentAlignment = Alignment.Center,
    ) {
        if (item.isLockedRedacted) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.accentContainer.copy(alpha = 0.6f)),
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Private locked item",
                    tint = colors.accent,
                    modifier = Modifier.size(28.dp),
                )
            }
        } else {
            val localFile = item.thumbnailPath?.let { File(it) }?.takeIf { it.exists() }
            val model: Any? = localFile ?: item.mediaUri
            if (model != null) {
                AsyncImage(
                    model = model,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                val (pIcon, pColor) = resolvePlatformVisual(item.platform)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(colors.secondarySurface, colors.elevatedSurface),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = pIcon,
                        contentDescription = null,
                        tint = pColor.copy(alpha = 0.85f),
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
        }

        if (item.itemType == ItemType.SCREEN_RECORDING && !item.isLockedRedacted) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.75f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = Formatters.duration(item.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SavedItemGridCard(
    item: SavedItem,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    onToggleArchive: () -> Unit = {},
    onDelete: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MonoTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }
    val (platformIcon, platformColor) = resolvePlatformVisual(item.platform)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("saved_item_card_${item.id}"),
        shape = RoundedCornerShape(18.dp),
        color = colors.primarySurface,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) colors.accent else colors.border,
        ),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .padding(6.dp),
            ) {
                ItemThumbnail(
                    item = item,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 13.dp,
                )

                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Selected",
                        tint = colors.accent,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .size(22.dp)
                            .background(colors.background, CircleShape),
                    )
                } else {
                    Surface(
                        onClick = onToggleFavorite,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(30.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (item.isFavorite) Icons.Filled.Star else Icons.Filled.Bookmark,
                                contentDescription = "Favorite",
                                tint = if (item.isFavorite) TintAmber else Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = platformIcon,
                        contentDescription = null,
                        tint = platformColor,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "${item.platform.displayName} • ${Formatters.relativeTime(item.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.primaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "More options",
                                tint = colors.secondaryText,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (item.isFavorite) "Remove Favorite" else "Add to Favorites") },
                                onClick = {
                                    menuExpanded = false
                                    onToggleFavorite()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(if (item.isArchived) "Unarchive" else "Archive") },
                                onClick = {
                                    menuExpanded = false
                                    onToggleArchive()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Delete", color = TintCoral) },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SavedItemRowCard(
    item: SavedItem,
    isSelected: Boolean = false,
    compact: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    onToggleArchive: () -> Unit = {},
    onDelete: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MonoTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }
    val (platformIcon, platformColor) = resolvePlatformVisual(item.platform)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("saved_item_row_${item.id}"),
        shape = RoundedCornerShape(16.dp),
        color = colors.primarySurface,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) colors.accent else colors.border,
        ),
    ) {
        Row(
            modifier = Modifier.padding(if (compact) 10.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!compact) {
                ItemThumbnail(
                    item = item,
                    modifier = Modifier.size(width = 76.dp, height = 56.dp),
                    cornerRadius = 11.dp,
                )
                Spacer(Modifier.width(12.dp))
            } else {
                Icon(
                    imageVector = platformIcon,
                    contentDescription = null,
                    tint = platformColor,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.primaryText,
                    maxLines = if (compact) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!compact) {
                        Icon(
                            imageVector = platformIcon,
                            contentDescription = null,
                            tint = platformColor,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                    }
                    val subtitle = buildString {
                        append(Formatters.relativeTime(item.createdAt))
                        append(" • ")
                        append(
                            when (item.itemType) {
                                ItemType.SCREENSHOT -> "Screenshot"
                                ItemType.SCREEN_RECORDING -> "Recording"
                                ItemType.LINK -> item.platform.displayName
                            },
                        )
                        if (item.category != "Unsorted") {
                            append(" • ").append(item.category)
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (item.isPinned) {
                Icon(
                    imageVector = Icons.Filled.PushPin,
                    contentDescription = "Pinned",
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp).padding(end = 2.dp),
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Selected",
                    tint = colors.accent,
                    modifier = Modifier.size(22.dp),
                )
            } else {
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Options",
                            tint = colors.secondaryText,
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (item.isFavorite) "Remove Favorite" else "Favorite") },
                            onClick = {
                                menuExpanded = false
                                onToggleFavorite()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(if (item.isArchived) "Unarchive" else "Archive") },
                            onClick = {
                                menuExpanded = false
                                onToggleArchive()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = TintCoral) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WeeklyActivityBarChart(
    activity: List<DayActivity>,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 110.dp,
) {
    val colors = MonoTheme.colors
    val maxVal = (activity.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight),
        ) {
            if (activity.isEmpty()) return@Canvas
            val barCount = activity.size
            val slotWidth = size.width / barCount
            val barWidth = (slotWidth * 0.42f).coerceAtMost(24.dp.toPx())
            val maxBarHeight = size.height - 8.dp.toPx()

            activity.forEachIndexed { index, day ->
                val ratio = day.count.toFloat() / maxVal.toFloat()
                val barHeight = (maxBarHeight * ratio).coerceAtLeast(8.dp.toPx())
                val left = index * slotWidth + (slotWidth - barWidth) / 2f
                val top = size.height - barHeight

                val brush = Brush.verticalGradient(
                    colors = if (day.count > 0) {
                        listOf(colors.accentBright, colors.accent.copy(alpha = 0.65f))
                    } else {
                        listOf(colors.elevatedSurface, colors.secondarySurface)
                    },
                    startY = top,
                    endY = size.height,
                )
                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            activity.forEach { day ->
                Text(
                    text = day.dayLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MonoTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.primarySurface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.accentContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.primaryText,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.secondaryText,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
                    ),
                ) {
                    Text(actionLabel, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun OverlaySavedItemCard(
    item: SavedItem,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MonoTheme.colors
    val (platformIcon, platformColor) = resolvePlatformVisual(item.platform)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("overlay_item_card_${item.id}"),
        shape = RoundedCornerShape(18.dp),
        color = colors.primarySurface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            ItemThumbnail(
                item = item,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 18.dp,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.42f to Color.Black.copy(alpha = 0.25f),
                            1.0f to Color.Black.copy(alpha = 0.90f),
                        ),
                    ),
            )
            Surface(
                onClick = onToggleFavorite,
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.50f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(28.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (item.isFavorite) Icons.Filled.Star else Icons.Filled.Bookmark,
                        contentDescription = "Favorite",
                        tint = if (item.isFavorite) TintAmber else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(platformIcon, null, tint = platformColor, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = Formatters.relativeTime(item.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun MonoFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MonoTheme.colors
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) colors.accent else colors.secondarySurface,
        border = if (selected) null else BorderStroke(1.dp, colors.border),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.onAccent else colors.primaryText,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
        )
    }
}
