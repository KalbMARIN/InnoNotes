package com.belonozhko.notetakingapp.presentation.ui.main

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

class FolderShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        return Outline.Generic(
            Path().apply {
                val baseWidthPx = with(density) { 160.dp.toPx() }

                val scale = size.width / baseWidthPx

                val cornerRadius = with(density) { FolderConfig.cornerRadius.toPx() } * scale
                val cutoutDrop = with(density) { 32.dp.toPx() } * scale
                val curveWidth = with(density) { 60.dp.toPx() } * scale

                val tabWidth = size.width * 0.4f
                val w = size.width
                val h = size.height

                moveTo(cornerRadius, 0f)

                lineTo(tabWidth, 0f)

                cubicTo(
                    x1 = tabWidth + curveWidth * 0.8f, y1 = 0f,
                    x2 = tabWidth + curveWidth * 0.4f, y2 = cutoutDrop,
                    x3 = tabWidth + curveWidth, y3 = cutoutDrop
                )

                lineTo(w - cornerRadius, cutoutDrop)

                arcTo(
                    rect = Rect(left = w - 2 * cornerRadius, top = cutoutDrop, right = w, bottom = cutoutDrop + 2 * cornerRadius),
                    startAngleDegrees = -90f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )

                lineTo(w, h - cornerRadius)
                arcTo(
                    rect = Rect(left = w - 2 * cornerRadius, top = h - 2 * cornerRadius, right = w, bottom = h),
                    startAngleDegrees = 0f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )

                lineTo(cornerRadius, h)
                arcTo(
                    rect = Rect(left = 0f, top = h - 2 * cornerRadius, right = 2 * cornerRadius, bottom = h),
                    startAngleDegrees = 90f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )

                lineTo(0f, cornerRadius)
                arcTo(
                    rect = Rect(left = 0f, top = 0f, right = 2 * cornerRadius, bottom = 2 * cornerRadius),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )

                close()
            }
        )
    }
}