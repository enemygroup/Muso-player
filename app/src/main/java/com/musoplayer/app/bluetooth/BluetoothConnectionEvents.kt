package com.musoplayer.app.bluetooth

import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** A Bluetooth audio device connected or disconnected. */
sealed interface BluetoothEvent {
    val address: String

    data class Connected(override val address: String, val name: String) : BluetoothEvent
    data class Disconnected(override val address: String) : BluetoothEvent
}

/**
 * Listens for Bluetooth ACL connect and disconnect broadcasts while the app is open,
 * and turns them into [BluetoothEvent]s. Only audio devices (earbuds, headsets, speakers) are passed on.
 */
object BluetoothConnectionEvents {

    private val _events = MutableSharedFlow<BluetoothEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<BluetoothEvent> = _events.asSharedFlow()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            @Suppress("DEPRECATION")
            val device: BluetoothDevice = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE) ?: return
            val isAudioDevice = try {
                device.bluetoothClass?.majorDeviceClass == BluetoothClass.Device.Major.AUDIO_VIDEO
            } catch (_: SecurityException) {
                true // Runtime permission may still be resolving; only accept these system Bluetooth actions.
            }
            if (!isAudioDevice) return
            val address = try { device.address } catch (_: SecurityException) { null } ?: return
            when (intent.action) {
                BluetoothDevice.ACTION_ACL_CONNECTED ->
                    _events.tryEmit(BluetoothEvent.Connected(address, readName(device)))
                BluetoothDevice.ACTION_ACL_DISCONNECTED ->
                    _events.tryEmit(BluetoothEvent.Disconnected(address))
                BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
                BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, BluetoothProfile.STATE_DISCONNECTED)
                    if (state == BluetoothProfile.STATE_CONNECTED) {
                        _events.tryEmit(BluetoothEvent.Connected(address, readName(device)))
                    } else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                        _events.tryEmit(BluetoothEvent.Disconnected(address))
                    }
                }
            }
        }
    }

    /** Device name needs BLUETOOTH_CONNECT on Android 12+. Without it we show a generic name. */
    private fun readName(device: BluetoothDevice): String =
        try {
            device.name?.takeIf { it.isNotBlank() } ?: GENERIC_NAME
        } catch (e: SecurityException) {
            GENERIC_NAME
        }

    fun register(context: Context) {
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
        }
        ContextCompat.registerReceiver(
            context.applicationContext,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED,
        )
    }

    fun unregister(context: Context) {
        try {
            context.applicationContext.unregisterReceiver(receiver)
        } catch (e: IllegalArgumentException) {
            // Already unregistered.
        }
    }

    private const val GENERIC_NAME = "Bluetooth device"
}
