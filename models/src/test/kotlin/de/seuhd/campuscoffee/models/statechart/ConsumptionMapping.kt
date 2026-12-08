package de.seuhd.campuscoffee.models.statechart

import de.seuhd.campuscoffee.domain.ports.api.CoffeeConsumptionService

/** The functions of [CoffeeConsumptionService] for the actions of `Consumption.tla`. */
internal object ConsumptionMapping {
    /** The function of [CoffeeConsumptionService] that ConsumptionConformanceTest calls for each action. */
    val FUNCTIONS =
        mapOf(
            "AddCoffee" to "applyDelta",
            "RefuseCoffee" to "applyDelta",
            "RefuseDelta" to "applyDelta",
            "Undo" to "undo",
            "ReportUndoable" to "undoableUntil",
            "ReportNotUndoable" to "undoableUntil",
            "Correct" to "correctCount",
            "RefuseCorrection" to "correctCount",
            "RefuseStaleCorrection" to "correctCount",
            "RefuseCorrectionByUser" to "correctCount"
        )

    /** The functions of [CoffeeConsumptionService] that only read a consumption or its corrections. */
    val QUERIES = setOf("getByUserId", "undoableUntil", "getCorrections")
}
