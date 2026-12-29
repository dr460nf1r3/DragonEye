package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import org.junit.Test

class AllocationInDrawTest {
    private val rule = AllocationInDraw(Config.empty)

    @Test
    fun `finds what a function of a drawing makes in each frame`() {
        rule.assertFinds(
            "fun DrawScope.drawLine() { drawPath(Path(), color) }",
            "fun DrawScope.drawLine() { drawPath(line, color, style = Stroke(1f)) }",
            "fun DrawScope.drawLine() = drawRect(Brush.linearGradient(colors))",
            "fun DrawScope.drawLine() { val effect = PathEffect.dashPathEffect(floats) }",
            "fun DrawScope.drawLine() { drawText(text.measure(name), color) }",
            "fun DrawScope.drawLine() { points.map { it.x } }",
            "fun DrawScope.drawLine() { points?.filter { it.x > 0 } }",
            "fun DrawScope.drawLine() { val all = listOf(1, 2) }",
            "fun ContentDrawScope.drawLine() { val paint = Paint() }",
            "fun DrawScope.drawHeat() { val colors = IntArray(64) { it } }",
            "fun DrawScope.drawHeat() { val warmth = FloatArray(64) }",
            "fun DrawScope.drawHeat() { drawImage(Bitmap.createBitmap(1, 1, config).image) }",
            "fun DrawScope.drawHeat() { drawImage(bitmap.asImageBitmap()) }",
            "fun drawLine(scope: DrawScope) { with(scope) { drawPath(Path(), color) } }",
            correction = "Make it with the layout or in drawWithCache",
        )
    }

    @Test
    fun `finds the same in the block of a drawing`() {
        rule.assertFinds(
            "fun chart() { Canvas(modifier) { drawPath(Path(), color) } }",
            "fun chart() { Canvas(modifier, onDraw = { drawPath(Path(), color) }) }",
            "fun chart() = Modifier.drawBehind { drawPath(line, color, style = Stroke(1f)) }",
            "fun chart() = Modifier.drawWithContent { drawPath(line, color, style = Stroke(1f)) }",
            "fun chart() = Modifier.drawWithCache { onDrawBehind { drawPath(Path(), color) } }",
            "fun chart() = Modifier.drawWithCache { onDrawWithContent { drawPath(Path(), color) } }",
            "fun chart() { SeriesPlot(draw = { layout -> drawPath(Path(), color) }) }",
            correction = "Make it with the layout or in drawWithCache",
        )
    }

    @Test
    fun `finds it in a function of the file that a drawing calls`() {
        rule.assertFinds(
            """
            fun DrawScope.drawBar(bar: Bar) = drawPath(bar.outline(), color)
            fun Bar.outline() = corners().path()
            fun Corners.path() = Path()
            """.trimIndent(),
            correction = "Make it with the layout or in drawWithCache",
        )
    }

    @Test
    fun `accepts what is made only once for a size`() {
        rule.assertAccepts(
            "fun chart() = Modifier.drawWithCache { val line = Path(); onDrawBehind { drawPath(line, color) } }",
            "fun layoutOf(size: Size) = Layout(points.map { it.x }, Stroke(1f), Path())",
            "fun DrawScope.drawLine() { points.forEach { drawCircle(color, center = it) } }",
            "fun picture() = Canvas(ImageBitmap(1, 1)).also { listOf(it) }",
            "fun chart() { Canvas(modifier.then(listOf(1).first())) { drawRect(color) } }",
        )
    }
}
