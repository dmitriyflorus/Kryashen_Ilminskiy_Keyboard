package ru.kryashen.ilminsky.keyboard

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class SetupActivity : AppCompatActivity() {

    private lateinit var settings: KeyboardSettings
    private lateinit var tvStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_setup)

        settings = KeyboardSettings(this)

        val rootScroll = findViewById<View>(R.id.setupScrollView)
        ViewCompat.setOnApplyWindowInsetsListener(rootScroll) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        tvStatus = findViewById(R.id.tvStatus)

        findViewById<Button>(R.id.btnEnableIme).setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }

        findViewById<Button>(R.id.btnSelectIme).setOnClickListener {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        bindSettingsControls()
    }

    override fun onResume() {
        super.onResume()
        updateImeStatus()
    }

    private fun updateImeStatus() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val isEnabled = imm.enabledInputMethodList.any { it.packageName == packageName }
        tvStatus.setText(if (isEnabled) R.string.status_enabled else R.string.status_disabled)
    }

    private fun bindSettingsControls() {
        val cfg = settings.load()

        val tvKeyHeight = findViewById<TextView>(R.id.tvKeyHeightValue)
        val sbKeyHeight = findViewById<SeekBar>(R.id.sbKeyHeight)
        tvKeyHeight.text = getString(R.string.setting_key_height, cfg.keyHeightPercent)
        sbKeyHeight.progress = ((cfg.keyHeightPercent - 80) / 5).coerceIn(0, 10)
        sbKeyHeight.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val percent = 80 + progress * 5
                tvKeyHeight.text = getString(R.string.setting_key_height, percent)
                if (fromUser) settings.setKeyHeightPercent(percent)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })

        val tvLongPress = findViewById<TextView>(R.id.tvLongPressValue)
        val sbLongPress = findViewById<SeekBar>(R.id.sbLongPress)
        tvLongPress.text = getString(R.string.setting_long_press, cfg.longPressDelayMs)
        sbLongPress.progress = (((cfg.longPressDelayMs - 150L) / 25L).toInt()).coerceIn(0, 14)
        sbLongPress.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val delayMs = 150L + progress * 25L
                tvLongPress.text = getString(R.string.setting_long_press, delayMs)
                if (fromUser) settings.setLongPressDelayMs(delayMs)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })

        val swHaptic = findViewById<SwitchCompat>(R.id.swHaptic)
        swHaptic.isChecked = cfg.hapticEnabled
        swHaptic.setOnCheckedChangeListener { _, isChecked ->
            settings.setHapticEnabled(isChecked)
        }

        val swSwipeUp = findViewById<SwitchCompat>(R.id.swSwipeUp)
        swSwipeUp.isChecked = cfg.swipeUpForAccent
        swSwipeUp.setOnCheckedChangeListener { _, isChecked ->
            settings.setSwipeUpForAccent(isChecked)
        }

        val swDoubleSpace = findViewById<SwitchCompat>(R.id.swDoubleSpace)
        swDoubleSpace.isChecked = cfg.doubleSpacePeriod
        swDoubleSpace.setOnCheckedChangeListener { _, isChecked ->
            settings.setDoubleSpacePeriod(isChecked)
        }

        val swToolbar = findViewById<SwitchCompat>(R.id.swToolbar)
        val swSuggestions = findViewById<SwitchCompat>(R.id.swSuggestions)
        val swAutocorrect = findViewById<SwitchCompat>(R.id.swAutocorrect)

        swToolbar.isChecked = cfg.showToolbar
        swSuggestions.isChecked = cfg.suggestionsEnabled
        swAutocorrect.isChecked = cfg.autocorrectEnabled
        swSuggestions.isEnabled = cfg.showToolbar
        swAutocorrect.isEnabled = cfg.showToolbar && cfg.suggestionsEnabled

        swToolbar.setOnCheckedChangeListener { _, isChecked ->
            settings.setShowToolbar(isChecked)
            swSuggestions.isEnabled = isChecked
            swAutocorrect.isEnabled = isChecked && swSuggestions.isChecked
        }

        swSuggestions.setOnCheckedChangeListener { _, isChecked ->
            settings.setSuggestionsEnabled(isChecked)
            swAutocorrect.isEnabled = swToolbar.isChecked && isChecked
        }

        swAutocorrect.setOnCheckedChangeListener { _, isChecked ->
            settings.setAutocorrectEnabled(isChecked)
        }

        val swMaterialYou = findViewById<SwitchCompat>(R.id.swMaterialYou)
        swMaterialYou.isChecked = cfg.materialYouEnabled
        swMaterialYou.isEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        swMaterialYou.setOnCheckedChangeListener { _, isChecked ->
            settings.setMaterialYouEnabled(isChecked)
        }

        val rgEPriority = findViewById<RadioGroup>(R.id.rgEPriority)
        val rbYat = findViewById<RadioButton>(R.id.rbEYatFirst)
        val rbYo = findViewById<RadioButton>(R.id.rbEYoFirst)
        if (cfg.yatFirstOnE) rbYat.isChecked = true else rbYo.isChecked = true
        rgEPriority.setOnCheckedChangeListener { _, checkedId ->
            settings.setYatFirstOnE(checkedId == R.id.rbEYatFirst)
        }
    }
}
