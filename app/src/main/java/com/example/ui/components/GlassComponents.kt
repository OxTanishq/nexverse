package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.firebase.ImageEncodingUtils
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.NexBorderSubtle
import com.example.ui.theme.NexCardGlass
import com.example.ui.theme.NexCyan
import com.example.ui.theme.NexElectricViolet
import com.example.ui.theme.NexElevatedSurface
import com.example.ui.theme.NexObsidian
import com.example.ui.theme.NexPurple
import com.example.ui.theme.NexTextPrimary
import com.example.ui.theme.NexTextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AmbientAuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    val infiniteTransition = rememberInfiniteTransition(label = "aurora")
    val drift by if (reducedMotion) {
        remember { mutableFloatStateOf(0f) }
    } else {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(14000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "auroraDrift"
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NexObsidian)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(w * (0.2f + drift * 0.15f), h * 0.12f),
                    radius = w * 0.75f
                ),
                center = Offset(w * (0.2f + drift * 0.15f), h * 0.12f),
                radius = w * 0.75f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondary.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(w * (0.85f - drift * 0.15f), h * 0.68f),
                    radius = w * 0.65f
                ),
                center = Offset(w * (0.85f - drift * 0.15f), h * 0.68f),
                radius = w * 0.65f
            )
        }
        content()
    }
}

@Composable
fun NexVerseOrbitalLogo(
    modifier: Modifier = Modifier,
    symbolSize: Dp = 32.dp,
    showWordmark: Boolean = true,
    animate: Boolean = true
) {
    val reducedMotion = LocalReducedMotion.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val infinite = rememberInfiniteTransition(label = "orbitalLogo")
    val angle by if (!animate || reducedMotion) {
        remember { mutableFloatStateOf(0f) }
    } else {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(18000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbitAngle"
        )
    }

    Row(
        modifier = modifier.semantics { contentDescription = "NEXVERSE AI logo" },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(modifier = Modifier.size(symbolSize)) {
            val c = center
            val r = size.minDimension * 0.42f
            rotate(degrees = angle, pivot = c) {
                drawOval(
                    brush = Brush.linearGradient(listOf(primary, secondary)),
                    topLeft = Offset(c.x - r, c.y - r * 0.46f),
                    size = androidx.compose.ui.geometry.Size(r * 2f, r * 0.92f),
                    style = Stroke(width = size.minDimension * 0.07f, cap = StrokeCap.Round)
                )
            }
            rotate(degrees = -angle * 0.7f + 60f, pivot = c) {
                drawOval(
                    brush = Brush.linearGradient(listOf(secondary, NexElectricViolet)),
                    topLeft = Offset(c.x - r, c.y - r * 0.46f),
                    size = androidx.compose.ui.geometry.Size(r * 2f, r * 0.92f),
                    style = Stroke(width = size.minDimension * 0.06f, cap = StrokeCap.Round)
                )
            }
            val prism = Path().apply {
                moveTo(c.x, c.y - r * 0.38f)
                lineTo(c.x + r * 0.34f, c.y)
                lineTo(c.x, c.y + r * 0.38f)
                lineTo(c.x - r * 0.34f, c.y)
                close()
            }
            drawPath(
                path = prism,
                brush = Brush.linearGradient(listOf(primary, secondary))
            )
        }
        if (showWordmark) {
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "NEXVERSE",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        brush = Brush.linearGradient(listOf(NexTextPrimary, secondary))
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    highlightBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = if (highlightBorder) {
        Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(NexBorderSubtle, Color(0x0DFFFFFF))
        )
    }

    val clickableModifier = if (onClick != null) {
        Modifier.clip(shape).clickable(onClick = onClick)
    } else {
        Modifier.clip(shape)
    }

    Surface(
        modifier = modifier
            .then(clickableModifier)
            .border(width = 1.dp, brush = borderBrush, shape = shape),
        shape = shape,
        color = NexCardGlass,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun BadgePill(
    text: String,
    accentColor: Color = NexPurple,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = accentColor.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun UserAvatar(
    name: String,
    avatarBase64: String = "",
    size: Dp = 42.dp,
    isAiCharacter: Boolean = false,
    verified: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(avatarBase64) { ImageEncodingUtils.decodeBase64ToBitmap(avatarBase64) }
    val initials = remember(name) {
        name.trim().split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "NX" }
    }

    Box(modifier = modifier.size(size)) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "$name avatar",
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border(
                        1.5.dp,
                        if (isAiCharacter) NexCyan else NexPurple.copy(alpha = 0.6f),
                        CircleShape
                    ),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            if (isAiCharacter) listOf(NexCyan, NexPurple)
                            else listOf(NexPurple, NexElevatedSurface)
                        )
                    )
                    .border(1.dp, NexBorderSubtle, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.labelLarge,
                    color = NexTextPrimary
                )
            }
        }

        if (isAiCharacter || verified) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(16.dp),
                shape = CircleShape,
                color = NexObsidian
            ) {
                Icon(
                    imageVector = if (isAiCharacter) Icons.Default.SmartToy else Icons.Default.Verified,
                    contentDescription = if (isAiCharacter) "AI Character account" else "Verified creator",
                    tint = if (isAiCharacter) NexCyan else NexElectricViolet,
                    modifier = Modifier.padding(2.dp)
                )
            }
        }
    }
}

