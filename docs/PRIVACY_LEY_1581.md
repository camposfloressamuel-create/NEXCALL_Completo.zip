# Privacidad y Alineación con la Ley 1581 de 2012 (Colombia)

> **Aviso importante**: NEXCALL implementa controles técnicos y organizativos orientados al respeto de la Ley 1581 de 2012 de Colombia, pero el software no se presenta como jurídicamente certificado. Antes de un lanzamiento comercial masivo, debe revisarse con asesoría legal especializada.

## Principios técnicos implementados
1. **Minimización de datos**: No se sube ni sincroniza la agenda de contactos del usuario. La verificación de contactos conocidos ocurre 100% de forma local en el dispositivo solo si el usuario activa la opción y concede permiso.
2. **Sin acceso al historial privado del teléfono**: NEXCALL no solicita `READ_CALL_LOG`; únicamente conserva en Room las llamadas evaluadas mientras tiene el rol `ROLE_CALL_SCREENING`.
3. **Uso sin cuenta obligatoria**: Todas las capacidades locales (bloqueo, permitidos, búsqueda en caché, historial local) operan sin registrarse.
4. **Derechos de rectificación, disputa y supresión**:
   - Cualquier usuario puede cancelar sus propios reportes o enviar una disputa de clasificación incorrecta.
   - La función `request_account_deletion` y el botón en `Privacidad` permiten solicitar la eliminación de cuenta y limpiar inmediatamente la sesión y caché local.
5. **Anti-doxxing y moderación**: Tanto la app Android (`CommentModerator`) como el backend bloquean correos electrónicos, direcciones físicas, números de cédula/NIT, amenazas e insultos en comentarios comunitarios.
