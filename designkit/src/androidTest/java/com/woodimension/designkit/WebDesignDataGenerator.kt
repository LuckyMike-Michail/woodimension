package com.woodimension.designkit

import com.woodimension.app.ui.studio.outline
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.woodimension.app.data.model.DecorativePattern
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.DesignShape
import com.woodimension.app.data.model.EngravingFont
import com.woodimension.app.data.model.TextSize
import com.woodimension.app.data.model.pieceSize
import com.woodimension.app.ui.studio.EngravingFonts
import com.woodimension.app.ui.studio.EngravingText
import com.woodimension.app.ui.studio.layoutFor
import com.woodimension.app.ui.studio.PatternMark
import com.woodimension.app.ui.studio.patternMarks
import androidx.compose.ui.graphics.asAndroidPath
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.math.max

/**
 * Writes the website's copy of the design geometry (woodimension-web/src/designkit/designData.json), made by the very
 * code the app and Studio use, so the website's preview matches the engraving files exactly. Run it on the emulator:
 *
 *   ANDROID_SERIAL=emulator-5554 ./gradlew :designkit:connectedDebugAndroidTest
 *   adb -s emulator-5554 shell run-as com.woodimension.designkit.test cat files/designData.json > woodimension-web/src/designkit/designData.json
 *
 * Everything is in millimetres on the real piece, its top-left corner at 0, 0.
 */
@RunWith(AndroidJUnit4::class)
class WebDesignDataGenerator {
    private val context = InstrumentationRegistry.getInstrumentation().context
    private val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
    private val resolver = createFontFamilyResolver(context)
    private val measurer = TextMeasurer(resolver, Density(1f), LayoutDirection.Ltr)

    @Test
    fun write() {
        val pieces = JSONArray()
        DesignShape.entries.forEach { shape ->
            shape.categories.flatMap { category ->
                // Keychains come in three sizes; the other products have one.
                if (category == com.woodimension.app.data.model.ProductCategory.Keychain) {
                    com.woodimension.app.data.model.KeychainSize.entries.map { category to it }
                } else listOf(category to null)
            }.forEach { (category, pieceSize) ->
                val base = Design(category = category, shape = shape, text = "").let { if (pieceSize != null) it.copy(size = pieceSize) else it }
                val art = EngravingFiles.art(base, measurer, EngravingFonts.family(EngravingFont.Rounded, assets), resolver)
                val layout = layoutFor(base, Size(1000f, 1000f))
                val mm = base.pieceSize().widthMm / layout.bounds.width
                fun x(v: Float) = (v - layout.bounds.left) * mm
                fun y(v: Float) = (v - layout.bounds.top) * mm
                val patterns = JSONObject()
                // The pattern as its parts, in millimetres: dots as circles, other shapes as paths, lines as a centre line
                // with a width (and dashes). The website clips them to the outline, as the app's preview does.
                val toMm = android.graphics.Matrix().apply { setTranslate(-layout.bounds.left, -layout.bounds.top); postScale(mm, mm) }
                fun pathMm(p: androidx.compose.ui.graphics.Path): String =
                    EngravingFiles.pathData(android.graphics.Path(p.asAndroidPath()).apply { transform(toMm) })
                DecorativePattern.entries.filter { it != DecorativePattern.None }.forEach { pattern ->
                    val dots = JSONArray()
                    val fills = JSONArray()
                    val lines = JSONArray()
                    patternMarks(base.copy(pattern = pattern), layout).forEach { mark ->
                        when (mark) {
                            is PatternMark.Fill -> mark.circle?.let { c -> dots.put(JSONArray(listOf(x(c[0]).toDouble(), y(c[1]).toDouble(), (c[2] * mm).toDouble()))) }
                                ?: fills.put(pathMm(mark.path))
                            is PatternMark.Line -> lines.put(
                                JSONObject().put("d", pathMm(mark.path)).put("width", (mark.width * mm).toDouble()).put("round", mark.round)
                                    .put("dash", mark.dash?.let { d -> JSONArray(d.map { (it * mm).toDouble() }) } ?: JSONObject.NULL),
                            )
                        }
                    }
                    patterns.put(pattern.id, JSONObject().put("dots", dots).put("fills", fills).put("lines", lines))
                }
                pieces.put(
                    JSONObject()
                        .put("category", category.id).put("shape", shape.id)
                        .put("size", pieceSize?.id ?: JSONObject.NULL)
                        .put("widthMm", art.widthMm.toDouble()).put("heightMm", art.heightMm.toDouble())
                        .put("thicknessMm", base.pieceSize().thicknessMm.toDouble())
                        // The piece as the app's preview draws it (without a standing piece's tabs, which only the laser file has).
                        .put("outline", EngravingFiles.pathData(android.graphics.Path(base.outline(layout.bounds).asAndroidPath()).apply { transform(toMm) }))
                        // Layered wall art's front layers, back to front.
                        .put("layers", JSONArray(com.woodimension.app.ui.studio.ProductPieces.wallArtLayers(shape, layout.bounds, base.outline(layout.bounds)).map { EngravingFiles.pathData(android.graphics.Path(it.asAndroidPath()).apply { transform(toMm) }) }))
                        .put("holes", JSONArray(art.cut.drop(1).map { EngravingFiles.pathData(it) }))
                        .put(
                            "text",
                            JSONObject()
                                .put("x", x(layout.textCenter.x).toDouble()).put("y", y(layout.textCenter.y).toDouble())
                                .put("fontMm", (layout.fontPx * mm).toDouble()).put("maxWidthMm", (layout.maxTextWidth * mm).toDouble())
                                .put("rotate", layout.rotateText),
                        )
                        .put("patterns", patterns)
                        .put("back", backJson(base)),
                )
            }
        }

        // Each font's line metrics, as fractions of the font size: one line's height and where its baseline sits.
        val fonts = JSONObject()
        EngravingFont.entries.forEach { font ->
            val r = measure("Hg", font, 1000f, 100000f)
            fonts.put(font.id, JSONObject().put("lineHeight", r.size.height / 1000.0).put("baseline", r.getLineBaseline(0) / 1000.0))
        }

        // Sample layouts, for the website's test: line breaks, line positions and size, in font-size units.
        val samples = JSONArray()
        val texts = listOf("SAMPLE", "Your text", "Read more", "Mum & Dad", "Cheers", "Happy birthday Anna", "WOODIMENSION", "Ana", "St. Patrick's Day")
        val widths = listOf(2.2f, 3.5f, 6f, 30f)
        EngravingFont.entries.forEach { font ->
            texts.forEach { text ->
                widths.forEach { w ->
                    val size = 100f
                    val r = measure(text, font, size, w * size)
                    samples.put(
                        JSONObject().put("font", font.id).put("text", text).put("maxWidthEm", w.toDouble())
                            .put("width", r.size.width / size.toDouble()).put("height", r.size.height / size.toDouble())
                            .put("lines", JSONArray((0 until r.lineCount).map { i ->
                                JSONObject().put("start", r.getLineStart(i)).put("end", r.getLineEnd(i, visibleEnd = true))
                                    .put("left", r.getLineLeft(i) / size.toDouble()).put("right", r.getLineRight(i) / size.toDouble())
                                    .put("baseline", r.getLineBaseline(i) / size.toDouble()).put("ellipsized", r.isLineEllipsized(i))
                            })),
                    )
                }
            }
        }

        val out = JSONObject()
            .put("note", "Made by designkit's WebDesignDataGenerator from the app's own design code. Don't edit by hand.")
            .put("textSizes", JSONObject(TextSize.entries.associate { it.id to it.scale.toDouble() }))
            .put("maxText", Design.MAX_TEXT_LENGTH)
            // The back: the logo (the W, in a box ASPECT wide and 1 high) and the built-in pictures (24 x 24).
            .put("logo", JSONObject().put("path", com.woodimension.app.data.model.WoodimensionLogo.PATH).put("aspect", com.woodimension.app.data.model.WoodimensionLogo.ASPECT.toDouble()))
            .put("pictures", JSONArray(com.woodimension.app.data.model.BackPictures.all.map { JSONObject().put("id", it.id).put("label", it.label).put("d", it.pathData) }))
            .put("pieces", pieces).put("fonts", fonts).put("samples", samples)
            // Ready-made designs (DesignIdeas): the same list as the app. Each design in the wire format, with {name} and {year} in its text.
            .put("ideas", JSONArray(com.woodimension.app.data.model.DesignIdeas.all.map { idea ->
                JSONObject().put("id", idea.id).put("title", idea.title).put("summary", idea.summary)
                    .put("occasions", JSONArray(idea.occasions.map { it.id })).put("nameLabel", idea.nameLabel ?: org.json.JSONObject.NULL)
                    .put("sampleName", idea.sampleName).put("photoHint", idea.photoHint)
                    .put("design", com.woodimension.app.data.model.DesignWire.toJson(idea.design))
            }))
            .put("occasions", JSONArray(com.woodimension.app.data.model.Occasion.entries.map { JSONObject().put("id", it.id).put("label", it.label).put("months", JSONArray(it.months.toList())) }))
        File(InstrumentationRegistry.getInstrumentation().context.filesDir, "designData.json").writeText(out.toString())
    }

