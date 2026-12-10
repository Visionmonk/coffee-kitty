package de.seuhd.campuscoffee.domain.model

import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.LocalDateTime
import java.util.UUID

/**
 * The domain model of a payment, an amount of money in euro cents that an admin records for the kitty. With a [user],
 * the payment is a deposit, which raises the balance of the user and the kitty by its positive amount. Without a
 * [user], it is a kitty adjustment, which changes only the kitty, such as the initial cash in the kitty, and its amount
 * can be negative but not zero. The limits of [amountCents] differ between the two kinds, so the domain service of each
 * kind has to check them. [createdAt] is the time of the payment in UTC.
 */
data class Payment(
    override val id: UUID? = null,
    val createdAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null,
    val user: User? = null,
    val amountCents: Int,
    @field:Pattern(regexp = TextPatterns.NOT_BLANK, message = "The note of a payment must not be blank.")
    @field:Size(max = MAX_NOTE_LENGTH, message = NOTE_MESSAGE)
    @field:Pattern(regexp = TextPatterns.NO_NUL_CHARACTER, message = NOTE_MESSAGE)
    val note: String? = null
) : DomainModel<UUID> {
    /** The limits of a payment and the messages of the error responses for a value outside them. */
    companion object {
        /**
         * The maximum length of a note, which the team assistant set (FR-4 and FR-8). The column `payments.note` has
         * the same width. `@Size` counts UTF-16 code units, so a character outside the Basic Multilingual Plane counts
         * as two.
         */
        const val MAX_NOTE_LENGTH = 500

        /** The message of the error response for a note that is too long or contains the NUL character. */
        const val NOTE_MESSAGE = "A note must have at most $MAX_NOTE_LENGTH characters and no NUL character."

        /**
         * The minimum amount of a deposit in euro cents. A deposit is positive (FR-4), and Coffee Kitty counts money in
         * euro cents, so the smallest deposit is 0.01 €.
         */
        const val MIN_DEPOSIT_CENTS = 1

        /**
         * The maximum amount of a deposit in euro cents, 1,000.00 €. The group lead set this upper limit for every
         * single amount of money (FR-4). It protects against a typing error of the admin.
         */
        const val MAX_DEPOSIT_CENTS = 100_000

        /** The message of the error response for a deposit with an amount outside the two limits. */
        const val DEPOSIT_AMOUNT_MESSAGE =
            "A deposit must be from $MIN_DEPOSIT_CENTS to $MAX_DEPOSIT_CENTS euro cents."
    }
}
