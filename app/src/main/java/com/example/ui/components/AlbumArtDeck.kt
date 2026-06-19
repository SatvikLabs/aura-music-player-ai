package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.rotate
import coil.compose.AsyncImage
import com.example.data.Track
import com.example.util.AuraPalette
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AlbumArtDeck(
    track: Track,
    isPlaying: Boolean,
    palette: AuraPalette,
    modifier: Modifier = Modifier
) {
    // Rotation animation
    val infiniteTransition = rememberInfiniteTransition(label = "rotation")
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle"
    )

    // Pulsing/scaling animation for playback heartbeat
    val pulsingScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val currentRotation = if (isPlaying) rotationAngle else 0f
    val currentScale = if (isPlaying) pulsingScale else 1f

    val context = androidx.compose.ui.platform.LocalContext.current
    val albumArtModel = androidx.compose.runtime.remember(track) {
        val cacheFile = java.io.File(context.cacheDir, "album_art_${track.id}.jpg")
        if (cacheFile.exists()) {
            cacheFile
        } else if (track.albumId != null && track.albumId > 0L) {
            android.content.ContentUris.withAppendedId(
                android.net.Uri.parse("content://media/external/audio/albumart"),
                track.albumId
            )
        } else {
            null
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF131317))
            .border(2.dp, palette.neonAccent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            .padding(12.dp)
            .testTag("album_art_deck"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left portion: Technical Retro Dial status readings
        Column(
            modifier = Modifier.weight(0.35f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "AURA DECK [S1]",
                color = palette.neonAccent,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )

            TechnicalGauge(label = "IEM COMPATIBLE", status = "IMPEDANCE: 16Ω", color = palette.neonAccent)
            TechnicalGauge(label = "DAC CONVERSION", status = "MQA BYPASS", color = palette.secondaryAccent)
            TechnicalGauge(label = "FILTER COEFFICIENTS", status = "SHARP ROLL-OFF", color = palette.neonAccent)

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "OFFLINE FLAC SOURCE",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        // Right portion: Spinning interactive custom procedural disk canvas
        Box(
            modifier = Modifier
                .weight(0.65f)
                .fillMaxHeight()
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(140.dp)
                    .aspectRatio(1f)
                    .testTag("spinning_disc")
            ) {
                val center = size.width / 2f
                val radius = (size.width / 2f) * currentScale

                // 1. Draw outer black metallic edge and ridges of the Hi-Fi music plate
                drawCircle(
                    color = Color(0xFF070709),
                    radius = radius
                )
                drawCircle(
                    color = palette.darkBackground,
                    radius = radius * 0.98f
                )

                // Grooves (tracks) inside vinyl plate
                for (groove in listOf(0.9f, 0.82f, 0.74f, 0.66f)) {
                    drawCircle(
                        color = palette.neonAccent.copy(alpha = 0.15f),
                        radius = radius * groove,
                        style = Stroke(width = 1f)
                    )
                }

                // Let's draw rotating custom elements inside!
                rotate(degrees = currentRotation, pivot = Offset(center, center)) {
                    // Draw specialized patterns per song
                    when (track.id) {
                        1 -> {
                            // Cosmic Space orbits
                            for (rMult in listOf(0.45f, 0.58f)) {
                                drawCircle(
                                    color = palette.neonAccent,
                                    radius = radius * rMult,
                                    style = Stroke(width = 2.5f)
                                )
                            }
                            // Planets / orbital dots
                            val angles = listOf(0.0, 120.0, 240.0)
                            for (ang in angles) {
                                val radAng = Math.toRadians(ang)
                                val px = center + cos(radAng).toFloat() * (radius * 0.45f)
                                val py = center + sin(radAng).toFloat() * (radius * 0.45f)
                                drawCircle(
                                    color = palette.secondaryAccent,
                                    radius = 7f,
                                    center = Offset(px, py)
                                )
                            }
                        }
                        2 -> {
                            // Cyber Eye Crosshair style
                            drawRect(
                                color = palette.neonAccent,
                                topLeft = Offset(center - (radius * 0.4f), center - (radius * 0.4f)),
                                size = Size(radius * 0.8f, radius * 0.8f),
                                style = Stroke(width = 3.5f)
                            )
                            // Draw diagonal line crosshairs
                            drawLine(
                                color = palette.secondaryAccent,
                                start = Offset(center - radius * 0.5f, center),
                                end = Offset(center + radius * 0.5f, center),
                                strokeWidth = 2f
                            )
                            drawLine(
                                color = palette.secondaryAccent,
                                start = Offset(center, center - radius * 0.5f),
                                end = Offset(center, center + radius * 0.5f),
                                strokeWidth = 2f
                            )
                            drawCircle(
                                color = palette.neonAccent,
                                radius = radius * 0.18f
                            )
                        }
                        3 -> {
                            // Oscilloscope circle segments
                            val numSlices = 16
                            for (i in 0 until numSlices) {
                                val sliceAng = i * (360f / numSlices)
                                val rad = Math.toRadians(sliceAng.toDouble())
                                val startX = center + cos(rad).toFloat() * (radius * 0.35f)
                                val startY = center + sin(rad).toFloat() * (radius * 0.35f)
                                // Oscillating outer amplitude length
                                val amp = if (isPlaying) 0.58f else 0.48f
                                val endX = center + cos(rad).toFloat() * (radius * amp)
                                val endY = center + sin(rad).toFloat() * (radius * amp)

                                drawLine(
                                    color = palette.neonAccent,
                                    start = Offset(startX, startY),
                                    end = Offset(endX, endY),
                                    strokeWidth = 3.5f
                                )
                            }
                        }
                        4 -> {
                            // Atomic Red Octagon shape
                            val path = Path()
                            val points = 8
                            for (p in 0 until points) {
                                val rad = Math.toRadians((p * (360.0 / points)))
                                val px = center + cos(rad).toFloat() * (radius * 0.55f)
                                val py = center + sin(rad).toFloat() * (radius * 0.55f)
                                if (p == 0) {
                                    path.moveTo(px, py)
                                } else {
                                    path.lineTo(px, py)
                                }
                            }
                            path.close()
                            drawPath(
                                path = path,
                                color = palette.neonAccent,
                                style = Stroke(width = 3f)
                            )
                            drawCircle(
                                color = palette.secondaryAccent,
                                radius = radius * 0.22f
                            )
                        }
                        5 -> {
                            // Hypnotic Double Spiral rings
                            for (i in 0 until 90 step 3) {
                                val rad = Math.toRadians(i * 4.0)
                                val r = radius * 0.05f + (i * 0.0055f * radius)
                                val px = center + cos(rad).toFloat() * r
                                val py = center + sin(rad).toFloat() * r
                                drawCircle(
                                    color = palette.neonAccent,
                                    radius = 3.5f,
                                    center = Offset(px, py)
                                )
                            }
                        }
                        else -> {
                            // Sunset Grid
                            drawCircle(
                                color = palette.secondaryAccent.copy(alpha = 0.8f),
                                radius = radius * 0.45f
                            )
                            // Grid horizontal lines
                            for (lineY in listOf(-0.3f, -0.1f, 0.1f, 0.3f)) {
                                val offsetHeight = center + radius * lineY
                                drawLine(
                                    color = palette.neonAccent,
                                    start = Offset(center - radius * 0.4f, offsetHeight),
                                    end = Offset(center + radius * 0.4f, offsetHeight),
                                    strokeWidth = 2f
                                )
                            }
                        }
                    }
                }

                // Center hub screw/spindle lock
                drawCircle(
                    color = Color.Black,
                    radius = radius * 0.12f
                )
                drawCircle(
                    color = Color(0xFF8E8E93), // metallic gray core
                    radius = radius * 0.06f
                )
            }

            // Spinner center artwork overlay!
            if (albumArtModel != null) {
                AsyncImage(
                    model = albumArtModel,
                    contentDescription = "Album artwork center sticker",
                    modifier = Modifier
                        .size(80.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .rotate(currentRotation)
                        .border(1.5.dp, palette.neonAccent.copy(alpha = 0.7f), androidx.compose.foundation.shape.CircleShape),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            }
        }
    }
}

@Composable
fun TechnicalGauge(label: String, status: String, color: Color) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.61f),
            fontSize = 7.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = status,
            color = color,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        // Simulated green/orange micro led bar
        Box(
            modifier = Modifier
                .width(55.dp)
                .height(4.dp)
                .background(Color.Black)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.7f)
                    .background(color)
            )
        }
    }
}
