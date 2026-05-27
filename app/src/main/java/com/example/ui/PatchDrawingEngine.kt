package com.example.ui

import android.content.Context
import android.graphics.*
import android.util.Base64
import java.util.Random

object PatchDrawingEngine {

    /**
     * Renders the complete NASA Space Patch onto any standard Android Graphics Canvas.
     * This ensures perfect layout parity between screen composables and high-res bitmap exports.
     */
    fun drawPatch(
        canvas: Canvas,
        size: Float,
        context: Context,
        name: String,
        motto: String,
        primaryColorHex: String,
        secondaryColorHex: String,
        accentColorHex: String,
        backgroundColorHex: String,
        textColorHex: String,
        fontName: String,
        iconType: String,
        iconColorHex: String,
        iconScale: Float,
        iconRotation: Float,
        iconXOffset: Float,
        iconYOffset: Float,
        starCount: Int,
        starSeed: Int,
        orbitCount: Int,
        orbitRotation: Float,
        orbitWidth: Float,
        orbitHeight: Float,
        borderStyle: String,
        gridOverlay: Boolean,
        embroidery: Boolean,
        customIconBitmap: Bitmap? = null
    ) {
        val centerX = size / 2f
        val centerY = size / 2f
        val R = size * 0.45f // Outer radius bounds

        // Primitives parser for safety
        val primaryColor = parseColorSafely(primaryColorHex, Color.BLUE)
        val secondaryColor = parseColorSafely(secondaryColorHex, Color.RED)
        val accentColor = parseColorSafely(accentColorHex, Color.YELLOW)
        val backgroundColor = parseColorSafely(backgroundColorHex, Color.BLACK)
        val textColor = parseColorSafely(textColorHex, Color.WHITE)
        val iconColor = parseColorSafely(iconColorHex, Color.YELLOW)

        // 1. CLEAR AND DRAW BASE FIELD BACKDROP
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = backgroundColor
        }
        canvas.drawCircle(centerX, centerY, R, bgPaint)

