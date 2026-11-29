// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * La ventana de py-metronome, ordenada como la del escritorio
 * (gui/window.py): arriba el tempo en grande, con su nombre italiano, una
 * barra y los botones − y +; en el centro la animación y los pulsos del
 * compás; debajo Empezar y Marcar, el compás, la subdivisión, el acento, el
 * sonido y el volumen. Todo cambio se guarda en el acto y se oye desde el
 * golpe siguiente.
 *
 * Con un teclado, valen las teclas del escritorio: espacio, las flechas,
 * Re Pág y Av Pág, y T, P, V, D. Lo que suena es de Engine y de su servicio,
 * no de la ventana: sigue sonando con la pantalla apagada o fuera de la app,
 * salvo que en Ajustes se pida que pare al dejarla, como en la versión 1.0.
 */
package io.github.nivaca.pymetronome

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Choreographer
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView

class MainActivity : Activity() {
    companion object {
        // Los nombres de las listas, en el orden de Settings y Sounds
        val SUBDIVISION_LABELS = listOf(R.string.sub_none, R.string.sub_eighths, R.string.sub_triplets,
            R.string.sub_sixteenths)
        val SOUND_LABELS = listOf(R.string.sound_wood, R.string.sound_woodblock, R.string.sound_cowbell,
            R.string.sound_claves, R.string.sound_hihat, R.string.sound_beep, R.string.sound_click)
        val ANIMATION_LABELS = listOf(R.string.anim_pendulum, R.string.anim_ball, R.string.anim_sweep,
            R.string.anim_progress, R.string.anim_flash, R.string.anim_conductor, R.string.anim_none)
        // The keys of the whole window, by their name in Display.step (the same as on the desktop)
        val STEPS = mapOf(KeyEvent.KEYCODE_DPAD_RIGHT to "faster", KeyEvent.KEYCODE_DPAD_LEFT to "slower",
            KeyEvent.KEYCODE_DPAD_UP to "louder", KeyEvent.KEYCODE_DPAD_DOWN to "softer",
            KeyEvent.KEYCODE_PAGE_UP to "faster10", KeyEvent.KEYCODE_PAGE_DOWN to "slower10",
            KeyEvent.KEYCODE_P to "animation", KeyEvent.KEYCODE_V to "boost", KeyEvent.KEYCODE_D to "show_beats")
        private const val MENU_SETTINGS = 1
        private const val MENU_LICENCES = 2
        private const val MENU_ABOUT = 3
        private const val MENU_BEATS = 4
        private const val MENU_ANIMATION = 100
    }

    private lateinit var prefs: SharedPreferences
    private lateinit var bpmText: TextView
    private lateinit var markingText: TextView
    private lateinit var slider: SeekBar
    private lateinit var animationView: AnimationView
    private lateinit var beatView: BeatView
    private lateinit var barText: TextView
    private lateinit var playButton: Button
    private lateinit var beatsText: TextView
    private lateinit var subdivisionBox: Spinner
    private lateinit var soundBox: Spinner
    private lateinit var accentBox: CheckBox
    private lateinit var volumeBar: SeekBar
    private lateinit var volumeText: TextView
    private lateinit var boostBox: CheckBox
    private lateinit var statusText: TextView

    var s = Settings()
        private set
    private val tapper = TapTempo()
    private var loading = false
    private var framing = false

    val comma: Boolean get() = resources.configuration.locales[0].language == "es"

