# MorseLumnico - Aplicación de Comunicación Morse por Luz

## Cambios Implementados

### 1. Eliminación del Preámbulo de Sincronización
- **Antes**: La aplicación usaba un preámbulo de luz (7×UNIT on / 3×UNIT off) para sincronizar dispositivos
- **Ahora**: Se eliminó completamente el preámbulo de sincronización por luz
- **Beneficio**: Transmisión más rápida y eficiente

### 2. Sincronización por Bluetooth
- **Nueva funcionalidad**: Los dispositivos ahora se sincronizan usando Bluetooth LE
- **Proceso**: 
  1. Ambos dispositivos buscan otros dispositivos MorseLumnico
  2. Se establece una conexión Bluetooth
  3. Se envía una señal de sincronización antes de transmitir
- **Ventajas**: 
  - Sincronización más confiable
  - Mejor coordinación entre dispositivos
  - Funciona incluso en condiciones de poca luz

### 3. Mejora en la Transmisión a Distancia
- **Timing optimizado**: UNIT reducido de 250ms a 150ms para mejor transmisión a 2 metros
- **Espacios ajustados**: 
  - Entre letras: 2×UNIT (300ms)
  - Entre palabras: 4×UNIT (600ms)
- **Beneficio**: Mejor recepción a distancia

### 4. Interfaz de Usuario Mejorada
- **Indicador de estado**: Muestra el estado de sincronización Bluetooth
- **Botones dinámicos**: Cambian según el estado de sincronización
- **Feedback visual**: Colores para indicar éxito/error en sincronización

## Permisos Requeridos

La aplicación ahora requiere los siguientes permisos:
- `CAMERA`: Para usar el flash
- `BLUETOOTH`: Para sincronización entre dispositivos
- `BLUETOOTH_CONNECT`: Para conectar dispositivos
- `BLUETOOTH_SCAN`: Para buscar dispositivos
- `ACCESS_FINE_LOCATION`: Requerido para Bluetooth en Android

## Cómo Usar

### Dispositivo Transmisor:
1. Abre la aplicación
2. Ve a "Transmitir"
3. Espera a que se sincronice con el dispositivo receptor
4. Escribe tu mensaje
5. Presiona "Enviar Mensaje"

### Dispositivo Receptor:
1. Abre la aplicación
2. Ve a "Recibir"
3. Espera a que se sincronice con el dispositivo transmisor
4. Presiona "Iniciar Recepción"
5. Apunta el sensor de luz hacia el flash del transmisor

## Características Técnicas

- **Distancia**: Optimizado para transmisión a 2 metros
- **Timing**: UNIT = 150ms para mejor recepción
- **Sincronización**: Bluetooth LE para coordinación precisa
- **Compatibilidad**: Android 6.0+ (API 23+)

## Archivos Modificados

- `TransmitActivity.kt`: Eliminado preámbulo, agregada sincronización Bluetooth
- `ReceiveActivity.kt`: Eliminado preámbulo, agregada sincronización Bluetooth
- `BluetoothSync.kt`: Nueva clase para manejar sincronización Bluetooth
- `AndroidManifest.xml`: Agregados permisos de Bluetooth
- `build.gradle.kts`: Agregadas dependencias de Bluetooth
- `activity_transmit.xml`: Agregado indicador de estado
- `activity_receive.xml`: Agregado indicador de estado 