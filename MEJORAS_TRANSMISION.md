# Mejoras en la Transmisión de Mensajes

## Problema Identificado
Los mensajes se perdían durante la transmisión debido a:
1. Falta de señales claras de inicio y fin
2. Timing inconsistente entre transmisión y recepción
3. Detección inadecuada de pulsos de luz

## Soluciones Implementadas

### 1. Señales de Inicio y Fin
**Antes**: Transmisión directa sin señales claras
**Ahora**: 
- **Señal de Inicio**: 3 pulsos largos (5×UNIT) seguidos de pausa
- **Señal de Fin**: 3 pulsos largos (5×UNIT) al final del mensaje

```kotlin
// Señal de inicio (3 pulsos largos)
for (i in 0..2) {
    cameraManager.setTorchMode(id, true)
    delay(UNIT * 5) // 5×UNIT on
    cameraManager.setTorchMode(id, false)
    delay(UNIT * 2) // 2×UNIT off
}
```

### 2. Mejor Timing de Transmisión
- **UNIT**: 150ms (optimizado para 2 metros)
- **Espacios entre letras**: 3×UNIT (450ms)
- **Espacios entre palabras**: 7×UNIT (1050ms)
- **Pausa antes del mensaje**: 3×UNIT (450ms)

### 3. Detección Mejorada en Recepción
- **Detección de inicio**: Busca 3 pulsos largos consecutivos
- **Detección de fin**: Busca 3 pulsos largos consecutivos
- **Estados claros**: 
  - `isWaitingForStart`: Esperando señal de inicio
  - `isReceivingMessage`: Recibiendo mensaje
  - `messageComplete`: Mensaje completado

### 4. Logging y Debug
- **Logs detallados**: Información de cada pulso y espacio
- **Debug info**: Tiempos y símbolos detectados
- **Feedback visual**: Contadores de señales de inicio/fin

## Flujo Mejorado

### Transmisión:
1. Enviar señal de sincronización Bluetooth
2. Transmitir 3 pulsos largos (señal de inicio)
3. Pausa de 3×UNIT
4. Transmitir mensaje Morse
5. Transmitir 3 pulsos largos (señal de fin)

### Recepción:
1. Esperar señal de inicio (3 pulsos largos)
2. Comenzar a recibir mensaje
3. Detectar señal de fin (3 pulsos largos)
4. Decodificar mensaje automáticamente

## Beneficios

✅ **Mensajes más confiables**: Señales claras de inicio/fin
✅ **Mejor sincronización**: Timing optimizado
✅ **Detección robusta**: Múltiples verificaciones
✅ **Debug mejorado**: Logs detallados para troubleshooting
✅ **Feedback visual**: Indicadores de progreso

## Pruebas Recomendadas

1. **Prueba básica**: Mensaje corto ("SOS")
2. **Prueba media**: Mensaje de 5-10 caracteres
3. **Prueba larga**: Mensaje de 20+ caracteres
4. **Prueba de distancia**: A 2 metros
5. **Prueba de condiciones**: Diferentes niveles de luz

## Troubleshooting

Si los mensajes siguen perdiéndose:
1. Verificar logs en Logcat
2. Ajustar `threshold` en ReceiveActivity
3. Verificar distancia entre dispositivos
4. Comprobar que el flash esté funcionando
5. Verificar sincronización Bluetooth 