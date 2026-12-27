package com.chevi.app.audio

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.chevi.app.diagnostics.CheviLogger

data class AudioDiagnostics(
    val earbudsConnected: Boolean,
    val connectedBudsName: String?,
    val outputDevices: List<String>,
    val inputDevices: List<String>,
    val bluetoothScoAvailable: Boolean,
    val activeMicRoute: String,
    val activeOutputRoute: String,
)

/**
 * Manages audio routing between Bluetooth earbuds and the phone:
 * - Routes speech recognition input through the Bluetooth earbud mic (SCO / BLE / communication device)
 *   when connected and enabled, falling back cleanly to the phone mic.
 * - Restores MODE_NORMAL media audio after listening so TTS plays over high-quality A2DP on the earbuds
 *   rather than low-bitrate HFP call audio, and never plays on the phone speaker while buds are connected.
 */
class AudioRouter(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(AudioManager::class.java)

    @Volatile
    private var scoStarted = false

    @Volatile
    private var commDeviceSet = false

    @Volatile
    private var cachedBtDeviceName: String? = null

    fun refreshBluetoothProfileName(onFound: (() -> Unit)? = null) {
        if (!hasBluetoothConnectPermission()) return
        try {
            val btManager = appContext.getSystemService(BluetoothManager::class.java)
            val adapter: BluetoothAdapter = btManager?.adapter ?: return
            if (!adapter.isEnabled) return
            val listener = object : BluetoothProfile.ServiceListener {
                @SuppressLint("MissingPermission")
                override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                    try {
                        val name = proxy.connectedDevices.firstOrNull()?.name?.trim()
                        if (!name.isNullOrBlank()) {
                            cachedBtDeviceName = name
                            onFound?.invoke()
                        }
                    } finally {
                        adapter.closeProfileProxy(profile, proxy)
                    }
                }

                override fun onServiceDisconnected(profile: Int) {}
            }
            adapter.getProfileProxy(appContext, listener, BluetoothProfile.A2DP)
            adapter.getProfileProxy(appContext, listener, BluetoothProfile.HEADSET)
        } catch (e: Exception) {
            CheviLogger.w("AudioRouter", "Bluetooth profile query failed", e)
        }
    }

    fun isHoldingCommAudio(): Boolean = commDeviceSet || scoStarted

    fun isEarbudsConnected(): Boolean {
        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        return outputs.any { isBluetoothOutputType(it.type) }
    }

    /**
     * Prepares the microphone route before starting SpeechRecognizer.
     * Returns true if Bluetooth mic routing was activated.
     */
    fun beginVoiceInput(preferBluetoothMic: Boolean): Boolean {
        if (!preferBluetoothMic || !isEarbudsConnected()) {
            CheviLogger.i("AudioRouter", "Using phone mic (preferBt=$preferBluetoothMic, buds=${isEarbudsConnected()})")
            return false
        }
        if (isHoldingCommAudio()) {
            CheviLogger.i("AudioRouter", "Reusing active Bluetooth communication audio route")
            return true
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val candidates = audioManager.availableCommunicationDevices
            val btComm = candidates.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET || it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
            }
            if (btComm != null) {
                audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
                val ok = audioManager.setCommunicationDevice(btComm)
                commDeviceSet = ok
                CheviLogger.i("AudioRouter", "API 31+ setCommunicationDevice(${deviceLabel(btComm)}) -> $ok")
                if (ok) return true
            }
            // Fallback to normal mode if device doesn't expose a BT communication device.
            audioManager.mode = AudioManager.MODE_NORMAL
            return false
        }

        @Suppress("DEPRECATION")
        if (audioManager.isBluetoothScoAvailableOffCall) {
            return try {
                audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
                @Suppress("DEPRECATION")
                audioManager.isBluetoothScoOn = true
                @Suppress("DEPRECATION")
                audioManager.startBluetoothSco()
                scoStarted = true
                CheviLogger.i("AudioRouter", "Started legacy Bluetooth SCO for earbud mic")
                true
            } catch (e: Exception) {
                CheviLogger.w("AudioRouter", "Failed to start Bluetooth SCO, using phone mic", e)
                endVoiceInputAndRestoreMedia()
                false
            }
        }
        return false
    }

    /**
     * Tears down call/SCO mode immediately after recognition so TTS and music
     * play over high-quality A2DP media audio on the connected earbuds.
     */
    fun endVoiceInputAndRestoreMedia() {
        try {
            var hadCommRoute = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && commDeviceSet) {
                audioManager.clearCommunicationDevice()
                commDeviceSet = false
                hadCommRoute = true
                CheviLogger.i("AudioRouter", "Cleared communication device; restored A2DP media route")
            }
            if (scoStarted) {
                @Suppress("DEPRECATION")
                audioManager.stopBluetoothSco()
                @Suppress("DEPRECATION")
                audioManager.isBluetoothScoOn = false
                scoStarted = false
                hadCommRoute = true
                CheviLogger.i("AudioRouter", "Stopped legacy Bluetooth SCO; restored A2DP media route")
            }
            // Only restore MODE_NORMAL if WE owned the comm route, so active phone/WhatsApp calls aren't disrupted.
            if (hadCommRoute && audioManager.mode != AudioManager.MODE_NORMAL) {
                audioManager.mode = AudioManager.MODE_NORMAL
            }
        } catch (e: Exception) {
            CheviLogger.w("AudioRouter", "Error restoring media audio route", e)
        }
    }

    fun audioAttributesForTts(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

    fun registerDeviceCallback(onChanged: () -> Unit): AudioDeviceCallback {
        val cb = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) = onChanged()
            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) = onChanged()
        }
        audioManager.registerAudioDeviceCallback(cb, Handler(Looper.getMainLooper()))
        return cb
    }

    fun unregisterDeviceCallback(cb: AudioDeviceCallback) {
        audioManager.unregisterAudioDeviceCallback(cb)
    }

    @SuppressLint("MissingPermission")
    fun getDiagnostics(): AudioDiagnostics {
        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val inputs = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
        val btOutputs = outputs.filter { isBluetoothOutputType(it.type) }
        val btInputs = inputs.filter { isBluetoothInputType(it.type) }
        val budsConnected = btOutputs.isNotEmpty()
        if (!budsConnected) {
            cachedBtDeviceName = null
        }

        val audioProduct = if (hasBluetoothConnectPermission()) {
            btOutputs.firstNotNullOfOrNull { it.productName?.toString()?.trim()?.takeIf { n -> n.isNotBlank() } }
        } else {
            null
        }
        val budsName = if (budsConnected) (cachedBtDeviceName ?: audioProduct ?: "Bluetooth Earbuds") else null

        @Suppress("DEPRECATION")
        val scoSupported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            audioManager.availableCommunicationDevices.any {
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET || it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
            }
        } else {
            audioManager.isBluetoothScoAvailableOffCall
        }

        val activeMic = when {
            commDeviceSet || scoStarted -> "Bluetooth earbud mic (SCO/BLE)"
            budsConnected && scoSupported -> "Bluetooth earbud mic ready (when listening)"
            else -> "Phone mic"
        }
        val activeOut = if (budsConnected) {
            "${budsName ?: "Bluetooth earbuds"} (A2DP media)"
        } else {
            "Phone speaker (no earbuds connected)"
        }

        return AudioDiagnostics(
            earbudsConnected = budsConnected,
            connectedBudsName = budsName,
            outputDevices = outputs.map { deviceLabel(it) }.distinct(),
            inputDevices = (btInputs + inputs.filter { !isBluetoothInputType(it.type) })
                .map { deviceLabel(it) }
                .distinct(),
            bluetoothScoAvailable = scoSupported,
            activeMicRoute = activeMic,
            activeOutputRoute = activeOut,
        )
    }

    private fun hasBluetoothConnectPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED

    private fun deviceLabel(info: AudioDeviceInfo): String {
        val typeName = when (info.type) {
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "BT A2DP"
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "BT SCO"
            AudioDeviceInfo.TYPE_BLE_HEADSET -> "BLE Headset"
            AudioDeviceInfo.TYPE_BLE_SPEAKER -> "BLE Speaker"
            AudioDeviceInfo.TYPE_BUILTIN_MIC -> "Built-in Mic"
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Phone Speaker"
            AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "Earpiece"
            AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired Headset"
            else -> "Type ${info.type}"
        }
        val product = if (hasBluetoothConnectPermission()) info.productName?.toString().orEmpty() else ""
        return if (product.isNotBlank()) "$typeName ($product)" else typeName
    }

    private fun isBluetoothOutputType(type: Int): Boolean =
        type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
            type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
            type == AudioDeviceInfo.TYPE_BLE_SPEAKER ||
            type == AudioDeviceInfo.TYPE_HEARING_AID

    private fun isBluetoothInputType(type: Int): Boolean =
        type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
            type == AudioDeviceInfo.TYPE_BLE_HEADSET
}
