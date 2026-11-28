package com.nexcall.app.core.phone

import com.google.i18n.phonenumbers.NumberParseException
import com.google.i18n.phonenumbers.PhoneNumberUtil
import com.nexcall.app.domain.model.NormalizedPhone

/**
 * Normalizador oficial de números telefónicos basado en Google libphonenumber.
 * Región predeterminada: Colombia (CO, +57), preparado para toda Latinoamérica.
 */
object PhoneNormalizer {

    private val phoneUtil: PhoneNumberUtil = PhoneNumberUtil.getInstance()

    private val countryNamesEs = mapOf(
        "CO" to "Colombia",
        "MX" to "México",
        "AR" to "Argentina",
        "CL" to "Chile",
        "PE" to "Perú",
        "EC" to "Ecuador",
        "VE" to "Venezuela",
        "PA" to "Panamá",
        "CR" to "Costa Rica",
        "UY" to "Uruguay",
        "PY" to "Paraguay",
        "BO" to "Bolivia",
        "GT" to "Guatemala",
        "HN" to "Honduras",
        "SV" to "El Salvador",
        "NI" to "Nicaragua",
        "DO" to "República Dominicana",
        "BR" to "Brasil",
        "US" to "Estados Unidos",
        "ES" to "España"
    )

    fun normalize(rawInput: String, defaultRegion: String = "CO"): NormalizedPhone {
        val cleaned = rawInput.trim().replace(Regex("[^0-9+]"), "")
        if (cleaned.isEmpty()) {
            return NormalizedPhone(
                rawInput = rawInput,
                e164 = "",
                nationalFormatted = "",
                countryCode = defaultRegion,
                countryNameEs = "Desconocido",
                isValid = false
            )
        }

        // Soporte para prefijo internacional 00 en Colombia/Latam
        val normalizedCandidate = if (cleaned.startsWith("00") && cleaned.length > 4) {
            "+" + cleaned.substring(2)
        } else {
            cleaned
        }

        return try {
            val parsed = phoneUtil.parse(normalizedCandidate, defaultRegion)
            val isPossible = phoneUtil.isPossibleNumber(parsed)
            val isValid = phoneUtil.isValidNumber(parsed)
            val e164 = if (isPossible) {
                phoneUtil.format(parsed, PhoneNumberUtil.PhoneNumberFormat.E164)
            } else {
                normalizedCandidate
            }
            val region = phoneUtil.getRegionCodeForNumber(parsed) ?: defaultRegion
            val formatted = if (isPossible) {
                if (region == defaultRegion) {
                    phoneUtil.format(parsed, PhoneNumberUtil.PhoneNumberFormat.NATIONAL)
                } else {
                    phoneUtil.format(parsed, PhoneNumberUtil.PhoneNumberFormat.INTERNATIONAL)
                }
            } else {
                rawInput.trim()
            }

            NormalizedPhone(
                rawInput = rawInput,
                e164 = e164,
                nationalFormatted = formatted,
                countryCode = region,
                countryNameEs = countryNamesEs[region] ?: region,
                isValid = isValid || (isPossible && e164.startsWith("+") && e164.length >= 8)
            )
        } catch (_: NumberParseException) {
            // Fallback seguro para números cortos (ej. líneas de servicio 3-6 dígitos en Colombia)
            val digitsOnly = cleaned.filter { it.isDigit() }
            val isShortServiceCode = digitsOnly.length in 3..6 && !cleaned.startsWith("+")
            NormalizedPhone(
                rawInput = rawInput,
                e164 = if (isShortServiceCode) "SHORT:$defaultRegion:$digitsOnly" else cleaned,
                nationalFormatted = rawInput.trim(),
                countryCode = if (isShortServiceCode) defaultRegion else "UNK",
                countryNameEs = if (isShortServiceCode) (countryNamesEs[defaultRegion] ?: defaultRegion) else "País no determinado",
                isValid = isShortServiceCode
            )
        }
    }
}