@Composable
fun SkeletonFeedCard(modifier: Modifier = Modifier) {
    val reducedMotion = LocalReducedMotion.current
    val infinite = rememberInfiniteTransition(label = "skeleton")
    val alpha by if (reducedMotion) {
        remember { mutableFloatStateOf(0.45f) }
    } else {
        infinite.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.65f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "skeletonAlpha"
        )
    }

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(NexElevatedSurface.copy(alpha = alpha))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .width(130.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(NexElevatedSurface.copy(alpha = alpha))
                )
                Box(
                    modifier = Modifier
                        .width(80.dp)
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(NexElevatedSurface.copy(alpha = alpha))
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(NexElevatedSurface.copy(alpha = alpha))
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .height(16.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(NexElevatedSurface.copy(alpha = alpha))
        )
        Spacer(modifier = Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(NexElevatedSurface.copy(alpha = alpha))
        )
    }
}

@Composable
fun Interactive3DOrbitalPreview(
    objectName: String,
    geometryStyle: String,
    primaryHex: String = "#8B5CF6",
    accentHex: String = "#06B6D4",
    modifier: Modifier = Modifier
) {
    val primaryColor = remember(primaryHex) {
        runCatching { Color(android.graphics.Color.parseColor(primaryHex)) }.getOrDefault(NexPurple)
    }
    val accentColor = remember(accentHex) {
        runCatching { Color(android.graphics.Color.parseColor(accentHex)) }.getOrDefault(NexCyan)
    }
    var yaw by remember { mutableFloatStateOf(0.6f) }
    var pitch by remember { mutableFloatStateOf(0.4f) }
    var zoom by remember { mutableFloatStateOf(1f) }

    val reducedMotion = LocalReducedMotion.current
    val infinite = rememberInfiniteTransition(label = "3dSpin")
    val autoSpin by if (reducedMotion) {
        remember { mutableFloatStateOf(0f) }
    } else {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)),
            label = "3dAngle"
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.radialGradient(
                    listOf(primaryColor.copy(alpha = 0.22f), NexObsidian)
                )
            )
            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    yaw += pan.x * 0.01f
                    pitch = (pitch + pan.y * 0.01f).coerceIn(-1.4f, 1.4f)
                    zoom = (zoom * gestureZoom).coerceIn(0.6f, 2.0f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val radius = minOf(size.width, size.height) * 0.34f * zoom
            val rotY = yaw + autoSpin

            // 3D Latitude & Longitude wireframe projection
            val rings = 6
            val segments = 20
            for (r in 1 until rings) {
                val lat = (r.toFloat() / rings) * PI - PI / 2.0
                val ringRadius = cos(lat)
                val yBase = sin(lat)
                val path = Path()
                for (s in 0..segments) {
                    val lon = (s.toFloat() / segments) * 2.0 * PI + rotY
                    val x3d = ringRadius * cos(lon)
                    val z3d = ringRadius * sin(lon)
                    val yRot = yBase * cos(pitch.toDouble()) - z3d * sin(pitch.toDouble())
                    val px = cx + (x3d * radius).toFloat()
                    val py = cy + (yRot * radius).toFloat()
                    if (s == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                drawPath(
                    path = path,
                    color = primaryColor.copy(alpha = 0.55f),
                    style = Stroke(width = 1.6f)
                )
            }

            // Meridian ribs + orbital halo
            for (m in 0 until 8) {
                val lon = (m.toFloat() / 8f) * PI + rotY
                val path = Path()
                for (s in 0..segments) {
                    val theta = (s.toFloat() / segments) * 2.0 * PI
                    val x3d = cos(theta) * cos(lon)
                    val y3d = sin(theta)
                    val z3d = cos(theta) * sin(lon)
                    val yRot = y3d * cos(pitch.toDouble()) - z3d * sin(pitch.toDouble())
                    val px = cx + (x3d * radius).toFloat()
                    val py = cy + (yRot * radius).toFloat()
                    if (s == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                drawPath(
                    path = path,
                    color = accentColor.copy(alpha = 0.45f),
                    style = Stroke(width = 1.5f)
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BadgePill(text = "3D VIEWER • DRAG & PINCH", accentColor = accentColor, icon = Icons.Default.AutoAwesome)
        }

        Text(
            text = "$objectName • $geometryStyle",
            style = MaterialTheme.typography.labelMedium,
            color = NexTextSecondary,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        )
    }
}
