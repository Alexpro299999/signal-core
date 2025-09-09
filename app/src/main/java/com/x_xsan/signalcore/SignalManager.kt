
import android.annotation.SuppressLint
import android.content.Context
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import androidx.annotation.RequiresApi
import com.x_xsan.signalcore.ContactSettings
import com.x_xsan.signalcore.R
import kotlinx.coroutines.*

class SignalManager(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val vibrator = (context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator)

    private var signalJob: Job? = null
    private var flashlightJob: Job? = null
    private var ringtone: Ringtone? = null

    @RequiresApi(Build.VERSION_CODES.P)
    fun startSignal(settings: ContactSettings) {
        signalJob?.cancel()

        signalJob = CoroutineScope(Dispatchers.Default).launch {
            Log.d("SignalManager", "Starting signal with settings: $settings")
            startVibration()
            startFlashlight(settings.flashlightSpeedMs)
            startSound(settings.soundResourceName, settings.volume)

            delay(settings.durationSec * 1000L)

            Log.d("SignalManager", "Auto-stopping signal.")
            stopSignal()
        }
    }

    private fun stopSignal() {
        stopVibration()
        stopFlashlight()
        stopSound()
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun startSound(soundName: String, volume: Float) {
        try {
            val resourceId = context.resources.getIdentifier(soundName, "raw", context.packageName)
            if (resourceId == 0) {
                Log.e("SignalManager", "Sound resource not found: $soundName")
                return
            }

            val soundUri = Uri.parse("android.resource://${context.packageName}/$resourceId")
            ringtone = RingtoneManager.getRingtone(context, soundUri)

            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .build()
            ringtone?.audioAttributes = audioAttributes

            val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            val newVolume = (maxVolume * volume).toInt()
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, newVolume, 0)
            ringtone?.isLooping = true
            ringtone?.play()
        } catch (e: Exception) {
            Log.e("SignalManager", "Failed to play sound", e)
        }
    }

    private fun startFlashlight(speedMs: Int) {
        flashlightJob?.cancel()
        try {
            val cameraId = cameraManager.cameraIdList[0]
            flashlightJob = CoroutineScope(Dispatchers.Default).launch {
                val delayTime = (1000 / speedMs / 2).toLong()
                while (isActive) {
                    cameraManager.setTorchMode(cameraId, true); delay(delayTime)
                    cameraManager.setTorchMode(cameraId, false); delay(delayTime)
                }
            }
        } catch (e: Exception) {
            Log.e("SignalManager", "Failed to start flashlight", e)
        }
    }
    private fun startFlashlight() {
        flashlightJob?.cancel()
        try {
            val cameraId = cameraManager.cameraIdList[0]
            flashlightJob = CoroutineScope(Dispatchers.Default).launch {
                while (isActive) {
                    cameraManager.setTorchMode(cameraId, true); delay(250)
                    cameraManager.setTorchMode(cameraId, false); delay(250)
                }
            }
        } catch (e: Exception) {
            Log.e("SignalManager", "Failed to start flashlight", e)
        }
    }

    private fun startVibration() {
        if (vibrator.hasVibrator()) {
            val vibrationEffect = VibrationEffect.createWaveform(longArrayOf(500, 500), 0)
            vibrator.vibrate(vibrationEffect)
        }
    }

    private fun stopSound() { ringtone?.stop() }
    private fun stopVibration() { vibrator.cancel() }
    private fun stopFlashlight() {
        flashlightJob?.cancel()
        try {
            cameraManager.setTorchMode(cameraManager.cameraIdList[0], false)
        } catch (e: Exception) {}
    }
}