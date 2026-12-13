package com.griffith.smoothdrive.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Small reusable pieces shared by the History and Vehicles screens, so both look like
 * parts of the same app.
 */

/* A small rounded label, such as "12.3 km" or "Petrol". */
@Composable
fun Pill(
    text: String,
    background: Color,
    modifier: Modifier = Modifier,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = contentColor,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

/*
 * A small car drawn with Canvas: a cabin, a body and two wheels. Everything is
 * measured as a fraction of the size, so it stays sharp at any size. The wheel gap
 * and hub use the background colour, which makes the wheels look like rings.
 */
@Composable
fun CarGlyph(tint: Color, background: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.24f, h * 0.16f),
            size = Size(w * 0.50f, h * 0.38f),
            cornerRadius = CornerRadius(h * 0.14f)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(0f, h * 0.42f),
            size = Size(w, h * 0.34f),
            cornerRadius = CornerRadius(h * 0.16f)
        )
        listOf(0.25f, 0.75f).forEach { fraction ->
            val centre = Offset(w * fraction, h * 0.78f)
            drawCircle(background, radius = h * 0.19f, center = centre)
            drawCircle(tint, radius = h * 0.15f, center = centre)
            drawCircle(background, radius = h * 0.06f, center = centre)
        }
    }
}

/* The car glyph inside a round coloured badge. */
@Composable
fun CarBadge(
    background: Color,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    Box(
        modifier = modifier.size(size).clip(CircleShape).background(background),
        contentAlignment = Alignment.Center
    ) {
        CarGlyph(tint, background, Modifier.size(size * 0.58f, size * 0.46f))
    }
}

/*
 * A friendly card for lists with nothing in them yet. It is left-aligned like the rest
 * of the app, with a car badge, a short title and a line saying what to do next.
 */
@Composable
fun EmptyCard(title: String, message: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CarBadge(
                background = MaterialTheme.colorScheme.primary,
                tint = MaterialTheme.colorScheme.onPrimary,
                size = 56.dp
            )
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}