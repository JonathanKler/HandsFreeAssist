package com.example.myapplication.speech

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build

data class MicDevice(
    val id: Int,
    val label: String,
    val typeName: String,
    val isExternal: Boolean
)

class MicrophoneManager(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun getAvailableMicrophones(): List<MicDevice> {
        val devices = mutableListOf<MicDevice>()

        // Default Built-in Phone Mic
        devices.add(
            MicDevice(
                id = -1,
                label = "Phone Built-in Microphone",
                typeName = "Built-in Mic",
                isExternal = false
            )
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val inputDevices = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
                inputDevices.forEach { dev ->
                    val typeName = when (dev.type) {
                        AudioDeviceInfo.TYPE_BUILTIN_MIC -> "Built-in Mic"
                        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth Wireless Mic"
                        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth Mic"
                        AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired External Mic"
                        AudioDeviceInfo.TYPE_USB_DEVICE -> "USB External Mic"
                        AudioDeviceInfo.TYPE_USB_HEADSET -> "USB Headset Mic"
                        else -> "External Input (${dev.type})"
                    }

                    if (dev.type != AudioDeviceInfo.TYPE_BUILTIN_MIC) {
                        val productName = dev.productName?.toString()?.trim()
                        val label = if (!productName.isNullOrEmpty()) {
                            "$productName ($typeName)"
                        } else {
                            "$typeName (ID: ${dev.id})"
                        }

                        devices.add(
                            MicDevice(
                                id = dev.id,
                                label = label,
                                typeName = typeName,
                                isExternal = true
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        return devices.distinctBy { it.label }
    }

    fun applyMicrophoneSelection(device: MicDevice) {
        if (device.isExternal) {
            try {
                audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
                audioManager.startBluetoothSco()
                audioManager.isBluetoothScoOn = true
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } else {
            try {
                audioManager.mode = AudioManager.MODE_NORMAL
                if (audioManager.isBluetoothScoOn) {
                    audioManager.stopBluetoothSco()
                    audioManager.isBluetoothScoOn = false
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