    private fun measure(text: String, font: EngravingFont, size: Float, maxWidth: Float) = measurer.measure(
        text = text,
        style = TextStyle(
            fontFamily = EngravingFonts.family(font, assets), fontWeight = FontWeight.SemiBold, fontSize = size.sp,
            textAlign = TextAlign.Center, lineBreak = EngravingText.LineBreaking, platformStyle = EngravingText.Platform,
        ),
        overflow = TextOverflow.Ellipsis,
        maxLines = 2,
        constraints = Constraints(maxWidth = max(1, maxWidth.toInt())),
    )

    /**
     * A keychain's back for the website, in millimetres as seen turned over: the hole, the plain badge, and for each
     * logo side of a personalised back, the logo, the divider and the space for the text or picture. Null otherwise.
     */
    private fun backJson(base: Design): Any {
        val plain = com.woodimension.app.ui.studio.backLayout(base) ?: return JSONObject.NULL
        fun circle(c: com.woodimension.app.ui.studio.MmCircle) = JSONArray(listOf(c.cx.toDouble(), c.cy.toDouble(), c.r.toDouble()))
        val custom = JSONObject()
        com.woodimension.app.data.model.LogoSide.entries.forEach { side ->
            val b = com.woodimension.app.ui.studio.backLayout(base.copy(backCustom = true, backLogoSide = side)) ?: return@forEach
            custom.put(side.id, JSONObject()
                .put("logo", circle(b.logo))
                .put("divider", b.divider?.let { (a, z) -> JSONArray(listOf(a.x.toDouble(), a.y.toDouble(), z.x.toDouble(), z.y.toDouble())) } ?: JSONObject.NULL)
                .put("content", b.content?.let { r -> JSONArray(listOf(r.left.toDouble(), r.top.toDouble(), r.right.toDouble(), r.bottom.toDouble())) } ?: JSONObject.NULL))
        }
        return JSONObject()
            .put("hole", plain.hole?.let { circle(it) } ?: JSONObject.NULL)
            .put("badge", circle(plain.logo))
            .put("custom", custom)
    }
}
