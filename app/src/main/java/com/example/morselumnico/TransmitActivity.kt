package com.example.morselumnico

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.morselumnico.databinding.ActivityTransmitBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class TransmitActivity : AppCompatActivity() {
    private lateinit var binding: ActivityTransmitBinding
    private var cameraId: String? = null
    private lateinit var cameraManager: CameraManager
    private lateinit var bluetoothSync: BluetoothSync
    private var isSynced = false
    private var isCalibrated = false
    private var autoSyncEnabled = true

    companion object {
        private const val CAMERA_PERMISSION_REQUEST = 100
        private const val BLUETOOTH_PERMISSION_REQUEST = 101
        private const val UNIT = 400L // Aumentado para mejor margen al sensor
        private const val AUTO_SYNC_DELAY = 3000L // 3 segundos para auto-sincronización
        private val MORSE_MAP = mapOf(
            'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..",
            'E' to ".", 'F' to "..-.", 'G' to "--.", 'H' to "....",
            'I' to "..", 'J' to ".---", 'K' to "-.-", 'L' to ".-..",
            'M' to "--", 'N' to "-.", 'O' to "---", 'P' to ".--.",
            'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-",
            'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-",
            'Y' to "-.--", 'Z' to "--..", ' ' to " "
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        android.util.Log.d("TransmitActivity", "onCreate iniciado")
        
        try {
            binding = ActivityTransmitBinding.inflate(layoutInflater)
            setContentView(binding.root)
            android.util.Log.d("TransmitActivity", "Layout cargado correctamente")

            // Configurar botón de regreso en la ActionBar
            supportActionBar?.apply {
                setDisplayHomeAsUpEnabled(true)
                title = "Transmitir"
            }

            cameraManager = getSystemService(CAMERA_SERVICE) as CameraManager
            bluetoothSync = BluetoothSync(this)
            setupCamera()
            setupUI()
            android.util.Log.d("TransmitActivity", "onCreate completado")
        } catch (e: Exception) {
            android.util.Log.e("TransmitActivity", "Error en onCreate: ${e.message}")
            throw e
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun setupCamera() {
        cameraId = cameraManager.cameraIdList.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }

    private fun setupUI() {
        binding.btnSend.setOnClickListener {
            if (checkCameraPermission() && checkBluetoothPermission()) {
                if (isSynced && isCalibrated) {
                    sendMorseMessage()
                } else {
                    startAutoSync()
                }
            } else {
                requestPermissions()
            }
        }
        
        // Configurar el EditText para convertir automáticamente a mayúsculas
        binding.inputMessage.setOnEditorActionListener { _, _, _ ->
            binding.inputMessage.setText(binding.inputMessage.text.toString().uppercase())
            false
        }
        
        // Iniciar sincronización automática después de 3 segundos
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            if (autoSyncEnabled && !isSynced) {
                startAutoSync()
            }
        }, AUTO_SYNC_DELAY)
    }

    private fun startAutoSync() {
        binding.syncStatus.text = "Estado: Sincronizando automáticamente..."
        binding.syncStatus.setTextColor(getColor(android.R.color.holo_blue_dark))
        Toast.makeText(this, "Iniciando sincronización automática...", Toast.LENGTH_SHORT).show()
        
        bluetoothSync.startSync { synced ->
            isSynced = synced
            runOnUiThread {
                if (synced) {
                    // Después de sincronización exitosa, iniciar calibración automática
                    startAutoCalibration()
                } else {
                    Toast.makeText(this, "Error en sincronización automática", Toast.LENGTH_SHORT).show()
                    binding.syncStatus.text = "Estado: Error en sincronización ✗"
                    binding.syncStatus.setTextColor(getColor(android.R.color.holo_red_dark))
                    
                    // Reintentar en 5 segundos
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        if (autoSyncEnabled && !isSynced) {
                            startAutoSync()
                        }
                    }, 5000)
                }
            }
        }
    }

    private fun startAutoCalibration() {
        binding.syncStatus.text = "Estado: Calibrando automáticamente..."
        binding.syncStatus.setTextColor(getColor(android.R.color.holo_orange_dark))
        
        // Simular calibración automática
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            isCalibrated = true
            runOnUiThread {
                Toast.makeText(this, "Calibración automática completada", Toast.LENGTH_SHORT).show()
                binding.syncStatus.text = "Estado: Listo para transmitir ✓"
                binding.syncStatus.setTextColor(getColor(android.R.color.holo_green_dark))
                binding.btnSend.text = "Enviar Mensaje"
            }
        }, 2000)
    }

    private fun sendMorseMessage() {
        val text = binding.inputMessage.text.toString().uppercase()
        if (text.isEmpty()) {
            Toast.makeText(this, "Por favor ingresa un mensaje", Toast.LENGTH_SHORT).show()
            return
        }

        val morseSeq = text.mapNotNull { MORSE_MAP[it] }
        if (morseSeq.isEmpty()) {
            Toast.makeText(this, "No se encontraron caracteres válidos", Toast.LENGTH_SHORT).show()
            return
        }

        cameraId?.let { id ->
            binding.btnSend.isEnabled = false
            
            // Enviar señal de sincronización por Bluetooth
            bluetoothSync.sendSyncSignal()
            
            // Garantizar arranque inmediato de la coroutine
            CoroutineScope(Dispatchers.Default).launch {
                try {
                    runOnUiThread {
                        Toast.makeText(this@TransmitActivity, "Transmitiendo mensaje...", Toast.LENGTH_SHORT).show()
                        binding.syncStatus.text = "Estado: Transmitiendo..."
                        binding.syncStatus.setTextColor(getColor(android.R.color.holo_blue_dark))
                    }
                    
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        // PREÁMBULO: flash largo para sincronizar receptor
                        cameraManager.setTorchMode(id, true)
                        delay(UNIT * 10)      // 10×UNIT encendido (4 segundos)
                        cameraManager.setTorchMode(id, false)
                        delay(UNIT * 5)       // 5×UNIT apagado (2 segundos)
                        
                        // Transmitir el mensaje con optimización para mensajes largos
                        var charCount = 0
                        for (symbol in morseSeq) {
                            if (symbol == " ") {
                                delay(UNIT * 7) // Espacio entre palabras (7×UNIT)
                                charCount++
                                continue
                            }
                            
                            for (c in symbol) {
                                val dur = if (c == '.') UNIT else UNIT * 3
                                cameraManager.setTorchMode(id, true)
                                delay(dur)
                                cameraManager.setTorchMode(id, false)
                                delay(UNIT) // 1×UNIT entre elementos
                            }
                            delay(UNIT * 3) // 3×UNIT entre letras
                            charCount++
                            
                            // Actualizar progreso cada 5 caracteres para mensajes largos
                            if (charCount % 5 == 0) {
                                runOnUiThread {
                                    binding.syncStatus.text = "Estado: Transmitiendo... ($charCount/${morseSeq.size})"
                                }
                            }
                        }
                        
                        // POSTÁMBULO: indicación de fin de mensaje
                        cameraManager.setTorchMode(id, true)
                        delay(UNIT * 10)
                        cameraManager.setTorchMode(id, false)
                        
                        runOnUiThread {
                            Toast.makeText(this@TransmitActivity, "Mensaje transmitido completamente", Toast.LENGTH_SHORT).show()
                            binding.syncStatus.text = "Estado: Listo para transmitir ✓"
                            binding.syncStatus.setTextColor(getColor(android.R.color.holo_green_dark))
                        }
                    }
                } catch (e: Exception) {
                    runOnUiThread {
                        Toast.makeText(this@TransmitActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                        binding.syncStatus.text = "Estado: Error en transmisión ✗"
                        binding.syncStatus.setTextColor(getColor(android.R.color.holo_red_dark))
                    }
                } finally {
                    runOnUiThread {
                        binding.btnSend.isEnabled = true
                    }
                }
            }
        } ?: run {
            Toast.makeText(this, "No se encontró flash disponible", Toast.LENGTH_SHORT).show()
        }
    }

    private fun checkCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun checkBluetoothPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.BLUETOOTH_CONNECT
        ) == PackageManager.PERMISSION_GRANTED &&
        ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.BLUETOOTH_SCAN
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestPermissions() {
        val permissions = mutableListOf<String>()
        
        if (!checkCameraPermission()) {
            permissions.add(Manifest.permission.CAMERA)
        }
        
        if (!checkBluetoothPermission()) {
            permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
            permissions.add(Manifest.permission.BLUETOOTH_SCAN)
            permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        
        if (permissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                this,
                permissions.toTypedArray(),
                CAMERA_PERMISSION_REQUEST
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == CAMERA_PERMISSION_REQUEST) {
            if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                Toast.makeText(this, "Permisos concedidos", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Se requieren permisos para usar la aplicación", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        bluetoothSync.stopSync()
    }
}
