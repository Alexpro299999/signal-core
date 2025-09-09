package com.x_xsan.signalcore

import SignalManager
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.*
import androidx.activity.viewModels

class ContactSettingsActivity : AppCompatActivity() {

    private var contactId: Int = -1
    private val repository by lazy { ContactRepository(AppDatabase.getDatabase(this).contactSettingsDao()) }
    private val signalManager by lazy { SignalManager(this) }
    private val viewModel: ContactSettingsViewModel by viewModels {
        ContactSettingsViewModelFactory(repository, contactId)
    }

    private lateinit var volumeValue: TextView
    private lateinit var volumeSeekBar: SeekBar
    private lateinit var soundSpinner: Spinner
    private lateinit var durationValue: TextView
    private lateinit var durationSeekBar: SeekBar
    private lateinit var flashlightValue: TextView
    private lateinit var flashlightSeekBar: SeekBar
    private lateinit var testSignalButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_contact_settings)

        contactId = intent.getIntExtra("CONTACT_ID", -1)
        if (contactId == -1) {
            Log.e("SettingsActivity", "Contact ID not provided!")
            finish()
            return
        }

        bindViews()
        testSignalButton = findViewById(R.id.testSignalButton)
        observeViewModel()
        setupListeners()
    }

    private fun bindViews() {
        volumeValue = findViewById(R.id.volumeValue)
        volumeSeekBar = findViewById(R.id.volumeSeekBar)
        soundSpinner = findViewById(R.id.soundSpinner)
        durationValue = findViewById(R.id.durationValue)
        durationSeekBar = findViewById(R.id.durationSeekBar)
        flashlightValue = findViewById(R.id.flashlightValue)
        flashlightSeekBar = findViewById(R.id.flashlightSeekBar)
        testSignalButton = findViewById(R.id.testSignalButton)
    }

    private fun observeViewModel() {
        viewModel.contactSettings.observe(this) { settings ->
            settings?.let {

                if (!volumeSeekBar.isPressed) {
                    volumeSeekBar.progress = (it.volume * 100).toInt()
                    volumeValue.text = "${volumeSeekBar.progress}%"
                }
                if (!durationSeekBar.isPressed) {
                    durationSeekBar.progress = it.durationSec
                    durationValue.text = "${it.durationSec} сек"
                }
                if (!flashlightSeekBar.isPressed) {
                    flashlightSeekBar.progress = it.flashlightSpeedMs
                    flashlightValue.text = it.flashlightSpeedMs.toString()
                }
            }
        }
    }

    private fun setupListeners() {
        setupSeekBarListeners()
        setupSpinnerListener()
        testSignalButton.setOnClickListener {
            viewModel.contactSettings.value?.let { currentSettings ->
                Log.d("SettingsActivity", "Test button clicked! Settings: $currentSettings")
                signalManager.startSignal(currentSettings)
            }
        }
    }

    private fun setupSeekBarListeners() {
        val seekBarListener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    when (seekBar?.id) {
                        R.id.volumeSeekBar -> volumeValue.text = "$progress%"
                        R.id.durationSeekBar -> durationValue.text = "$progress сек"
                        R.id.flashlightSeekBar -> flashlightValue.text = progress.toString()
                    }
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                val settings = viewModel.contactSettings.value ?: return
                val updatedSettings = when (seekBar?.id) {
                    R.id.volumeSeekBar -> settings.copy(volume = seekBar.progress.toFloat() / 100f)
                    R.id.durationSeekBar -> settings.copy(durationSec = seekBar.progress)
                    R.id.flashlightSeekBar -> settings.copy(flashlightSpeedMs = seekBar.progress)
                    else -> settings
                }
                viewModel.updateSettings(updatedSettings)
            }
        }
        volumeSeekBar.setOnSeekBarChangeListener(seekBarListener)
        durationSeekBar.setOnSeekBarChangeListener(seekBarListener)
        flashlightSeekBar.setOnSeekBarChangeListener(seekBarListener)
    }

    private fun setupSpinnerListener() {
        val soundFiles = R.raw::class.java.fields.map { it.name }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, soundFiles)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        soundSpinner.adapter = adapter

        viewModel.contactSettings.observe(this) { settings ->
            settings?.let {
                if (!soundSpinner.isPressed) {
                    val position = soundFiles.indexOf(it.soundResourceName)
                    if (position != -1) {
                        soundSpinner.setSelection(position)
                    }
                }
            }
        }

        soundSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val settings = viewModel.contactSettings.value ?: return
                val selectedSound = soundFiles[position]
                if (settings.soundResourceName != selectedSound) {
                    viewModel.updateSettings(settings.copy(soundResourceName = selectedSound))
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }
}