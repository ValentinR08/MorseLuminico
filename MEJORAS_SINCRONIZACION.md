# Mejoras de Sincronización y Robustez - Morse Lumínico

## ✅ Mejoras Implementadas

### 1. **Ajuste de Unidad de Tiempo**
- **Antes**: UNIT = 150ms
- **Ahora**: UNIT = 400ms
- **Beneficio**: Mayor margen para el sensor, mejor detección

### 2. **Preámbulo y Postámbulo Largos**
```kotlin
// PREÁMBULO: flash largo para sincronizar receptor
cameraManager.setTorchMode(id, true)
delay(UNIT * 10)      // 10×UNIT encendido (4 segundos)
cameraManager.setTorchMode(id, false)
delay(UNIT * 5)       // 5×UNIT apagado (2 segundos)

// POSTÁMBULO: indicación de fin de mensaje
cameraManager.setTorchMode(id, true)
delay(UNIT * 10)      // 10×UNIT encendido (4 segundos)
cameraManager.setTorchMode(id, false)
```

### 3. **Arranque Inmediato de Coroutine**
- La coroutine se lanza **inmediatamente** al presionar el botón
- Evita retrasos iniciales en la transmisión
- Mejor sincronización entre dispositivos

### 4. **Calibración Dinámica del Umbral**
```kotlin
// Medir nivel de luz ambiente durante 1 segundo
// Calcular promedio y establecer umbral
threshold = promedio + 50f
```
- **Beneficio**: Adaptación automática a condiciones de luz
- **Duración**: 1 segundo de calibración
- **Muestras**: ~20 lecturas a SENSOR_DELAY_FASTEST

### 5. **Detección Mejorada de Preámbulo/Postámbulo**
- **Preámbulo**: Pulso ≥ 9×UNIT (3.6 segundos)
- **Postámbulo**: Pulso ≥ 9×UNIT (3.6 segundos)
- **Detección**: Una sola señal larga (no múltiples pulsos)

### 6. **Logging Optimizado**
```kotlin
Log.d("MorseRX", "Cambio: ${if (bright) "ON" else "OFF"} a $timestamp")
```
- **Muestreo**: SENSOR_DELAY_FASTEST
- **Lógica mínima**: Solo registro de cambios de estado
- **Sin cálculos complejos** en onSensorChanged

### 7. **Decodificación con Tolerancias Robustas**
```kotlin
// Punto: 1×UNIT ± 150 ms (250-550ms)
duration in (UNIT - 150)..(UNIT + 150) -> "."

// Raya: 3×UNIT ± 300 ms (900-1500ms)
duration in (3 * UNIT - 300)..(3 * UNIT + 300) -> "-"

// Separación de letra: 3×UNIT ± 300 ms
duration in (3 * UNIT - 300)..(3 * UNIT + 300)

// Separación de palabra: 7×UNIT ± 400 ms
duration in (7 * UNIT - 400)..(7 * UNIT + 400)
```

## 🔄 Flujo Mejorado

### Transmisión:
1. **Sincronización Bluetooth**
2. **Preámbulo**: 4 segundos encendido + 2 segundos apagado
3. **Mensaje Morse** con timing optimizado
4. **Postámbulo**: 4 segundos encendido

### Recepción:
1. **Calibración**: 1 segundo midiendo luz ambiente
2. **Espera**: Buscar preámbulo (pulso ≥ 3.6 segundos)
3. **Recepción**: Capturar mensaje hasta postámbulo
4. **Decodificación**: Con tolerancias robustas

## 📊 Parámetros Optimizados

| Parámetro | Valor | Descripción |
|-----------|-------|-------------|
| UNIT | 400ms | Unidad base de tiempo |
| Preámbulo | 4s ON + 2s OFF | Señal de inicio |
| Postámbulo | 4s ON | Señal de fin |
| Punto | 400ms ± 150ms | 250-550ms |
| Raya | 1200ms ± 300ms | 900-1500ms |
| Espacio letra | 1200ms ± 300ms | 900-1500ms |
| Espacio palabra | 2800ms ± 400ms | 2400-3200ms |

## 🎯 Beneficios

✅ **Sincronización confiable**: Preámbulo/postámbulo largos
✅ **Adaptación automática**: Calibración dinámica del umbral
✅ **Detección robusta**: Tolerancias amplias para variaciones
✅ **Performance optimizada**: Lógica mínima en onSensorChanged
✅ **Debug mejorado**: Logs detallados para troubleshooting
✅ **Timing consistente**: UNIT aumentado para mejor margen

## 🧪 Pruebas Recomendadas

1. **Prueba básica**: Enviar "SOS" (3 puntos, 3 rayas, 3 puntos)
2. **Prueba de calibración**: Diferentes condiciones de luz
3. **Prueba de distancia**: A 2 metros
4. **Prueba de mensajes largos**: 20+ caracteres
5. **Prueba de interferencias**: Con otras fuentes de luz

## 🔍 Troubleshooting

### Si los mensajes no se detectan:
1. Verificar logs "MorseRX" en Logcat
2. Comprobar calibración del umbral
3. Ajustar distancia entre dispositivos
4. Verificar que no haya interferencias de luz

### Si la calibración falla:
1. Asegurar que el sensor esté funcionando
2. Verificar permisos de cámara
3. Comprobar que no haya luz directa al sensor

### Si la decodificación es incorrecta:
1. Revisar tolerancias en decodePulsesWithTolerance
2. Ajustar rangos según logs de debug
3. Verificar timing de transmisión 