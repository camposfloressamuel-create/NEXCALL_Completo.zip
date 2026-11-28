# NEXCALL — Identificador Inteligente de Llamadas, Protección contra Spam y Directorio Comunitario

NEXCALL es un ecosistema completo de protección telefónica diseñado inicialmente para **Colombia (+57)** y preparado para expansión a **Latinoamérica**, compuesto por una aplicación Android nativa (Kotlin + Jetpack Compose), backend en Supabase (PostgreSQL + RLS + Edge Functions), panel administrativo web y compilación automática de APK en GitHub Actions sin necesidad de Android Studio.

## Funcionalidades principales
- **Identificación y filtrado oficial en tiempo real**: Implementación real de `CallScreeningService` y `RoleManager` para Android 10+ (API 29+), con soporte para estado de verificación de operador (`STIR/SHAKEN` en Android 11+).
- **Motor de reputación y riesgo (0–100)**: Algoritmo multifactorial (volumen, diversidad de reportantes únicos, frescura, consistencia, confianza del contribuyente, confirmaciones y disputas) con protección anti-manipulación (un solo usuario nunca genera riesgo alto ni fraude confirmado).
- **4 modos de protección**: Informativo, Protección moderada, Protección avanzada y Protección personalizada por categorías y umbral de riesgo.
- **Buscador inverso con `libphonenumber`**: Normalización E.164 de números `+57`, nacionales e internacionales, caché local y comentarios comunitarios moderados.
- **Sistema comunitario y moderación**: 11 categorías de reporte, disputas de clasificación incorrecta, cancelación de reportes propios y filtro anti-doxxing (bloquea cédulas, direcciones, correos, insultos y amenazas).
- **Directorio empresarial**: 11 categorías de negocio, perfiles detallados y flujo formal de verificación administrativa (nunca inventa verificaciones).
- **Funcionamiento offline y sincronización**: Base local Room con 10 entidades, preferencias en DataStore y sincronización diferida con WorkManager (`SyncWorker`).
- **Privacidad por diseño**: No sube la agenda de contactos ni lee el registro privado de llamadas del dispositivo. Alineado con los principios de la Ley 1581 de 2012 de Colombia.
- **Panel administrativo web**: Acceso restringido con Supabase Auth + verificación estricta de rol `admin`/`moderator`, dashboard, moderación de reportes/disputas, verificación empresarial, suspensión antiabuso y registro de auditoría.

## Estructura del proyecto
```text
NEXCALL/
├── .github/workflows/android-build.yml   # CI/CD: pruebas + APK Debug (+ Release opcional)
├── android/                              # App Android nativa (Kotlin, Compose, Room, WorkManager)
│   └── app/src/
│       ├── main/java/com/nexcall/app/    # Core, Domain, Data, Telecom, UI (17 pantallas)
│       ├── test/                         # Pruebas unitarias (Normalizer, Risk, Moderation, Screening)
│       └── androidTest/                  # Pruebas de integración Room
├── backend/
│   ├── migrations/                       # SQL 001 (esquema), 002 (RLS), 003 (funciones RPC)
│   ├── functions/                        # Edge Functions Deno (lookup-number, submit-report)
│   └── documentation/BACKEND_SETUP.md
├── admin/                                # Panel administrativo web (HTML/CSS/JS + Supabase)
├── docs/                                 # Guías de GitHub Actions, Privacidad y Limitaciones Android
├── README.md
└── LICENSE
```

## Requisitos
- **Teléfono**: Android 10 (API 29) o superior.
- **Compilación**: Cuenta gratuita en GitHub (no requiere Android Studio ni SDK local).
- **Backend opcional**: Cuenta gratuita en Supabase. Sin configurar Supabase, NEXCALL compila y opera en **modo local**.

## Guías paso a paso
1. **Compilar y descargar el APK en GitHub Actions**: Lee [`docs/GITHUB_ACTIONS_GUIDE.md`](docs/GITHUB_ACTIONS_GUIDE.md).
2. **Configurar backend Supabase y tablas SQL**: Lee [`backend/documentation/BACKEND_SETUP.md`](backend/documentation/BACKEND_SETUP.md).
3. **Configurar y desplegar el Panel Administrativo**: Lee [`admin/README_ADMIN.md`](admin/README_ADMIN.md).
4. **Privacidad y Ley 1581 de 2012**: Lee [`docs/PRIVACY_LEY_1581.md`](docs/PRIVACY_LEY_1581.md).
5. **Limitaciones reales de Android**: Lee [`docs/ANDROID_LIMITATIONS.md`](docs/ANDROID_LIMITATIONS.md).

## Activar NEXCALL en el teléfono
1. Instala la APK descargada desde GitHub Actions.
2. Completa el onboarding inicial y toca **Activar identificación de llamadas**.
3. En la ventana oficial de Android, selecciona **NEXCALL** como aplicación de identificación y filtrado de llamadas.
4. Opcionalmente concede permiso de notificaciones y ajusta tu nivel de protección en la pestaña **Protección**.

## Solución de problemas frecuentes
- **No aparece "Protección activa"**: Verifica que NEXCALL esté seleccionada en *Ajustes de Android > Aplicaciones > Aplicaciones predeterminadas > App de identificador de llamadas y spam*.
- **Error al actualizar el APK**: Desinstala la versión debug anterior antes de instalar la nueva APK compilada en GitHub Actions.
- **Modo local sin conexión al servidor**: Agrega los secretos `NEXCALL_SUPABASE_URL` y `NEXCALL_SUPABASE_ANON_KEY` en GitHub Actions y vuelve a compilar.

## Roadmap sugerido
- Expansión de directorios empresariales verificados por país (México, Chile, Perú, Ecuador, Argentina).
- Integración de reportes por prefijos corporativos verificados y exportación de estadísticas en el panel administrativo.
- Publicación firmada en Google Play con verificación de identidad de desarrollador.
