package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.Contact
import com.example.domain.FormatUtils
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.parseHexColor

enum class AvatarShape { CIRCLE, SQUIRCLE }

private fun resolveBundledDrawable(photoUrl: String): Int? = when (photoUrl) {
    "res:avatar_elena_rostova" -> R.drawable.avatar_elena_rostova
    "res:avatar_marcus_chen" -> R.drawable.avatar_marcus_chen
    "res:avatar_amara_okafor" -> R.drawable.avatar_amara_okafor
    "res:avatar_julian_weber" -> R.drawable.avatar_julian_weber
    else -> null
}

@Composable
fun ContactAvatar(
    contact: Contact,
    size: Dp = 42.dp,
    avatarShape: AvatarShape = AvatarShape.CIRCLE,
    modifier: Modifier = Modifier,
) {
    AvatarView(
        name = FormatUtils.getDisplayName(contact),
        initials = FormatUtils.getInitials(contact),
        colorHex = contact.avatarColor,
        photoUrl = contact.photoUrl,
        size = size,
        avatarShape = avatarShape,
        modifier = modifier,
    )
}

@Composable
fun AvatarView(
    name: String,
    initials: String,
    colorHex: String,
    photoUrl: String = "",
    size: Dp = 42.dp,
    avatarShape: AvatarShape = AvatarShape.CIRCLE,
    modifier: Modifier = Modifier,
) {
    val shape: Shape = if (avatarShape == AvatarShape.SQUIRCLE) {
        val radius = when {
            size >= 110.dp -> 40.dp
            size >= 80.dp -> 28.dp
            size >= 52.dp -> 18.dp
            size >= 38.dp -> 14.dp
            else -> 10.dp
        }
        RoundedCornerShape(radius)
    } else {
        CircleShape
    }

    val fontSize = when {
        size >= 110.dp -> 42.sp
        size >= 80.dp -> 28.sp
        size >= 52.dp -> 18.sp
        size >= 38.dp -> 14.sp
        else -> 11.sp
    }

    val bundledRes = resolveBundledDrawable(photoUrl)
    val fallbackPalette = listOf(
        "#0B57D0", "#0F766E", "#146C2E", "#B06000", "#6D28D9", "#BE185D", "#0369A1", "#374151",
    )
    val deterministicHex = fallbackPalette[kotlin.math.abs(name.hashCode()) % fallbackPalette.size]
    val resolvedHex = colorHex.ifBlank { deterministicHex }
    val bgColor = parseHexColor(resolvedHex, MaterialTheme.colorScheme.primary)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(if (bundledRes != null || photoUrl.isNotBlank()) Color.Transparent else bgColor),
        contentAlignment = Alignment.Center,
    ) {
        when {
            bundledRes != null -> {
                Image(
                    painter = painterResource(bundledRes),
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            photoUrl.isNotBlank() -> {
                // Decode bounded by the avatar's on-screen size instead of full-resolution.
                val context = LocalContext.current
                val density = LocalDensity.current.density
                val avatarRequest =
                    remember(photoUrl, size, density) {
                        val sizePx = (size.value * density).toInt().coerceAtLeast(96)
                        ImageRequest.Builder(context)
                            .data(photoUrl)
                            .size(sizePx)
                            .crossfade(true)
                            .build()
                    }
                AsyncImage(
                    model = avatarRequest,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                Text(
                    text = initials,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = fontSize,
                    color = Color.White,
                )
            }
        }
    }
}
