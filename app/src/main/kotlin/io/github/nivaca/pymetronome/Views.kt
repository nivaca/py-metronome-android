// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Los dibujos de la ventana, como los de gui/window.py de py-metronome: los
 * pulsos del compás como círculos (con la pelota que salta entre ellos) y
 * las animaciones (el péndulo, el barrido, el anillo del compás, el destello
 * y el gesto del director), con los mismos colores.
 *
 * Toman los colores del tema claro u oscuro del teléfono; el naranja del
 * acento y el azul de los demás pulsos son los mismos en los dos.
 */
package io.github.nivaca.pymetronome

import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** The colours of the drawings, light or dark as the phone's theme. */
class Palette(context: Context) {
    val dark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    val ink = if (dark) Color.rgb(0xe8, 0xe8, 0xe8) else Color.rgb(0x23, 0x26, 0x29)

    companion object {
        // Los colores de los pulsos: el acento y los demás (los del escritorio)
        val ACCENT = Color.parseColor("#e8912d")
        val BEAT = Color.parseColor("#3a9ad9")
        // the volume's number, where the boost distorts
        val RED = Color.parseColor("#d03030")

        fun alpha(color: Int, a: Double): Int =
            Color.argb((Color.alpha(color) * a.coerceIn(0.0, 1.0)).toInt(), Color.red(color), Color.green(color),
                Color.blue(color))

        /** COLOR darkened as Qt's darker(130) does: its value divided by 1.3. */
        fun darker(color: Int): Int {
            val hsv = FloatArray(3)
            Color.colorToHSV(color, hsv)
            hsv[2] /= 1.3f
            return Color.HSVToColor(Color.alpha(color), hsv)
        }
    }

    /** The colour of TICK's beat: the accent's on the first beat (if it is accented), the others' otherwise. */
    fun of(tick: Tick?, accent: Boolean) = if (tick != null && tick.beat == 0 && accent) ACCENT else BEAT
}

/** The beats of the bar as circles; the one heard lights up and fades through the beat. Under them, the
 * subdivisions as small dots. With the bouncing ball, the circles sit lower and a ball hops between them. */
