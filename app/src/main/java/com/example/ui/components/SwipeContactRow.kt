package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Contact
import com.example.data.model.ContactLabel
import com.example.domain.FormatUtils
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.MotionTokens
import com.example.ui.util.ActionIntents
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

enum class SegmentPosition { SINGLE, FIRST, MIDDLE, LAST }

fun segmentedShape(position: SegmentPosition): Shape = when (position) {
    SegmentPosition.SINGLE -> RoundedCornerShape(24.dp)
    SegmentPosition.FIRST -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    SegmentPosition.LAST -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    SegmentPosition.MIDDLE -> RoundedCornerShape(6.dp)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SwipeContactRow(
    contact: Contact,
    labels: List<ContactLabel>,
    selected: Boolean,
    active: Boolean,
    selectionMode: Boolean,
    compact: Boolean = false,
    position: SegmentPosition,
    onSelectToggle: () -> Unit,
    onOpen: () -> Unit,
    onToggleStar: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val maxRevealPx = with(density) { 132.dp.toPx() }
    val snapThresholdPx = with(density) { 54.dp.toPx() }
    val offsetX = remember(contact.id) { Animatable(0f) }
    var crossedThreshold by remember(contact.id) { mutableStateOf(false) }

    val shape = segmentedShape(position)
    val primaryPhone = contact.phones.firstOrNull()?.value.orEmpty()
    val primaryEmail = contact.emails.firstOrNull()?.value.orEmpty()
    val subtitle = listOf(contact.jobTitle, contact.organization)
        .filter { it.isNotBlank() }
        .joinToString(" · ")
        .ifEmpty { primaryPhone.ifEmpty { primaryEmail.ifEmpty { "Tap to view details" } } }

    val rowBg = if (selected || active) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val titleColor = if (selected || active) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val subtitleColor = if (selected || active) {
        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val closeSwipe = {
        scope.launch { offsetX.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 500f)) }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        // Left reveal (swipe right): Call & Text
        if (offsetX.value > 8f) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .padding(start = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SwipeActionTile(
                    label = "Call",
                    icon = Icons.Filled.Call,
                    color = AccentGreen,
                    onClick = {
                        closeSwipe()
                        if (primaryPhone.isNotEmpty()) {
                            if (!ActionIntents.dial(context, primaryPhone)) {
                                onNotify("Dialer unavailable on this device.")
                            }
                        } else {
                            onNotify("No phone number saved for this contact.")
                        }
                    },
                )
                SwipeActionTile(
                    label = "Text",
                    icon = Icons.Outlined.Message,
                    color = MaterialTheme.colorScheme.primary,
                    onClick = {
                        closeSwipe()
                        if (primaryPhone.isNotEmpty()) {
                            if (!ActionIntents.sms(context, primaryPhone)) {
                                onNotify("Messaging app unavailable on this device.")
                            }
                        } else {
                            onNotify("No phone number saved for this contact.")
                        }
                    },
                )
            }
        }

        // Right reveal (swipe left): Email & Star
        if (offsetX.value < -8f) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SwipeActionTile(
                    label = "Email",
                    icon = Icons.Filled.Email,
                    color = AccentViolet,
                    onClick = {
                        closeSwipe()
                        if (primaryEmail.isNotEmpty()) {
                            if (!ActionIntents.email(context, primaryEmail)) {
                                onNotify("Email app unavailable on this device.")
                            }
                        } else {
                            onNotify("No email address saved for this contact.")
                        }
                    },
                )
                SwipeActionTile(
                    label = if (contact.starred) "Unstar" else "Star",
                    icon = if (contact.starred) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    color = AccentAmber,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleStar()
                        closeSwipe()
                    },
                )
            }
        }

        // Foreground contact row
        Surface(
            color = rowBg,
            shape = shape,
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .pointerInput(contact.id) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            crossedThreshold = false
                            scope.launch {
                                val target = when {
                                    offsetX.value > snapThresholdPx -> maxRevealPx
                                    offsetX.value < -snapThresholdPx -> -maxRevealPx
                                    else -> 0f
                                }
                                offsetX.animateTo(target, spring(dampingRatio = 0.8f, stiffness = 500f))
                            }
                        },
                        onDragCancel = {
                            crossedThreshold = false
                            scope.launch { offsetX.animateTo(0f, spring()) }
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            scope.launch {
                                val next = (offsetX.value + dragAmount).coerceIn(-maxRevealPx, maxRevealPx)
                                val nowCrossed = abs(next) >= snapThresholdPx
                                if (nowCrossed && !crossedThreshold) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                crossedThreshold = nowCrossed
                                offsetX.snapTo(next)
                            }
                        },
                    )
                }
                .combinedClickable(
                    onClick = {
                        if (offsetX.value != 0f) {
                            closeSwipe()
                        } else if (selectionMode) {
                            onSelectToggle()
                        } else {
                            onOpen()
                        }
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSelectToggle()
                    },
                )
                .testTag("contact_row_${contact.id}"),
        ) {
            val rowMinHeight = if (compact) 52.dp else 66.dp
            val rowVertPad = if (compact) 6.dp else 10.dp
            val avatarSize = if (compact) 36.dp else 42.dp
            val firstLabel = remember(labels, contact.labelIds) {
                labels.firstOrNull { it.id in contact.labelIds }
            }

            // Smooth Avatar <-> Checkmark Morph (scale + rotationY)
            val flipRotation by animateFloatAsState(
                targetValue = if (selected) 180f else 0f,
                animationSpec = tween(durationMillis = MotionTokens.MICRO_MS + 60, easing = MotionTokens.EmphasizedDecelerate),
                label = "avatar_flip",
            )
            val badgeScale by animateFloatAsState(
                targetValue = if (selected) 1.0f else if (selectionMode) 0.92f else 1.0f,
                animationSpec = tween(durationMillis = MotionTokens.MICRO_MS, easing = MotionTokens.Standard),
                label = "avatar_scale",
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = rowMinHeight)
                    .padding(horizontal = 12.dp, vertical = rowVertPad),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Avatar / Selection Checkbox Morph (48dp touch target)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectToggle()
                        }
                        .graphicsLayer {
                            rotationY = flipRotation
                            scaleX = badgeScale
                            scaleY = badgeScale
                            cameraDistance = 12f * density.density
                        }
                        .testTag("select_contact_${contact.id}"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (flipRotation > 90f) {
                        // Reverse side: solid primary check circle (mirrored horizontally so icon faces upright)
                        Box(
                            modifier = Modifier
                                .size(avatarSize)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary)
                                .graphicsLayer { rotationY = 180f },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else if (selectionMode) {
                        Box(
                            modifier = Modifier
                                .size(avatarSize)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = 2.dp,
                                    color = MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(14.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            ContactAvatar(contact = contact, size = avatarSize - 6.dp)
                        }
                    } else {
                        ContactAvatar(contact = contact, size = avatarSize)
                    }
                }

                Spacer(Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = FormatUtils.getDisplayName(contact),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = if (compact) 14.sp else 15.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (!compact && firstLabel != null && !selectionMode) {
                            Surface(
                                color = if (selected || active) {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = firstLabel.name,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (contact.starred) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "Favorite",
                        tint = if (selected || active) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SwipeActionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onClick: () -> Unit,
) {
    Surface(
        color = color,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(56.dp)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
            )
        }
    }
}