    // --- el ciclo de la ventana

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        prefs = getSharedPreferences("settings", MODE_PRIVATE)
        s = Store.fromJson(prefs.getString("settings", "{}") ?: "{}")
        // (las teclas de volumen mueven el volumen de la música, que es el de los golpes)
        volumeControlStream = AudioManager.STREAM_MUSIC
        build()
    }

    /** The window for the orientation of the phone; the clicks go on while it turns. */
    private fun build() {
        setContentView(R.layout.main)
        setActionBar(findViewById(R.id.toolbar))
        bind()
        // De borde a borde (obligatorio desde Android 15): nada queda bajo las barras del sistema
        findViewById<View>(R.id.root).setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            } else {
                @Suppress("DEPRECATION")
                view.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            }
            insets
        }
        loadControls(s)
        showPlaying()
    }

    override fun onConfigurationChanged(config: Configuration) {
        super.onConfigurationChanged(config)
        // Otra disposición (vertical u horizontal) sin parar el metrónomo
        build()
        invalidateOptionsMenu()
    }

    override fun onStart() {
        super.onStart()
        // Lo que pasó mientras la ventana no se veía: los golpes parados desde la notificación, o los auriculares
        Engine.listener = { runOnUiThread { showPlaying() } }
        showPlaying()
        framing = true
        Choreographer.getInstance().postFrameCallback(frame)
    }

    override fun onStop() {
        framing = false
        Choreographer.getInstance().removeFrameCallback(frame)
        Engine.listener = null
        // Sin el ajuste de seguir sonando, para al dejar la ventana (onStop y no onPause: a pantalla partida,
        // la ventana sin el foco sigue sonando)
        if (!s.playInBackground && !isChangingConfigurations) Engine.stop(this)
        super.onStop()
    }

    private fun bind() {
        bpmText = findViewById(R.id.bpm)
        markingText = findViewById(R.id.marking)
        slider = findViewById(R.id.slider)
        animationView = findViewById(R.id.animation)
        beatView = findViewById(R.id.beat_view)
        barText = findViewById(R.id.bar)
        playButton = findViewById(R.id.play)
        beatsText = findViewById(R.id.beats)
        subdivisionBox = findViewById(R.id.subdivision)
        soundBox = findViewById(R.id.sound)
        accentBox = findViewById(R.id.accent)
        volumeBar = findViewById(R.id.volume)
        volumeText = findViewById(R.id.volume_value)
        boostBox = findViewById(R.id.boost)
        statusText = findViewById(R.id.status)

        // El tempo: la barra, − y + (mantenidos, de diez en diez), y el número, que se toca para escribirlo
        slider.max = Tempo.MAX_BPM - Tempo.MIN_BPM
        slider.setOnSeekBarChangeListener(seek { change(s.copy(bpm = Tempo.MIN_BPM + it)) })
        stepper(findViewById(R.id.slower), R.string.slower, "slower", "slower10")
        stepper(findViewById(R.id.faster), R.string.faster, "faster", "faster10")
        bpmText.setOnClickListener { askTempo() }
        bpmText.tooltipText = getString(R.string.tempo_help)

        playButton.setOnClickListener { toggle() }
        // Marcar cuenta al bajar el dedo, no al levantarlo: así el golpe cae con el pulso
        findViewById<Button>(R.id.tap).apply {
            tooltipText = getString(R.string.tap_help)
            setOnTouchListener { v, e ->
                if (e.actionMasked == MotionEvent.ACTION_DOWN) tap(e.eventTime / 1000.0)
                if (e.actionMasked == MotionEvent.ACTION_UP) v.performClick()
                false
            }
        }
        stepper(findViewById(R.id.beats_down), R.string.fewer_beats, "beats-", null)
        stepper(findViewById(R.id.beats_up), R.string.more_beats, "beats+", null)

        subdivisionBox.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            SUBDIVISION_LABELS.map { getString(it) })
        subdivisionBox.onItemSelectedListener = selected { change(s.copy(subdivision = Settings.SUBDIVISIONS[it])) }
        soundBox.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            SOUND_LABELS.map { getString(it) })
        soundBox.onItemSelectedListener = selected { change(s.copy(sound = Sounds.SOUNDS[it])) }
        accentBox.setOnCheckedChangeListener { _, on -> if (!loading) change(s.copy(accent = on)) }
        volumeBar.setOnSeekBarChangeListener(seek { change(s.copy(volume = it / 100.0)) })
        boostBox.setOnCheckedChangeListener { _, on -> if (!loading) change(s.copy(boost = on)) }
    }

    /** BUTTON does the key KEY on a touch, and LONG (if any) when held. */
    private fun stepper(button: Button, help: Int, key: String, long: String?) {
        button.tooltipText = getString(help)
        button.setOnClickListener { Display.step(s, key)?.let { change(it) } }
        if (long != null) button.setOnLongClickListener { Display.step(s, long)?.let { change(it) }; true }
    }

    private fun seek(action: (Int) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(bar: SeekBar, value: Int, fromUser: Boolean) {
            if (fromUser && !loading) action(value)
        }
        override fun onStartTrackingTouch(bar: SeekBar) {}
        override fun onStopTrackingTouch(bar: SeekBar) {}
    }

    private fun selected(action: (Int) -> Unit) = object : AdapterView.OnItemSelectedListener {
        override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
            if (!loading) action(position)
        }
        override fun onNothingSelected(parent: AdapterView<*>?) {}
    }

    // --- la configuración

    /** Puts S in the controls without reacting to the changes that this causes. */
    private fun loadControls(s: Settings) {
        loading = true
        bpmText.text = s.bpm.toString()
        markingText.text = "BPM · ${Tempo.marking(s.bpm.toDouble())}"
        slider.progress = s.bpm - Tempo.MIN_BPM
        beatsText.text = s.beats.toString()
        subdivisionBox.setSelection(Settings.SUBDIVISIONS.indexOf(s.subdivision).coerceAtLeast(0))
        soundBox.setSelection(Sounds.SOUNDS.indexOf(s.sound).coerceAtLeast(0))
        accentBox.isChecked = s.accent
        volumeBar.progress = Math.round(s.volume * 100).toInt()
        boostBox.isChecked = s.boost
        showBoost(s)
        // Solo la animación elegida (la pelota va en los pulsos mismos)
        val panel = s.animation !in listOf("ball", "none")
        animationView.visibility = if (panel) View.VISIBLE else View.GONE
        animationView.setBar(s.animation, s.beats, s.bpm, s.accent)
        // (sin las marcas de los pulsos, su sitio se queda solo si la pelota salta por él)
        beatView.setBar(s.beats, s.subdivision, s.accent, s.animation == "ball", s.showBeats)
        beatView.visibility = if (s.showBeats || s.animation == "ball") View.VISIBLE else View.GONE
        // el barrido es una franja: los pulsos toman el resto
        (animationView.layoutParams as LinearLayout.LayoutParams).weight = if (s.animation == "sweep") 0.6f else 2f
        animationView.requestLayout()
        keepScreen()
        loading = false
    }

    /** The help of Boost, and the volume's number in red where the boost makes the clicks distort. */
    private fun showBoost(s: Settings) {
        val factor = "×" + Display.factorText(s.boostFactor, comma)
        volumeText.text = getString(R.string.percent, Math.round(s.volume * 100).toInt())
        boostBox.text = if (s.boost) "${getString(R.string.boost)} $factor" else getString(R.string.boost)
        boostBox.tooltipText = getString(R.string.boost_help, factor)
        if (s.distorts()) {
            volumeText.setTextColor(Palette.RED)
            volumeText.tooltipText = getString(R.string.distorts)
        } else {
            volumeText.setTextColor(statusText.currentTextColor)
            volumeText.tooltipText = null
        }
    }

    /** Applies NEW: saves it and gives it to the player, heard from the next click. */
    fun change(new: Settings) {
        val v = new.validated()
        if (v == s) return
        s = v
        loadControls(v)
        prefs.edit().putString("settings", Store.toJson(v).toString()).apply()
        Engine.configure(this, v)
        invalidateOptionsMenu()
    }

    /** The tempo typed in. */
    private fun askTempo() {
        val field = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(s.bpm.toString())
            selectAll()
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (20 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad / 2, pad, 0)
            addView(TextView(context).apply { text = getString(R.string.tempo_range, Tempo.MIN_BPM, Tempo.MAX_BPM) })
            addView(field)
        }
        AlertDialog.Builder(this).setTitle(R.string.tempo).setView(box)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                field.text.toString().trim().toIntOrNull()?.let { change(s.copy(bpm = Tempo.clamp(it))) }
            }
            .setNegativeButton(android.R.string.cancel, null).show()
    }

    private fun tap(time: Double) {
        val bpm = tapper.tap(time)
        if (bpm == null) {
            statusText.text = getString(R.string.tap_again)
            return
        }
        statusText.text = getString(R.string.tapped, bpm)
        change(s.copy(bpm = bpm))
    }

    // --- el menú

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        // La animación, una de varias (la P pasa a la siguiente)
        val animations = menu.addSubMenu(0, 0, 0, R.string.animation)
        for ((i, label) in ANIMATION_LABELS.withIndex()) animations.add(1, MENU_ANIMATION + i, i, label)
        animations.setGroupCheckable(1, true, true)
        menu.add(0, MENU_BEATS, 1, R.string.show_beats).isCheckable = true
        menu.add(0, MENU_SETTINGS, 2, R.string.menu_settings)
        menu.add(0, MENU_LICENCES, 3, R.string.menu_licences)
        menu.add(0, MENU_ABOUT, 4, R.string.menu_about)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        menu.findItem(MENU_BEATS)?.isChecked = s.showBeats
        menu.findItem(MENU_ANIMATION + Settings.ANIMATIONS.indexOf(s.animation))?.isChecked = true
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        val id = item.itemId
        when {
            id >= MENU_ANIMATION && id < MENU_ANIMATION + Settings.ANIMATIONS.size ->
                change(s.copy(animation = Settings.ANIMATIONS[id - MENU_ANIMATION]))
            id == MENU_BEATS -> change(s.copy(showBeats = !s.showBeats))
            id == MENU_SETTINGS -> Dialogs.settings(this, s) { change(it) }
            id == MENU_LICENCES -> Dialogs.licences(this)
            id == MENU_ABOUT -> Dialogs.about(this)
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    // --- las teclas

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // Las teclas del metrónomo valen en toda la ventana, como en el escritorio: las flechas no mueven el foco
        // ni el espacio pulsa el botón que lo tiene (una caja de texto, en un diálogo, se queda con las suyas)
        val code = event.keyCode
        if ((code in STEPS || code == KeyEvent.KEYCODE_SPACE || code == KeyEvent.KEYCODE_T) &&
            currentFocus !is EditText && !event.isCtrlPressed && !event.isAltPressed) {
            if (event.action == KeyEvent.ACTION_DOWN) key(code, event)
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun key(code: Int, event: KeyEvent) {
        when (code) {
            // (sin repetir al mantenerla)
            KeyEvent.KEYCODE_SPACE -> if (event.repeatCount == 0) toggle()
            KeyEvent.KEYCODE_T -> if (event.repeatCount == 0) tap(event.eventTime / 1000.0)
            else -> Display.step(s, STEPS.getValue(code))?.let { change(it) }
        }
    }

    // --- el sonido

    val playing: Boolean get() = Engine.playing

    private fun toggle() {
        if (playing) Engine.stop(this) else startPlaying()
    }

    private fun startPlaying() {
        try {
            Engine.start(this, s)
        } catch (e: Exception) {
            statusText.text = getString(R.string.cannot_open, e.message ?: e.javaClass.simpleName)
            return
        }
        Engine.player?.let { statusText.text = getString(R.string.output, it.rate) }
        askNotifications()
    }

    /** On Android 13 and later, the notification of the clicks (with its Stop) needs a permission: it is asked
     * for once, the first time the metronome plays; without it, the clicks play on all the same. */
    private fun askNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || !s.playInBackground) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        if (prefs.getBoolean("asked_notifications", false)) return
        prefs.edit().putBoolean("asked_notifications", true).apply()
        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }

    override fun onRequestPermissionsResult(code: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, permissions, results)
        // La notificación se puso antes del permiso, y Android no la muestra: se pone de nuevo
        if (results.firstOrNull() == PackageManager.PERMISSION_GRANTED && playing) MetronomeService.refresh(this, s)
    }

    /** The button, the screen kept on, and the drawings at rest once stopped. */
    private fun showPlaying() {
        playButton.text = getString(if (playing) R.string.stop else R.string.start)
        keepScreen()
        // (por qué paró sola, si fue así: se dice una vez)
        if (Engine.stopReason != 0) {
            statusText.text = getString(Engine.stopReason)
            Engine.stopReason = 0
        }
        if (!playing) {
            beatView.show(null, 0.0)
            animationView.show(null, 0.0)
            barText.text = ""
        }
    }

    private fun keepScreen() {
        if (s.keepScreenOn && playing) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    // --- la pantalla

    private val frame = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!framing) return
            tick()
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private fun tick() {
        val p = Engine.player
        // (parada en otra parte: el botón y los dibujos se ponen al día)
        if (p == null) {
            if (playButton.text != getString(R.string.start)) showPlaying()
            return
        }
        p.error?.let {
            Engine.stop(this)
            statusText.text = getString(R.string.cannot_open, it)
            return
        }
        val (t, phase) = p.position()
        if (t == null) return
        // the glow goes from 1 down to 0 between one beat and the next
        beatView.show(t, 1.0 - phase)
        animationView.show(t, phase)
        barText.text = getString(R.string.bar_number, t.bar + 1)
    }
}