        // 2. DETERMINISTIC SPACE FIELD (STARS)
        if (starCount > 0) {
            val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = accentColor
            }
            val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = Color.WHITE
            }
            // Use deterministic random generator with starSeed
            val rand = Random(starSeed.toLong())
            val maxStarRadius = R - (size * 0.12f) // keep inside outer rings

            for (i in 0 until starCount) {
                val dist = Math.sqrt(rand.nextDouble()) * maxStarRadius
                val angle = rand.nextDouble() * Math.PI * 2
                val sx = centerX + dist * Math.cos(angle)
                val sy = centerY + dist * Math.sin(angle)

                val starStyle = i % 3
                val starSize = if (starStyle == 0) (size * 0.012f) else (size * 0.006f)

                if (starStyle == 0) {
                    // Create 4-point sparkle cross
                    val crossPath = Path().apply {
                        moveTo(sx.toFloat(), (sy - starSize).toFloat())
                        lineTo((sx + starSize * 0.3f).toFloat(), (sy - starSize * 0.3f).toFloat())
                        lineTo((sx + starSize).toFloat(), sy.toFloat())
                        lineTo((sx + starSize * 0.3f).toFloat(), (sy + starSize * 0.3f).toFloat())
                        lineTo(sx.toFloat(), (sy + starSize).toFloat())
                        lineTo((sx - starSize * 0.3f).toFloat(), (sy + starSize * 0.3f).toFloat())
                        lineTo((sx - starSize).toFloat(), sy.toFloat())
                        lineTo((sx - starSize * 0.3f).toFloat(), (sy - starSize * 0.3f).toFloat())
                        close()
                    }
                    canvas.drawPath(crossPath, starPaint)
                } else if (starStyle == 1) {
                    // Accent color dot
                    canvas.drawCircle(sx.toFloat(), sy.toFloat(), starSize, starPaint)
                } else {
                    // Flat white dot
                    canvas.drawCircle(sx.toFloat(), sy.toFloat(), starSize, whitePaint)
                }
            }
        }

        // 3. ORBIT TRAIL RINGS
        if (orbitCount > 0) {
            val scaleFactor = size / 500f // Scaling factor derived of default 500 size
            val rx = orbitWidth * scaleFactor
            val ry = orbitHeight * scaleFactor

            canvas.save()
            canvas.rotate(orbitRotation, centerX, centerY)

            val orbitPaint1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = secondaryColor
                strokeWidth = size * 0.007f
            }
            val rectF1 = RectF(centerX - rx, centerY - ry, centerX + rx, centerY + ry)
            canvas.drawOval(rectF1, orbitPaint1)

            if (orbitCount >= 2) {
                val orbitPaint2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = accentColor
                    strokeWidth = size * 0.004f
                    pathEffect = DashPathEffect(floatArrayOf(15f, 15f), 0f)
                }
                val rectF2 = RectF(centerX - rx * 0.85f, centerY - ry * 0.82f, centerX + rx * 0.85f, centerY + ry * 0.82f)
                canvas.drawOval(rectF2, orbitPaint2)
            }

            canvas.restore()
        }

        // 4. EMBLEM AT CENTER WITH CUSTOM SCALING / ROTATION / TRANSLATION
        canvas.save()
        // Compute scaled transformation dimensions
        val scaleFactor = size / 500f
        val tx = centerX + (iconXOffset * scaleFactor)
        val ty = centerY + (iconYOffset * scaleFactor)
        canvas.translate(tx, ty)
        canvas.scale(iconScale * scaleFactor, iconScale * scaleFactor)
        canvas.rotate(iconRotation)

        // Draw Emblem Presets
        val emblemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = iconColor
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.BLACK
            strokeWidth = 2f
        }

        when (iconType) {
            "rocket" -> {
                // Rocket booster exhaust flame
                val flamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = Color.parseColor("#FC3D21")
                }
                val innerFlamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = Color.parseColor("#F1C40F")
                }
                val fp = Path().apply {
                    moveTo(-8f, 15f)
                    lineTo(0f, 32f)
                    lineTo(8f, 15f)
                    close()
                }
                canvas.drawPath(fp, flamePaint)
                val ifp = Path().apply {
                    moveTo(-4f, 15f)
                    lineTo(0f, 25f)
                    lineTo(4f, 15f)
                    close()
                }
                canvas.drawPath(ifp, innerFlamePaint)

                // Rocket fins
                val finsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = secondaryColor
                }
                val finsPath = Path().apply {
                    moveTo(-15f, 8f)
                    lineTo(-12f, 18f)
                    lineTo(-5f, 15f)
                    lineTo(-5f, 5f)
                    close()
                    moveTo(15f, 8f)
                    lineTo(12f, 18f)
                    lineTo(5f, 15f)
                    lineTo(5f, 5f)
                    close()
                }
                canvas.drawPath(finsPath, finsPaint)

                // White body of the capsule
                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = Color.WHITE
                }
                val bodyPath = Path().apply {
                    moveTo(0f, -40f) // nose cone
                    cubicTo(10f, -25f, 10f, 15f, 10f, 15f)
                    lineTo(-10f, 15f)
                    cubicTo(-10f, 15f, -10f, -25f, 0f, -40f)
                    close()
                }
                canvas.drawPath(bodyPath, bodyPaint)
                canvas.drawPath(bodyPath, strokePaint)

                // Circular window viewport
                val winPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = Color.parseColor("#457B9D")
                }
                canvas.drawCircle(0f, -10f, 5f, winPaint)
                canvas.drawCircle(0f, -10f, 5f, strokePaint)
            }
            "shuttle" -> {
                // Shuttle body shape
                val shuttlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = Color.WHITE
                }
                val shuttlePath = Path().apply {
                    moveTo(0f, -35f) // top head
                    lineTo(8f, -12f)
                    lineTo(22f, 8f)
                    lineTo(22f, 18f)
                    lineTo(8f, 15f)
                    lineTo(8f, 24f)
                    lineTo(14f, 28f)
                    lineTo(14f, 32f)
                    lineTo(0f, 29f)
                    lineTo(-14f, 32f)
                    lineTo(-14f, 28f)
                    lineTo(-8f, 24f)
                    lineTo(-8f, 15f)
                    lineTo(-22f, 18f)
                    lineTo(-22f, 8f)
                    lineTo(-8f, -12f)
                    close()
                }
                canvas.drawPath(shuttlePath, shuttlePaint)
                canvas.drawPath(shuttlePath, strokePaint)

                // Dark cabin visor
                val visorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = Color.parseColor("#0F2027")
                }
                val visorPath = Path().apply {
                    moveTo(-4f, -18f)
                    lineTo(4f, -18f)
                    lineTo(6f, -14f)
                    lineTo(-6f, -14f)
                    close()
                }
                canvas.drawPath(visorPath, visorPaint)
            }
            "astronaut" -> {
                // Visor Dome
                val helmetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = Color.WHITE
                }
                canvas.drawCircle(0f, -5f, 24f, helmetPaint)
                canvas.drawCircle(0f, -5f, 24f, strokePaint)

                // Reflective visor
                val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    isAntiAlias = true
                    style = Paint.Style.FILL
                    shader = RadialGradient(0f, -7f, 22f, Color.parseColor("#F1C40F"), Color.parseColor("#D35400"), Shader.TileMode.CLAMP)
                }
                val visorPath = Path().apply {
                    moveTo(-18f, -7f)
                    cubicTo(-18f, -18f, 18f, -18f, 18f, -7f)
                    cubicTo(18f, 5f, -18f, 5f, -18f, -7f)
                    close()
                }
                canvas.drawPath(visorPath, goldPaint)
                canvas.drawPath(visorPath, strokePaint)

                // Reflection twinkles
                canvas.drawCircle(6f, -10f, 1.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
                canvas.drawCircle(10f, -7f, 1f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })

                // Red suit support clip
                val collarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = secondaryColor
                }
                val rectF = RectF(-14f, 16f, 14f, 22f)
                canvas.drawRoundRect(rectF, 3f, 3f, collarPaint)
            }
            "saturn" -> {
                // Saturn planetary body
                val bodyGrad = RadialGradient(0f, 0f, 20f, Color.parseColor("#F1C40F"), Color.parseColor("#E67E22"), Shader.TileMode.CLAMP)
                val saturnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    shader = bodyGrad
                }
                canvas.drawCircle(0f, 0f, 20f, saturnPaint)

                // Saturn beautiful diagnostic orbital rings
                canvas.save()
                canvas.rotate(-15f)

                val ringPaintWide = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = Color.parseColor("#E0E6ED")
                    strokeWidth = 6f
                    alpha = 230
                }
                val rectWide = RectF(-38f, -10f, 38f, 10f)
                canvas.drawOval(rectWide, ringPaintWide)

                val ringPaintDiv = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = primaryColor
                    strokeWidth = 1.5f
                }
                val rectDiv = RectF(-35f, -9f, 35f, 9f)
                canvas.drawOval(rectDiv, ringPaintDiv)

                canvas.restore()
            }
            "eagle" -> {
                // Descent eagle emblem
                val ep = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = iconColor
                }
                val eaglePath = Path().apply {
                    moveTo(-25f, -15f)
                    lineTo(-12f, -8f)
                    lineTo(0f, -18f)
                    lineTo(12f, -8f)
                    lineTo(25f, -15f)
                    lineTo(18f, -2f)
                    lineTo(8f, 6f)
                    lineTo(0f, 25f)
                    lineTo(-8f, 6f)
                    lineTo(-18f, -2f)
                    close()
                }
                canvas.drawPath(eaglePath, ep)
                canvas.drawPath(eaglePath, strokePaint)

                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = Color.WHITE
                    strokeWidth = 1f
                }
                val wingDetail = Path().apply {
                    moveTo(-10f, -5f)
                    lineTo(0f, 2f)
                    lineTo(10f, -5f)
                }
                canvas.drawPath(wingDetail, linePaint)
            }
            "atom" -> {
                val orbitalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = iconColor
                    strokeWidth = 2.5f
                }
                // Atom intersecting science fields
                canvas.save()
                canvas.rotate(30f)
                canvas.drawOval(RectF(-26f, -8f, 26f, 8f), orbitalPaint)
                canvas.rotate(60f)
                canvas.drawOval(RectF(-26f, -8f, 26f, 8f), orbitalPaint)
                canvas.rotate(60f)
                canvas.drawOval(RectF(-26f, -8f, 26f, 8f), orbitalPaint)
                canvas.restore()

                // Center core nucleus
                canvas.drawCircle(0f, 0f, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            }
            "star" -> {
                // 8-Point Compass star rose (Polaris)
                val compassPaint = Path().apply {
                    moveTo(0f, -30f)
                    lineTo(4f, -8f)
                    lineTo(25f, 0f)
                    lineTo(4f, 4f)
                    lineTo(0f, 25f)
                    lineTo(-4f, 4f)
                    lineTo(-25f, 0f)
                    lineTo(-4f, -8f)
                    close()
                }
                canvas.drawPath(compassPaint, emblemPaint)
                canvas.drawPath(compassPaint, strokePaint)

                // Half faceted 3D lighting shading
                val facetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = Color.WHITE
                    alpha = 80
                }
                val facet1 = Path().apply {
                    moveTo(0f, -30f)
                    lineTo(0f, 0f)
                    lineTo(25f, 0f)
                    close()
                }
                canvas.drawPath(facet1, facetPaint)
                val facet2 = Path().apply {
                    moveTo(0f, 25f)
                    lineTo(0f, 0f)
                    lineTo(-25f, 0f)
                    close()
                }
                canvas.drawPath(facet2, facetPaint)
            }
            "custom" -> {
                // Load and center custom image or AI illustration
                if (customIconBitmap != null) {
                    val destRect = RectF(-40f, -40f, 40f, 40f)
                    canvas.drawBitmap(customIconBitmap, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
                } else {
                    // Fallback visual dot if empty
                    canvas.drawCircle(0f, 0f, 15f, emblemPaint)
                    canvas.drawCircle(0f, 0f, 15f, strokePaint)
                }
            }
        }

        canvas.restore()

        // 5. INNER SHIELD ACCENT RING (GOLD/NEON RING BOUNDS)
        val innerRingRadius = R - (size * 0.08f) // proportional inner bounds
        val innerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = accentColor
            strokeWidth = size * 0.006f
        }
        canvas.drawCircle(centerX, centerY, innerRingRadius, innerRingPaint)

        // 6. STYLISH DISPLAY BORDER FRAME (PRIMARY/SECONDARY)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = primaryColor
            strokeWidth = size * 0.045f // Solid thickness framing
        }
        canvas.drawCircle(centerX, centerY, R, borderPaint)

        // Outer frames lines details
        val borderFrameOut = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = secondaryColor
            strokeWidth = size * 0.005f
        }
        canvas.drawCircle(centerX, centerY, R + (size * 0.0225f), borderFrameOut)
        canvas.drawCircle(centerX, centerY, R - (size * 0.0225f), borderFrameOut)

        // Stiches patterns parameters
        if (borderStyle == "dashed") {
            // Simulated sewn white edge border stitches
            val stitchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = Color.WHITE
                strokeWidth = size * 0.005f
                pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f)
            }
            canvas.drawCircle(centerX, centerY, R, stitchPaint)
        } else if (borderStyle == "gear") {
            // Outer technological radar gear divisions
            val gearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = accentColor
                strokeWidth = size * 0.005f
            }
            canvas.save()
            for (i in 0 until 45) {
                canvas.drawLine(centerX, centerY - R - (size * 0.025f), centerX, centerY - R + (size * 0.025f), gearPaint)
                canvas.rotate(8f, centerX, centerY)
            }
            canvas.restore()
        }

        // 7. ARCUATE TYPOGRAPHY (TOP & BOTTOM BORDER WORDS)
        val arcPathTop = Path().apply {
            val rect = RectF(centerX - innerRingRadius, centerY - innerRingRadius, centerX + innerRingRadius, centerY + innerRingRadius)
            addArc(rect, 180f, 180f) // Clocks clockwise from left through top to right
        }
        val arcPathBottom = Path().apply {
            val rect = RectF(centerX - innerRingRadius, centerY - innerRingRadius, centerX + innerRingRadius, centerY + innerRingRadius)
            addArc(rect, 180f, -180f) // Clocks counter-clockwise starting at left through bottom to right (upright letters!)
        }

        val typeFace = resolveTypeface(fontName)

        val textPaintTop = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            textAlign = Paint.Align.CENTER
            textSize = size * 0.05f
            typeface = typeFace
            letterSpacing = 0.22f // Beautiful high letter density spacing
        }

        val textPaintBottom = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
            textAlign = Paint.Align.CENTER
            textSize = size * 0.045f
            typeface = typeFace
            letterSpacing = 0.28f // Generous spacing bottom tag
        }

        // Draw top name
        canvas.drawTextOnPath(name, arcPathTop, 0f, size * 0.015f, textPaintTop)

        // Draw bottom motto/tagline
        canvas.drawTextOnPath(motto, arcPathBottom, 0f, size * -0.012f, textPaintBottom)

        // 8. EXPERIMENT DETAIL GRID (CROSSHAIRS & CONCENTRICS)
        if (gridOverlay) {
            val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = accentColor
                strokeWidth = 1.5f
                pathEffect = DashPathEffect(floatArrayOf(8f, 12f), 0f)
                alpha = 80
            }
            canvas.drawCircle(centerX, centerY, R * 0.65f, gridPaint)
            canvas.drawCircle(centerX, centerY, R * 0.35f, gridPaint)
            canvas.drawLine(centerX - R, centerY, centerX + R, centerY, gridPaint)
            canvas.drawLine(centerX, centerY - R, centerX, centerY + R, gridPaint)
        }

        // 9. HIGH-FIDELITY EMBROIDERY FABRIC OVERLAY MESH
        if (embroidery) {
            val embroideryPaint = Paint().apply {
                style = Paint.Style.STROKE
                color = Color.WHITE
                strokeWidth = 1.2f
                alpha = 24 // Subtly transparent stitched overlay
            }
            // Draw alternating row patterns simulating standard cross-stitch fabric backing mesh
            val spacing = size * 0.018f
            var i = spacing
            while (i < size) {
                canvas.drawLine(0f, i, size, i, embroideryPaint)
                canvas.drawLine(i, 0f, i, size, embroideryPaint)
                i += spacing
            }
        }
    }

    private fun parseColorSafely(hex: String, fallback: Int): Int {
        return try {
            Color.parseColor(hex)
        } catch (e: Exception) {
            fallback
        }
    }

    private fun resolveTypeface(fontName: String): Typeface {
        return when (fontName) {
            "Orbitron" -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            "Russo One" -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)
            "Space Mono" -> Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            "Voyager Classical" -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
            "Futurism Heavy" -> Typeface.create("sans-serif-condensed", Typeface.BOLD)
            else -> Typeface.DEFAULT_BOLD
        }
    }
}
