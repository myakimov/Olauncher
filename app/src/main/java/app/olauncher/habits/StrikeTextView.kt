package app.olauncher.habits

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatTextView
import kotlin.math.min

/** A TextView that crosses its text off with a hand-drawn-looking marker stroke, drawn on or erased on request. */
class StrikeTextView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    AppCompatTextView(context, attrs) {

    var strikeColor: Int = 0

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val segment = Path()
    private val measure = PathMeasure()
    private var progress = 0f
    private var animator: ValueAnimator? = null

    /** [animate] draws the stroke on (or erases it) instead of showing the end state at once. */
    fun setStruck(struck: Boolean, animate: Boolean) {
        animator?.cancel()
        val target = if (struck) 1f else 0f
        if (!animate) {
            progress = target
            invalidate()
            return
        }
        animator = ValueAnimator.ofFloat(1f - target, target).apply {
            duration = DRAW_MS
            addUpdateListener { progress = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (progress <= 0f) return
        val layout = layout ?: return
        buildStroke(layout)
        paint.color = strikeColor
        paint.strokeWidth = textSize / 7.5f

        // Draw the first `progress` of the total length, line after line, like one pen movement
        var total = 0f
        measure.setPath(path, false)
        do total += measure.length while (measure.nextContour())
        var left = total * progress
        measure.setPath(path, false)
        do {
            if (left <= 0f) break
            val length = measure.length
            segment.reset()
            measure.getSegment(0f, min(length, left), segment, true)
            canvas.drawPath(segment, paint)
            left -= length
        } while (measure.nextContour())
    }

    /** One slightly rising, gently curved stroke per text line, overshooting both ends; its curve varies by text. */
    private fun buildStroke(layout: android.text.Layout) {
        path.reset()
        val seed = text.toString().hashCode()
        val overshoot = textSize * 0.15f
        val rise = textSize * 0.07f
        for (line in 0 until layout.lineCount) {
            val lineLeft = layout.getLineLeft(line)
            val lineRight = layout.getLineRight(line)
            if (lineRight - lineLeft < 1f) continue
            // through the middle of the lowercase letters
            val y = totalPaddingTop + layout.getLineBaseline(line) - textSize * 0.3f
            val x0 = totalPaddingLeft + lineLeft - overshoot
            val x1 = totalPaddingLeft + lineRight + overshoot
            val width = x1 - x0
            val wobble = textSize * (0.04f + 0.04f * ((seed ushr (line * 3)) and 3) / 3f) *
                if ((seed ushr line) and 1 == 0) 1f else -1f
            path.moveTo(x0, y + rise)
            path.cubicTo(x0 + width * 0.3f, y + rise - wobble, x0 + width * 0.7f, y - rise + wobble, x1, y - rise)
        }
    }

    private companion object {
        const val DRAW_MS = 280L
    }
}
