package com.griffith.smoothdrive.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.griffith.smoothdrive.R
import com.griffith.smoothdrive.ui.theme.BrandDeep
import com.griffith.smoothdrive.ui.theme.BrandGradient

/*
 * The Dashboard's hero card. On a green gradient it shows a "smoothness score" ring,
 * a small car driving along a moving road, and three stat chips for the week.
 *
 * The score is a simple indicator, not an official standard: it starts at 100 and
 * loses 8 points for every harsh event per 100 km, never going below 0. A smooth
 * driver sees a full ring, and a rough week shrinks it. With no trips there is
 * nothing to score, so the ring is empty and the card says how to get a score.
 *
 * Everything is drawn in code with Canvas, so there are no image files to load, it
 * costs nothing in app size, and it looks sharp at any screen size.
 */
@Composable
fun HeroCard(
    tripCount: Number,
    distanceKm: Number,
    harshEvents: Number,
    eventsPer100Km: Number,
    modifier: Modifier = Modifier
) {
    val trips = tripCount.toInt()
    val per100 = eventsPer100Km.toDouble()
    val score: Int? =
        if (trips == 0) null else (100 - per100 * 8).coerceIn(0.0, 100.0).toInt()

    // The ring starts empty and grows to the score when the card appears.
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateIn = true }
    val progress by animateFloatAsState(
        targetValue = if (animateIn && score != null) score / 100f else 0f,
        animationSpec = tween(1100),
        label = "score"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(BrandGradient)
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                stringResource(R.string.hero_this_week),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.8f)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                ScoreRing(progress = progress, label = score?.toString() ?: "–")
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.hero_smoothness),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = if (score == null) {
                            stringResource(R.string.hero_no_trips)
                        } else {
                            stringResource(R.string.history_per100, "%.1f".format(per100))
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            RoadScene()

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatChip(
                    label = stringResource(R.string.hero_trips),
                    value = trips.toString(),
                    modifier = Modifier.weight(1f)
                )
                StatChip(
                    label = stringResource(R.string.hero_distance),
                    value = stringResource(
                        R.string.hero_km_value,
                        "%.1f".format(distanceKm.toDouble())
                    ),
                    modifier = Modifier.weight(1f)
                )
                StatChip(
                    label = stringResource(R.string.hero_events),
                    value = harshEvents.toInt().toString(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/* A circular progress ring with the score in the middle. progress runs from 0 to 1. */
@Composable
private fun ScoreRing(progress: Float, label: String) {
    Box(contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(112.dp)) {
            val stroke = 12.dp.toPx()
            val topLeft = Offset(stroke / 2, stroke / 2)
            val arcSize = Size(size.width - stroke, size.height - stroke)
            // A faint full circle underneath, then the bright arc on top of it.
            drawArc(
                color = Color.White.copy(alpha = 0.25f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color.White,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
        Text(
            label,
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White
        )
    }
}

/*
 * A small car that "drives" along a road. The car stays in place and the dashed road
 * line slides backwards under it, which looks like forward movement. The body bobs up
 * and down a little, like a car on a smooth road. Two infinite animations drive this.
 */
@Composable
private fun RoadScene() {
    val transition = rememberInfiniteTransition(label = "road")
    // 0 to 1, repeating: how far the road dashes have slid.
    val slide by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing)),
        label = "slide"
    )
    // 0 to 1 and back: the gentle up and down of the car body.
    val bob by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(450, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "bob"
    )

    Canvas(Modifier.fillMaxWidth().height(64.dp)) {
        val roadY = size.height - 14.dp.toPx()

        // The road edge.
        drawLine(
            color = Color.White.copy(alpha = 0.35f),
            start = Offset(0f, roadY),
            end = Offset(size.width, roadY),
            strokeWidth = 2.dp.toPx()
        )

        // The dashed centre line. Starting further left each frame makes it slide left.
        val dash = 18.dp.toPx()
        val period = dash + 14.dp.toPx()
        var x = -slide * period
        while (x < size.width) {
            drawLine(
                color = Color.White.copy(alpha = 0.6f),
                start = Offset(x, roadY + 7.dp.toPx()),
                end = Offset(x + dash, roadY + 7.dp.toPx()),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            x += period
        }

        // The car: body, cabin, window and two wheels.
        val carX = 24.dp.toPx()
        val carW = 72.dp.toPx()
        val lift = bob * 1.5.dp.toPx()
        val bodyTop = roadY - 24.dp.toPx() - lift

        drawRoundRect(
            color = Color.White,
            topLeft = Offset(carX + 14.dp.toPx(), bodyTop - 11.dp.toPx()),
            size = Size(carW - 32.dp.toPx(), 14.dp.toPx()),
            cornerRadius = CornerRadius(7.dp.toPx())
        )
        drawRoundRect(
            color = BrandDeep.copy(alpha = 0.45f),
            topLeft = Offset(carX + 20.dp.toPx(), bodyTop - 8.dp.toPx()),
            size = Size(carW - 44.dp.toPx(), 8.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx())
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(carX, bodyTop),
            size = Size(carW, 14.dp.toPx()),
            cornerRadius = CornerRadius(7.dp.toPx())
        )
        listOf(carX + 16.dp.toPx(), carX + carW - 16.dp.toPx()).forEach { wheelX ->
            val centre = Offset(wheelX, roadY - 6.dp.toPx())
            drawCircle(Color.White, radius = 7.dp.toPx(), center = centre)
            drawCircle(BrandDeep, radius = 4.dp.toPx(), center = centre)
        }
    }
}

/* A small frosted pill with a value and a label, used for the three weekly stats. */
@Composable
private fun StatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .padding(12.dp)
    ) {
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White
        )
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.8f)
        )
    }
}