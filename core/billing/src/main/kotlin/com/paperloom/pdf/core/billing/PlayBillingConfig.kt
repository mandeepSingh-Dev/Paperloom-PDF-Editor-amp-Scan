/**
 * Play catalog configuration (core:billing). Supplied by the application from its build settings.
 */
package com.paperloom.pdf.core.billing

/**
 * Identifies the Play Console products, plans, offer and licensing verification key for this app.
 *
 * @property subscriptionId product ID with the monthly and yearly base plans.
 * @property monthlyBasePlanId recurring monthly base plan ID.
 * @property yearlyBasePlanId recurring yearly base plan ID.
 * @property yearlyTrialOfferId eligible seven-day trial offer ID for the yearly base plan.
 * @property lifetimeId non-consumable one-time product ID.
 * @property licensingPublicKey the Play Console app licensing public key, Base64 X.509 RSA.
 */
class PlayBillingConfig(
    val subscriptionId: String,
    val monthlyBasePlanId: String,
    val yearlyBasePlanId: String,
    val yearlyTrialOfferId: String,
    val lifetimeId: String,
    val licensingPublicKey: String
)
