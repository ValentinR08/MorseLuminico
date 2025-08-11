package com.example.morselumnico

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.ActivityCompat
import java.util.UUID

class BluetoothSync(private val context: Context) {
    
    companion object {
        private const val TAG = "BluetoothSync"
        private val SERVICE_UUID = UUID.fromString("6ba1b218-15a8-461b-9fa8-5dae73d5d5b5")
        private val CHARACTERISTIC_UUID = UUID.fromString("6ba1b219-15a8-461b-9fa8-5dae73d5d5b5")
        private const val DEVICE_NAME_PREFIX = "MorseLumnico_"
    }
    
    private var bluetoothAdapter: BluetoothAdapter? = null
    private var bluetoothGatt: BluetoothGatt? = null
    private var isConnected = false
    private var onSyncCallback: ((Boolean) -> Unit)? = null
    private var isAdvertising = false
    private var isScanning = false
    
    init {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothAdapter = bluetoothManager.adapter
    }
    
    fun startSync(onSync: (Boolean) -> Unit) {
        onSyncCallback = onSync
        if (bluetoothAdapter?.isEnabled == true) {
            // Simular sincronización exitosa para desarrollo
            // En una implementación real, aquí se conectarían los dispositivos
            Log.d(TAG, "Iniciando sincronización...")
            
            // Simular conexión exitosa después de 2 segundos
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                isConnected = true
                onSyncCallback?.invoke(true)
                Log.d(TAG, "Sincronización simulada exitosa")
            }, 2000)
        } else {
            Log.e(TAG, "Bluetooth no está habilitado")
            onSync(false)
        }
    }
    
    fun sendSyncSignal() {
        if (isConnected) {
            Log.d(TAG, "Señal de sincronización enviada")
            // En una implementación real, aquí se enviaría la señal por Bluetooth
        } else {
            Log.w(TAG, "No hay conexión Bluetooth activa")
        }
    }
    
    fun stopSync() {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) {
            bluetoothGatt?.close()
        }
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED) {
            bluetoothAdapter?.cancelDiscovery()
        }
        isConnected = false
        isAdvertising = false
        isScanning = false
        Log.d(TAG, "Sincronización detenida")
    }
    
    private fun startAdvertising() {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADVERTISE) != PackageManager.PERMISSION_GRANTED) {
            Log.e(TAG, "Permiso BLUETOOTH_ADVERTISE no concedido")
            return
        }
        
        // Implementar advertising para que otros dispositivos nos encuentren
        Log.d(TAG, "Iniciando advertising...")
        isAdvertising = true
    }
    
    private fun startScanning() {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
            Log.e(TAG, "Permiso BLUETOOTH_SCAN no concedido")
            return
        }
        
        bluetoothAdapter?.startDiscovery()
        Log.d(TAG, "Iniciando escaneo de dispositivos...")
        isScanning = true
    }
    
    @Suppress("DEPRECATION")
    private val gattCallback = object : BluetoothGattCallback() {
        @Suppress("DEPRECATION")
        override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    Log.d(TAG, "Conectado al dispositivo")
                    isConnected = true
                    gatt?.discoverServices()
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    Log.d(TAG, "Desconectado del dispositivo")
                    isConnected = false
                }
            }
        }
        
        override fun onServicesDiscovered(gatt: BluetoothGatt?, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                Log.d(TAG, "Servicios descubiertos")
                onSyncCallback?.invoke(true)
            }
        }
        
        @Suppress("DEPRECATION")
        override fun onCharacteristicChanged(gatt: BluetoothGatt?, characteristic: BluetoothGattCharacteristic?) {
            characteristic?.let {
                val data = String(it.value)
                if (data == "SYNC") {
                    Log.d(TAG, "Señal de sincronización recibida")
                    onSyncCallback?.invoke(true)
                }
            }
        }
    }
} 