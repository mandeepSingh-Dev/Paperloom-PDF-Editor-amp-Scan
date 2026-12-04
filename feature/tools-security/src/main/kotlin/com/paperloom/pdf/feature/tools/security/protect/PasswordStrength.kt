/**
 * Password strength for Protect's meter (`feature:tools-security`, P9.2, canvas `Protect`).
 *
 * A simple, explainable score (length and character variety), not a cracking-time model: it only
 * nudges people away from "1234". Pure Kotlin; the password is never logged or stored.
 */
package com.paperloom.pdf.feature.tools.security.protect

/**
 * How strong a password looks.
 *
 * @property bars filled segments of the 4-segment meter.
 */
enum class PasswordStrength(val bars: Int) {
    /** Below [MIN_LENGTH]: Protect won't start. */
    TooShort(0),

    /** Long enough, little variety (one bar, red). */
    Weak(1),

    /** Some length or variety (two bars, amber). */
    Fair(2),

    /** Good length and variety (three bars, green). */
    Strong(3),

    /** 12+ characters with mixed case, digits and symbols (four bars, green). */
    VeryStrong(4);

    /** Scoring. */
    companion object {
        /** Fewest characters Protect accepts. */
        const val MIN_LENGTH = 6

        /** Length that earns a point. */
        private const val GOOD_LENGTH = 8

        /** Length that earns another point. */
        private const val LONG_LENGTH = 12

        /** Score at or above which a password is Very strong. */
        private const val VERY_STRONG_SCORE = 5

        /** Score at or above which a password is Strong. */
        private const val STRONG_SCORE = 3

        /** Score at which a password is Fair. */
        private const val FAIR_SCORE = 2

        /**
         * Scores [password]: one point each for 8+ characters, 12+ characters, mixed case, a digit
         * and a symbol. 0–1 Weak, 2 Fair, 3–4 Strong, 5 Very strong ("Delhi@2026" is Strong, as on
         * the canvas).
         */
        fun of(password: String): PasswordStrength {
            if (password.length < MIN_LENGTH) return TooShort
            val points = listOf(
                password.length >= GOOD_LENGTH,
                password.length >= LONG_LENGTH,
                password.any(Char::isLowerCase) && password.any(Char::isUpperCase),
                password.any(Char::isDigit),
                password.any { !it.isLetterOrDigit() }
            ).count { it }
            return when {
                points >= VERY_STRONG_SCORE -> VeryStrong
                points >= STRONG_SCORE -> Strong
                points == FAIR_SCORE -> Fair
                else -> Weak
            }
        }
    }
}
