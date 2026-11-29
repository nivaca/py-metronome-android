// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Los diálogos de la ventana: los ajustes menos frecuentes (como el diálogo
 * de ajustes de py-metronome), la configuración de ida y vuelta con el
 * escritorio, las licencias y el «Acerca de».
 *
 * Lo que en el escritorio es una ayuda emergente aquí va escrito debajo de
 * cada control, en letra pequeña: un dedo no se posa encima.
 */
package io.github.nivaca.pymetronome

import android.app.AlertDialog
import android.app.LocaleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import android.text.InputType
import android.text.method.LinkMovementMethod
import android.text.util.Linkify
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

object Dialogs {
    private fun Context.dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    /** A scrolling column for a dialog, and the column itself. */
    private fun column(context: Context): Pair<ScrollView, LinearLayout> {
        val col = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = context.dp(20)
            setPadding(pad, context.dp(8), pad, context.dp(8))
        }
        return ScrollView(context).apply { addView(col) } to col
    }

    private fun label(col: LinearLayout, text: String) {
        col.addView(TextView(col.context).apply {
            this.text = text
            setTextAppearance(android.R.style.TextAppearance_DeviceDefault_Medium)
            setPadding(0, col.context.dp(12), 0, 0)
        })
    }

    private fun help(col: LinearLayout, text: String) {
        col.addView(TextView(col.context).apply {
            this.text = text
            setTextAppearance(android.R.style.TextAppearance_DeviceDefault_Small)
            alpha = 0.75f
        })
    }

    private fun spinner(col: LinearLayout, labels: List<String>, selected: Int): Spinner =
        Spinner(col.context).apply {
            adapter = ArrayAdapter(col.context, android.R.layout.simple_spinner_dropdown_item, labels)
            setSelection(selected.coerceAtLeast(0))
            col.addView(this)
        }

    private fun check(col: LinearLayout, text: String, checked: Boolean): CheckBox =
        CheckBox(col.context).apply {
            this.text = text
            isChecked = checked
            col.addView(this)
        }

    /** The less frequent settings: the keep-awake noise, the boost, the screen and the language. */
    fun settings(activity: MainActivity, s: Settings, apply: (Settings) -> Unit) {
        val (scroll, col) = column(activity)
        fun str(id: Int) = activity.getString(id)

        val awake = check(col, str(R.string.keep_awake), s.keepAwake)
        help(col, str(R.string.keep_awake_help))

        // Por cuánto multiplica el refuerzo (la casilla Refuerzo, junto al volumen, lo enciende)
        label(col, str(R.string.volume_boost))
        val factor = spinner(col, Settings.BOOSTS.map { "×" + Display.factorText(it, activity.comma) },
            Settings.BOOSTS.indexOf(s.boostFactor))
        help(col, str(R.string.volume_boost_help))

        val screen = check(col, str(R.string.keep_screen_on), s.keepScreenOn)
        help(col, str(R.string.keep_screen_on_help))
        val background = check(col, str(R.string.play_in_background), s.playInBackground)
        help(col, str(R.string.play_in_background_help))

        // El idioma de esta app sola (Android 13 y posteriores); antes, el del sistema
        var languageBox: Spinner? = null
        val codes = listOf("", "en", "es")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            label(col, str(R.string.language))
            val manager = activity.getSystemService(LocaleManager::class.java)
            val now = manager.applicationLocales.takeIf { !it.isEmpty }?.get(0)?.language ?: ""
            languageBox = spinner(col, listOf(str(R.string.language_system), "English", "Español"),
                codes.indexOf(now).coerceAtLeast(0))
        }

        // La configuración de py-metronome, de ida y vuelta
        col.addView(Button(activity).apply {
            text = str(R.string.export_settings)
            isAllCaps = false
            setOnClickListener {
                val clip = activity.getSystemService(ClipboardManager::class.java)
                clip.setPrimaryClip(ClipData.newPlainText("settings.json", Store.toJson(activity.s).toString(2)))
                Toast.makeText(activity, R.string.copied, Toast.LENGTH_LONG).show()
            }
        })
        var dialog: AlertDialog? = null
        col.addView(Button(activity).apply {
            text = str(R.string.import_settings)
            isAllCaps = false
            setOnClickListener {
                dialog?.dismiss()
                importSettings(activity, apply)
            }
        })

        dialog = AlertDialog.Builder(activity).setTitle(R.string.settings).setView(scroll)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                apply(s.copy(keepAwake = awake.isChecked, boostFactor = Settings.BOOSTS[factor.selectedItemPosition],
                    keepScreenOn = screen.isChecked, playInBackground = background.isChecked))
                languageBox?.let { box ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val code = codes[box.selectedItemPosition]
                        val manager = activity.getSystemService(LocaleManager::class.java)
                        val now = manager.applicationLocales.takeIf { !it.isEmpty }?.get(0)?.language ?: ""
                        // (Android vuelve a abrir la ventana en el idioma nuevo)
                        if (code != now) manager.applicationLocales =
                            if (code.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList(Locale.forLanguageTag(code))
                    }
                }
            }
            .setNegativeButton(android.R.string.cancel, null).show()
    }

    private fun importSettings(activity: MainActivity, apply: (Settings) -> Unit) {
        val (scroll, col) = column(activity)
        help(col, activity.getString(R.string.import_help))
        val field = EditText(activity).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            minLines = 6
            col.addView(this)
        }
        AlertDialog.Builder(activity).setTitle(R.string.import_settings).setView(scroll)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                // (lo de la app sola, que el escritorio no tiene, se conserva si el archivo no lo trae)
                val text = field.text.toString()
                val imported = Store.fromJson(text)
                val json = try { org.json.JSONObject(text) } catch (_: org.json.JSONException) { null }
                apply(imported.copy(
                    keepScreenOn = if (json?.has("keep_screen_on") == true) imported.keepScreenOn
                    else activity.s.keepScreenOn,
                    playInBackground = if (json?.has("play_in_background") == true) imported.playInBackground
                    else activity.s.playInBackground,
                ))
                Toast.makeText(activity, R.string.imported, Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(android.R.string.cancel, null).show()
    }

    fun about(activity: MainActivity) {
        val version = activity.packageManager.getPackageInfo(activity.packageName, 0).versionName ?: ""
        val text = TextView(activity).apply {
            val pad = activity.dp(20)
            setPadding(pad, pad / 2, pad, 0)
            text = "py-metronome · " + activity.getString(R.string.version, version) + "\n\n" +
                activity.getString(R.string.about_text) + "\n\n" +
                "Nicolas Vaughan <nicolasvaughan@proton.me>\n" + activity.getString(R.string.licence) + "\n\n" +
                "https://github.com/nivaca/py-metronome-android\nhttps://codeberg.org/nivaca/py-metronome-android"
            Linkify.addLinks(this, Linkify.WEB_URLS or Linkify.EMAIL_ADDRESSES)
            movementMethod = LinkMovementMethod.getInstance()
        }
        AlertDialog.Builder(activity).setTitle(R.string.about_title).setView(text)
            .setPositiveButton(android.R.string.ok, null).show()
    }

    /** What the APK carries from others, with the full text of each licence. */
    fun licences(activity: MainActivity) {
        val items = Licenses.components.map { c ->
            c.name + (if (c.version.isNotEmpty()) " " + c.version else "") + "\n" + c.holder + " · " + c.license
        }
        AlertDialog.Builder(activity).setTitle(R.string.licences)
            .setItems(items.toTypedArray()) { _, which ->
                val c = Licenses.components[which]
                val body = c.files.joinToString("\n\n") { f ->
                    activity.assets.open(f).bufferedReader().use { Licenses.reflow(it.readText()) }
                }
                val (scroll, col) = column(activity)
                col.addView(TextView(activity).apply {
                    text = c.url + "\n\n" + body
                    setTextIsSelectable(true)
                    Linkify.addLinks(this, Linkify.WEB_URLS)
                })
                AlertDialog.Builder(activity).setTitle(c.name).setView(scroll)
                    .setPositiveButton(android.R.string.ok, null).show()
            }
            .setPositiveButton(android.R.string.ok, null).show()
    }
}
