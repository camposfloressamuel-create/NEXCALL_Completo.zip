package com.nexcall.app.core.moderation

/**
 * Validador y moderador local de comentarios comunitarios.
 * Evita publicación de amenazas, insultos, doxxing, direcciones privadas,
 * documentos de identidad y correos electrónicos.
 */
object CommentModerator {

    const val MAX_COMMENT_LENGTH = 280

    data class ModerationResult(
        val isAllowed: Boolean,
        val sanitizedText: String,
        val rejectionReasonEs: String? = null
    )

    private val prohibitedTerms = listOf(
        "matar", "muerte", "amenaza", "golpear", "secuestrar", "bomba",
        "idiota", "imbecil", "imbécil", "estupido", "estúpido", "malparido",
        "gonorrea", "hijueputa", "hpta", "hp ", "perro", "basura humana"
    )

    // Detección de posible doxxing: direcciones colombianas, cédulas, correos, otros teléfonos
    private val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val addressRegex = Regex(
        "\\b(calle|cll|carrera|cra|kr|avenida|av|transversal|tv|diagonal|dg|manzana|mz|apto|apartamento|casa)\\s*#?\\s*\\d+",
        RegexOption.IGNORE_CASE
    )
    private val idNumberRegex = Regex("\\b(cc|c\\.c\\.|cedula|cédula|nit|documento|pasaporte)\\s*[:#]?\\s*\\d{6,12}\\b", RegexOption.IGNORE_CASE)
    private val embeddedPhoneRegex = Regex("(\\+?57)?\\s*3\\d{9}|\\b\\d{10,12}\\b")

    fun validate(comment: String): ModerationResult {
        val trimmed = comment.trim().replace(Regex("\\s+"), " ")
        if (trimmed.isEmpty()) {
            return ModerationResult(isAllowed = true, sanitizedText = "")
        }

        if (trimmed.length > MAX_COMMENT_LENGTH) {
            return ModerationResult(
                isAllowed = false,
                sanitizedText = trimmed.take(MAX_COMMENT_LENGTH),
                rejectionReasonEs = "El comentario supera el máximo de $MAX_COMMENT_LENGTH caracteres."
            )
        }

        val lower = trimmed.lowercase()
        if (prohibitedTerms.any { lower.contains(it) }) {
            return ModerationResult(
                isAllowed = false,
                sanitizedText = "",
                rejectionReasonEs = "El comentario contiene lenguaje ofensivo o amenazas. Describe los hechos de forma objetiva."
            )
        }

        if (emailRegex.containsMatchIn(trimmed)) {
            return ModerationResult(
                isAllowed = false,
                sanitizedText = "",
                rejectionReasonEs = "Por privacidad, no incluyas correos electrónicos personales en los comentarios."
            )
        }

        if (addressRegex.containsMatchIn(trimmed)) {
            return ModerationResult(
                isAllowed = false,
                sanitizedText = "",
                rejectionReasonEs = "Por seguridad (anti-doxxing), no publiques direcciones físicas ni ubicaciones privadas."
            )
        }

        if (idNumberRegex.containsMatchIn(trimmed)) {
            return ModerationResult(
                isAllowed = false,
                sanitizedText = "",
                rejectionReasonEs = "No publiques números de cédula, documentos de identidad ni datos sensibles."
            )
        }

        if (embeddedPhoneRegex.containsMatchIn(trimmed)) {
            return ModerationResult(
                isAllowed = false,
                sanitizedText = "",
                rejectionReasonEs = "No incluyas otros números telefónicos dentro del comentario."
            )
        }

        return ModerationResult(isAllowed = true, sanitizedText = trimmed)
    }
}
