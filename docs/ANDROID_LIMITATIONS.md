# Limitaciones Reales de Android y Alternativas Implementadas

NEXCALL cumple estrictamente con las políticas oficiales de Android (API 29+ / Android 10 o superior) y no utiliza APIs privadas ni técnicas invasivas.

1. **Identificación en pantalla nativa de llamada**:
   - Android permite evaluar llamadas entrantes mediante `CallScreeningService` y responder si se permite, silencia o bloquea.
   - Android no permite modificar directamente la interfaz del marcador del sistema sin ser la app predeterminada de teléfono.
   - **Alternativa implementada**: NEXCALL registra el evento en su historial local y muestra una notificación de alta prioridad no invasiva cuando identifica una llamada sospechosa, silenciada o bloqueada.

2. **Tiempo de respuesta en `CallScreeningService`**:
   - Android otorga un margen breve (~5 segundos) para responder en `onScreenCall`.
   - **Alternativa implementada**: NEXCALL consulta primero Room y la caché local (`cached_reputation`); si se consulta el servidor, se aplica un timeout estricto de 1.8 segundos y nunca se bloquea una llamada por falta de internet.

3. **Verificación STIR/SHAKEN (`callerNumberVerificationStatus`)**:
   - Disponible oficialmente a partir de Android 11 (API 30) y sujeta al soporte del operador móvil en Colombia/Latam.
   - En Android 10 (API 29), NEXCALL registra el estado como "No disponible en esta versión de Android".

4. **Optimización de batería de fabricantes (Xiaomi, Samsung, Oppo, Huawei)**:
   - Algunos fabricantes restringen servicios en segundo plano. Se recomienda excluir NEXCALL de la optimización agresiva de batería en los ajustes del teléfono.