class BeatView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val palette = Palette(context)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val d = resources.displayMetrics.density
    var beats = 4
    var subdivision = 1
    var accent = true
    var ball = false
    var marks = true  // los círculos y los puntos de las subdivisiones
    private var tick: Tick? = null
    private var glow = 0.0  // 1 al sonar el golpe, 0 al llegar el siguiente

    fun setBar(beats: Int, subdivision: Int, accent: Boolean, ball: Boolean, marks: Boolean) {
        this.beats = beats
        this.subdivision = subdivision
        this.accent = accent
        this.ball = ball
        this.marks = marks
        invalidate()
    }

    fun show(tick: Tick?, glow: Double) {
        // (solo se vuelve a pintar si algo cambió de verdad)
        if (tick != this.tick || abs(glow - this.glow) > 0.02) {
            this.tick = tick
            this.glow = glow
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val n = beats
        // el diámetro: que quepan todos, sin pasar de 56 dp
        val cell = w / max(1, n)
        val size = max(8 * d, minOf(56 * d, cell * 0.7f, h * (if (ball) 0.3f else 0.55f)))
        val y = h * (if (ball) 0.68f else 0.4f)
        val current = tick?.beat
        paint.strokeCap = Paint.Cap.ROUND
        for (i in 0 until n) {
            val cx = cell * (i + 0.5f)
            if (!marks) {
                // Sin las marcas, la pelota cae en un trazo tenue donde iría la parte de arriba del círculo
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2 * d
                paint.color = Palette.alpha(palette.ink, 0.3)
                canvas.drawLine(cx - 12 * d, y - size / 2, cx + 12 * d, y - size / 2, paint)
                continue
            }
            val color = if (i == 0 && accent) Palette.ACCENT else Palette.BEAT
            if (i == current) {
                // encendido, y apagándose a lo largo del pulso
                paint.style = Paint.Style.FILL
                paint.color = Palette.alpha(color, 0.25 + 0.75 * glow)
                canvas.drawCircle(cx, y, size / 2, paint)
            }
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2 * d
            paint.color = color
            canvas.drawCircle(cx, y, size / 2, paint)
        }
        // Subdivisions: small dots under the beats, the one heard filled
        if (subdivision > 1 && marks) {
            val dot = max(4 * d, size / 6)
            val span = dot * 3 * subdivision
            val x0 = (w - span) / 2 + dot * 1.5f
            val dy = h * (if (ball) 0.93f else 0.85f)
            for (k in 0 until subdivision) {
                val lit = current != null && tick?.sub == k
                paint.color = palette.ink
                paint.strokeWidth = d
                paint.style = if (lit) Paint.Style.FILL_AND_STROKE else Paint.Style.STROKE
                canvas.drawCircle(x0 + k * dot * 3, dy, dot / 2, paint)
            }
        }
        if (ball) {
            // La pelota: de un círculo al siguiente, a lo alto en medio del pulso y sobre el círculo al sonar
            val (where, height) = Display.hop(tick, n, 1.0 - glow)
            val radius = max(5 * d, size * 0.2f)
            val floor = y - size / 2 - radius - 2 * d
            // (tan alto como lejos salta, hasta donde quepa)
            val peak = max(radius, floor - min(cell * 0.55f, (y - size / 2) * 0.85f))
            val cx = cell * (where.toFloat() + 0.5f)
            val cy = floor - (floor - peak) * height.toFloat()
            val color = palette.of(tick, accent)
            paint.style = Paint.Style.FILL
            paint.color = color
            canvas.drawCircle(cx, cy, radius, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.5f * d
            paint.color = Palette.darker(color)
            canvas.drawCircle(cx, cy, radius, paint)
        }
    }
}

/** The animations of the window, one at a time (KIND): pendulum, sweep, progress, flash or conductor. */
class AnimationView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val palette = Palette(context)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val d = resources.displayMetrics.density
    private val swing = Swing()
    var kind = "pendulum"
    private var beats = 4
    private var bpm = Tempo.DEFAULT_BPM
    private var accent = true
    private var tick: Tick? = null
    private var phase = 0.0
    private var arm = 0.0  // de -1 (izquierda) a 1 (derecha)

    fun setBar(kind: String, beats: Int, bpm: Int, accent: Boolean) {
        this.kind = kind
        this.beats = beats
        this.bpm = bpm
        this.accent = accent
        invalidate()
    }

    fun show(tick: Tick?, phase: Double) {
        // (el brazo se calcula siempre: el péndulo y el barrido llevan la cuenta de los lados)
        val a = swing.at(tick, phase)
        if (tick != this.tick || abs(phase - this.phase) > 0.004 || abs(a - arm) > 0.002) {
            this.tick = tick
            this.phase = phase
            arm = a
            invalidate()
        }
    }

    private val glow: Double get() = if (tick != null) 1.0 - phase else 0.0

    override fun onDraw(canvas: Canvas) {
        when (kind) {
            "pendulum" -> pendulum(canvas)
            "sweep" -> sweep(canvas)
            "progress" -> progress(canvas)
            "flash" -> flash(canvas)
            "conductor" -> conductor(canvas)
        }
    }

    private fun stroke(color: Int, width: Float, cap: Paint.Cap = Paint.Cap.ROUND) {
        paint.style = Paint.Style.STROKE
        paint.color = color
        paint.strokeWidth = width
        paint.strokeCap = cap
    }

    private fun fill(color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
    }

    /** The pendulum of a mechanical metronome: its weight high for a slow tempo, lit in the colour of the beat. */
    private fun pendulum(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val px = w / 2
        val py = h - 10 * d
        val length = max(20 * d, h - 26 * d)
        val faint = Palette.alpha(palette.ink, 0.25)
        // La escala: un arco tenue por donde pasa la punta, con una marca en el centro y a cada lado
        val radius = length + 6 * d
        val span = Display.SWING.toFloat()
        stroke(faint, 1.5f * d)
        canvas.drawArc(RectF(px - radius, py - radius, px + radius, py + radius), -90 - span, 2 * span, false, paint)
        canvas.save()
        canvas.translate(px, py)
        for (angle in listOf(-span, 0f, span)) {
            canvas.save()
            canvas.rotate(angle)
            canvas.drawLine(0f, -radius + 4 * d, 0f, -radius - 4 * d, paint)
            canvas.restore()
        }
        // la varilla, inclinada según el brazo
        canvas.rotate((arm * span).toFloat())
        stroke(palette.ink, 3 * d)
        canvas.drawLine(0f, 0f, 0f, -length, paint)
        // The weight: where the tempo puts it
        val y = -length * (0.25f + 0.7f * Display.weightHeight(bpm).toFloat())
        val color = palette.of(tick, accent)
        val box = RectF(-15 * d, y - 9 * d, 15 * d, y + 9 * d)
        if (tick != null) {
            fill(Palette.alpha(color, 0.25 + 0.75 * glow))
            canvas.drawRoundRect(box, 4 * d, 4 * d, paint)
        }
        stroke(color, 2 * d)
        canvas.drawRoundRect(box, 4 * d, 4 * d, paint)
        canvas.restore()
        // el eje, encima de todo
        fill(palette.ink)
        canvas.drawCircle(px, py, 5 * d, paint)
    }

    /** A marker that slides along a track and reaches an end on each beat (the pendulum seen from above). */
    private fun sweep(canvas: Canvas) {
        val w = width.toFloat()
        val left = 24 * d
        val right = w - 24 * d
        val y = height / 2f
        val color = palette.of(tick, accent)
        val faint = Palette.alpha(palette.ink, 0.25)
        // la pista, tenue
        stroke(faint, 3 * d)
        canvas.drawLine(left, y, right, y, paint)
        // Los extremos: el que alcanzó el pulso que suena se enciende, y se apaga con el pulso
        for ((side, x) in listOf(-1 to left, 1 to right)) {
            val lit = tick != null && side == swing.side
            stroke(if (lit) Palette.alpha(color, 0.3 + 0.7 * glow) else faint, 4 * d)
            canvas.drawLine(x, y - 12 * d, x, y + 12 * d, paint)
        }
        // the marker, where the swing puts it
        val x = (left + right) / 2 + (arm * (right - left) / 2).toFloat()
        val box = RectF(x - 7 * d, y - 10 * d, x + 7 * d, y + 10 * d)
        if (tick != null) {
            fill(color)
            canvas.drawRoundRect(box, 4 * d, 4 * d, paint)
        }
        stroke(Palette.darker(color), 1.5f * d)
        canvas.drawRoundRect(box, 4 * d, 4 * d, paint)
    }

    /** The number of the beat heard, large, in the middle of (CX, CY). */
    private fun number(canvas: Canvas, cx: Float, cy: Float, size: Float, color: Int) {
        val t = tick ?: return
        paint.style = Paint.Style.FILL
        paint.color = color
        paint.textSize = max(10 * d, size)
        paint.textAlign = Paint.Align.CENTER
        paint.isFakeBoldText = true
        val m = paint.fontMetrics
        canvas.drawText((t.beat % max(1, beats) + 1).toString(), cx, cy - (m.ascent + m.descent) / 2, paint)
        paint.isFakeBoldText = false
    }

    /** A ring that fills through the bar, a mark at each beat, the number of the beat in the middle. */
    private fun progress(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val r = min(w, h) / 2 - 12 * d
        val ring = RectF(w / 2 - r, h / 2 - r, w / 2 + r, h / 2 + r)
        val color = palette.of(tick, accent)
        stroke(Palette.alpha(palette.ink, 0.2), 10 * d)
        canvas.drawOval(ring, paint)
        val done = Display.progress(tick, beats, phase)
        if (done > 0) {
            stroke(color, 10 * d, Paint.Cap.BUTT)
            canvas.drawArc(ring, -90f, (done * 360).toFloat(), false, paint)
        }
        // una marca por pulso
        canvas.save()
        canvas.translate(w / 2, h / 2)
        stroke(palette.ink, 2 * d)
        for (k in 0 until max(1, beats)) {
            canvas.save()
            canvas.rotate(360f * k / max(1, beats))
            canvas.drawLine(0f, -r - 8 * d, 0f, -r + 8 * d, paint)
            canvas.restore()
        }
        canvas.restore()
        number(canvas, w / 2, h / 2, r * 0.8f, color)
    }

    /** The panel lights up on each beat (the accent brightest) and fades through it. */
    private fun flash(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val panel = RectF(8 * d, 6 * d, w - 8 * d, h - 6 * d)
        val color = palette.of(tick, accent)
        // (los otros pulsos, a dos tercios del acento)
        val strength = if (tick != null && tick!!.beat == 0 && accent) 1.0 else 0.65
        fill(Palette.alpha(color, 0.08 + 0.85 * strength * glow * glow))
        canvas.drawRoundRect(panel, 14 * d, 14 * d, paint)
        stroke(Palette.alpha(palette.ink, 0.2), d)
        canvas.drawRoundRect(panel, 14 * d, 14 * d, paint)
        number(canvas, w / 2, h / 2, h * 0.55f, palette.ink)
    }

    /** A dot that traces a conductor's pattern for the bar, reaching each point as its beat sounds. */
    private fun conductor(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val (left, top, right, bottom) = Display.conductorFit(beats).toList()
        // (el dibujo entero, tan grande como quepa, sin deformarlo)
        val scale = min((w - 50 * d) / max(0.1, right - left).toFloat(), (h - 36 * d) / max(0.1, bottom - top).toFloat())
        val x0 = w / 2 - ((left + right) / 2).toFloat() * scale
        val y0 = h / 2 - ((top + bottom) / 2).toFloat() * scale
        fun x(v: Double) = x0 + v.toFloat() * scale
        fun y(v: Double) = y0 + v.toFloat() * scale
        val faint = Palette.alpha(palette.ink, 0.2)
        // Una sola línea, suave y cerrada
        val points = Display.conductorPath(beats, 64)
        val path = Path()
        path.moveTo(x(points[0].first), y(points[0].second))
        for (p in points.drop(1)) path.lineTo(x(p.first), y(p.second))
        path.close()
        stroke(faint, 2.5f * d)
        paint.strokeJoin = Paint.Join.ROUND
        canvas.drawPath(path, paint)
        // the points of the beats, numbered
        paint.textSize = 11 * d
        paint.textAlign = Paint.Align.LEFT
        for ((k, p) in Display.conductorPoints(beats).withIndex()) {
            fill(faint)
            canvas.drawCircle(x(p.first), y(p.second), 4 * d, paint)
            fill(palette.ink)
            canvas.drawText((k + 1).toString(), x(p.first) + 7 * d, y(p.second) + 14 * d, paint)
        }
        // la mano, un punto del color del pulso
        val (hx, hy) = Display.conductorAt(tick, beats, phase)
        val color = palette.of(tick, accent)
        if (tick != null) {
            fill(color)
            canvas.drawCircle(x(hx), y(hy), 9 * d, paint)
        }
        stroke(Palette.darker(color), 1.5f * d)
        canvas.drawCircle(x(hx), y(hy), 9 * d, paint)
    }
}
