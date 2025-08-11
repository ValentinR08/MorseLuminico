package com.example.morselumnico

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.morselumnico.databinding.ActivityReceiveBinding
import android.util.Log

typealias Pulse = Pair<Long, Boolean> // (timestamp, isBright)

class ReceiveActivity : AppCompatActivity(), SensorEventListener {
    private lateinit var binding: ActivityReceiveBinding
    private lateinit var sensorManager: SensorManager
    private lateinit var bluetoothSync: BluetoothSync
    private var lightSensor: Sensor? = null
    private val events = mutableListOf<Pulse>()
    private var threshold = 50f // Se calibrará dinámicamente
    private var isListening = false
    private var isSynced = false
    private var messageEvents = mutableListOf<Pulse>()
    private var messageComplete = false
    private var isWaitingForStart = true
    private var isReceivingMessage = false
    private var startPulseCount = 0
    private var endPulseCount = 0
    private var startDetected = false
    private var isCalibrating = false
    private val calibrationReadings = mutableListOf<Float>()
    private var autoSyncEnabled = true
    private var isCalibrated = false

    companion object {
        private const val SENSOR_PERMISSION_REQUEST = 101
        private const val BLUETOOTH_PERMISSION_REQUEST = 102
        private const val UNIT = 400L // debe coincidir con TransmitActivity
        private const val PREAMBLE_DURATION = 9 * UNIT // 9×UNIT para detectar preámbulo
        private const val POSTAMBLE_DURATION = 9 * UNIT // 9×UNIT para detectar postámbulo
        private const val AUTO_SYNC_DELAY = 3000L // 3 segundos para auto-sincronización
        private val MORSE_MAP = mapOf(
            ".-" to 'A', "-..." to 'B', "-.-." to 'C', "-.." to 'D',
            "." to 'E', "..-." to 'F', "--." to 'G', "...." to 'H',
            ".." to 'I', ".---" to 'J', "-.-" to 'K', ".-.." to 'L',
            "--" to 'M', "-." to 'N', "---" to 'O', ".--." to 'P',
            "--.-" to 'Q', ".-." to 'R', "..." to 'S', "-" to 'T',
            "..-" to 'U', "...-" to 'V', ".--" to 'W', "-..-" to 'X',
            "-.--" to 'Y', "--.." to 'Z'
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        android.util.Log.d("ReceiveActivity", "onCreate iniciado")
        
        try {
            binding = ActivityReceiveBinding.inflate(layoutInflater)
            setContentView(binding.root)
            android.util.Log.d("ReceiveActivity", "Layout cargado correctamente")

            // Configurar botón de regreso en la ActionBar
            supportActionBar?.apply {
                setDisplayHomeAsUpEnabled(true)
                title = "Recibir"
            }

            sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
            lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)
            bluetoothSync = BluetoothSync(this)

            setupUI()
            android.util.Log.d("ReceiveActivity", "onCreate completado")
        } catch (e: Exception) {
            android.util.Log.e("ReceiveActivity", "Error en onCreate: ${e.message}")
            throw e
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun setupUI() {
        binding.btnStart.setOnClickListener {
            if (checkSensorPermission() && checkBluetoothPermission()) {
                if (isSynced && isCalibrated) {
                    startListening()
                } else {
                    startAutoSync()
                }
            } else {
                requestPermissions()
            }
        }
        
        binding.btnStop.setOnClickListener {
            stopListening()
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
        
        // Iniciar calibración automática
        startListening()
    }

    private fun startListening() {
        if (lightSensor == null) {
            Toast.makeText(this, "Sensor de luz no disponible", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Calibración dinámica del umbral
        isCalibrating = true
        calibrationReadings.clear()
        binding.statusText.text = "Calibrando sensor de luz..."
        Toast.makeText(this, "Calibrando sensor de luz...", Toast.LENGTH_SHORT).show()
        
        // Medir nivel de luz ambiente durante 1 segundo
        sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_FASTEST)
        
        // Después de 1 segundo, calcular umbral y comenzar recepción
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            if (calibrationReadings.isNotEmpty()) {
                val average = calibrationReadings.average().toFloat()
                threshold = average + 50f
                Log.d("ReceiveActivity", "Umbral calibrado: $threshold (promedio: $average)")
                
                // Resetear variables para recepción
                events.clear()
                messageEvents.clear()
                isListening = true
                messageComplete = false
                isWaitingForStart = true
                isReceivingMessage = false
                startPulseCount = 0
                endPulseCount = 0
                startDetected = false
                isCalibrating = false
                isCalibrated = true
                
                binding.btnStart.isEnabled = false
                binding.btnStop.isEnabled = true
                binding.statusText.text = "Esperando preámbulo..."
                binding.syncStatus.text = "Estado: Listo para recibir ✓"
                binding.syncStatus.setTextColor(getColor(android.R.color.holo_green_dark))
                Toast.makeText(this, "Calibración completada - Esperando preámbulo...", Toast.LENGTH_SHORT).show()
            }
        }, 1000)
    }

    private fun stopListening() {
        isListening = false
        sensorManager.unregisterListener(this)
        binding.btnStart.isEnabled = true
        binding.btnStop.isEnabled = false
        binding.statusText.text = "Detenido"
        
        // Decodificar el mensaje recibido
        val decoded = if (messageComplete) {
            // Si el mensaje se completó automáticamente, ya está decodificado
            binding.decodedText.text.toString().replace("Mensaje: ", "")
        } else if (messageEvents.isNotEmpty()) {
            decodePulsesWithTolerance(messageEvents)
        } else {
            "No se detectó mensaje"
        }
        binding.decodedText.text = "Mensaje: $decoded"
        Toast.makeText(this, "Recepción detenida", Toast.LENGTH_SHORT).show()
    }

    override fun onSensorChanged(event: SensorEvent) {
        val now = System.currentTimeMillis()
        val bright = event.values[0] > threshold
        
        // Actualizar UI
        binding.luxValue.text = "Lux: ${event.values[0].toInt()}"
        
        if (isCalibrating) {
            // Durante calibración, solo recolectar lecturas
            calibrationReadings.add(event.values[0])
            return
        }
        
        if (!isListening) return
        
        // Solo registrar cambios de estado (timestamp, isBright)
        if (events.isEmpty() || events.last().second != bright) {
            events.add(now to bright)
            Log.d("MorseRX", "Cambio: ${if (bright) "ON" else "OFF"} a $now")
            
            if (isWaitingForStart && !startDetected) {
                // Buscar preámbulo (pulso largo)
                if (bright && events.size >= 2) {
                    val lastEvent = events[events.size - 2]
                    val duration = now - lastEvent.first
                    
                    if (duration >= PREAMBLE_DURATION) {
                        // ¡Preámbulo detectado!
                        startDetected = true
                        isWaitingForStart = false
                        isReceivingMessage = true
                        messageEvents.clear()
                        binding.statusText.text = "Preámbulo detectado - Recibiendo mensaje..."
                        binding.syncStatus.text = "Estado: Recibiendo mensaje..."
                        binding.syncStatus.setTextColor(getColor(android.R.color.holo_blue_dark))
                        Toast.makeText(this, "¡Preámbulo detectado! Recibiendo mensaje...", Toast.LENGTH_SHORT).show()
                    }
                }
            } else if (isReceivingMessage && startDetected) {
                // Recibir mensaje
                messageEvents.add(now to bright)
                
                // Actualizar progreso para mensajes largos
                if (messageEvents.size % 10 == 0) {
                    binding.statusText.text = "Recibiendo mensaje... (${messageEvents.size} eventos)"
                }
                
                // Verificar si es postámbulo (pulso largo)
                if (bright && messageEvents.size >= 2) {
                    val lastEvent = messageEvents[messageEvents.size - 2]
                    val duration = now - lastEvent.first
                    
                    if (duration >= POSTAMBLE_DURATION) {
                        // ¡Postámbulo detectado! Mensaje completo
                        messageComplete = true
                        isReceivingMessage = false
                        binding.statusText.text = "Mensaje recibido completamente"
                        binding.syncStatus.text = "Estado: Decodificando mensaje..."
                        binding.syncStatus.setTextColor(getColor(android.R.color.holo_orange_dark))
                        Toast.makeText(this, "¡Mensaje recibido completamente!", Toast.LENGTH_SHORT).show()
                        
                        // Decodificar automáticamente
                        val decoded = decodePulsesWithTolerance(messageEvents)
                        binding.decodedText.text = "Mensaje: $decoded"
                        binding.syncStatus.text = "Estado: Listo para recibir ✓"
                        binding.syncStatus.setTextColor(getColor(android.R.color.holo_green_dark))
                        
                        // Detener escucha
                        sensorManager.unregisterListener(this)
                    }
                }
                
                binding.eventCount.text = "Eventos del mensaje: ${messageEvents.size}"
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun decodePulsesWithTolerance(pulses: List<Pulse>): String {
        if (pulses.size < 2) return "Sin datos suficientes"
        
        val morseSymbols = mutableListOf<String>()
        var currentSymbol = ""
        var debugInfo = ""
        
        for (i in 0 until pulses.size - 1) {
            val (startTime, isBright) = pulses[i]
            val (endTime, _) = pulses[i + 1]
            val duration = endTime - startTime
            
            if (isBright) {
                // Es un pulso de luz - mapear con tolerancias robustas
                val symbol = when {
                    // Punto: 1×UNIT ± 150 ms
                    duration in (UNIT - 150)..(UNIT + 150) -> "."
                    // Raya: 3×UNIT ± 300 ms
                    duration in (3 * UNIT - 300)..(3 * UNIT + 300) -> "-"
                    else -> "?" // Pulso fuera de rango, ignorar
                }
                if (symbol != "?") {
                    currentSymbol += symbol
                    debugInfo += "Pulso: $symbol (${duration}ms) "
                }
            } else {
                // Es un espacio - mapear con tolerancias robustas
                when {
                    // Espacio entre elementos (0-2×UNIT) - continuar símbolo
                    duration < UNIT * 2 -> {
                        debugInfo += "Espacio corto (${duration}ms) "
                    }
                    // Separación de letra: 3×UNIT ± 300 ms
                    duration in (3 * UNIT - 300)..(3 * UNIT + 300) -> {
                        if (currentSymbol.isNotEmpty()) {
                            morseSymbols.add(currentSymbol)
                            debugInfo += "Fin símbolo: $currentSymbol "
                            currentSymbol = ""
                        }
                    }
                    // Separación de palabra: 7×UNIT ± 400 ms
                    duration in (7 * UNIT - 400)..(7 * UNIT + 400) -> {
                        if (currentSymbol.isNotEmpty()) {
                            morseSymbols.add(currentSymbol)
                            debugInfo += "Fin símbolo: $currentSymbol + espacio "
                            currentSymbol = ""
                        }
                        morseSymbols.add(" ")
                    }
                    else -> {
                        // Espacio muy largo - fin de mensaje
                        if (currentSymbol.isNotEmpty()) {
                            morseSymbols.add(currentSymbol)
                            debugInfo += "Fin símbolo: $currentSymbol + fin mensaje "
                            currentSymbol = ""
                        }
                        messageComplete = true
                    }
                }
            }
        }
        
        // Agregar el último símbolo si existe
        if (currentSymbol.isNotEmpty()) {
            morseSymbols.add(currentSymbol)
            debugInfo += "Último símbolo: $currentSymbol "
        }
        
        // Convertir símbolos Morse a texto
        val result = morseSymbols.joinToString("") { symbol ->
            if (symbol == " ") " " else MORSE_MAP[symbol]?.toString() ?: "?"
        }
        
        // Log para debug
        Log.d("ReceiveActivity", "Debug: $debugInfo")
        Log.d("ReceiveActivity", "Morse: ${morseSymbols.joinToString(" ")}")
        Log.d("ReceiveActivity", "Resultado: $result")
        
        return result
    }

    private fun checkSensorPermission(): Boolean {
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
        
        if (!checkSensorPermission()) {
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
                SENSOR_PERMISSION_REQUEST
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == SENSOR_PERMISSION_REQUEST) {
            if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                Toast.makeText(this, "Permisos concedidos", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Se requieren permisos para usar la aplicación", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isListening) {
            sensorManager.unregisterListener(this)
        }
        bluetoothSync.stopSync()
    }
}