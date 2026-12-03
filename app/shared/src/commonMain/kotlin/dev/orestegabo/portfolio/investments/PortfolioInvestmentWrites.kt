package dev.orestegabo.portfolio.investments

import dev.orestegabo.portfolio.network.PortfolioDataApi

/**
 * Account investment mutations and their completion/refresh ordering. Session admission and guest writes remain with
 * the model; this owner never changes authentication or publishes UI state itself.
 */
internal class PortfolioInvestmentWrites(
    private val currentApi: () -> PortfolioDataApi,
    private val reloadShareOrders: suspend () -> Unit,
    private val refreshAfterWrite: suspend (String) -> Unit,
) {
    private val api
        get() = currentApi()

    suspend fun saveBond(purchase: JsonRecord, id: String?, completed: () -> Unit) {
        api.request(
            "/api/bonds/purchases" + (id?.let { "/$it" } ?: ""),
            if (id == null) "POST" else "PUT",
            purchase,
        )
        completed()
        refreshAfterWrite("Purchase saved to your portfolio.")
    }

    suspend fun deleteBond(id: String, completed: () -> Unit) {
        api.request("/api/bonds/purchases/$id", "DELETE")
        completed()
        refreshAfterWrite("Purchase deleted.")
    }

    suspend fun confirmPendingBond(purchase: JsonRecord, completed: () -> Unit) {
        require(purchase.optBoolean("canConfirmWithoutPdf")) {
            "Use your personal PDF to confirm the final allocation and price."
        }
        api.request(
            "/api/bonds/purchases/${purchase.text("id")}/confirm",
            "POST",
            JsonRecord().put("confirmed", true).put("issuanceDocumentId", purchase.text("issuanceDocumentId")),
        )
        completed()
        refreshAfterWrite("Purchase confirmed. No personal PDF was added.")
    }

    suspend fun saveEquity(holding: JsonRecord, completed: () -> Unit) {
        if (holding.text("pendingOrderId").isNotBlank()) {
            api.request(
                "/api/bonds/share-orders/${holding.text("pendingOrderId")}/confirm",
                "POST",
                JsonRecord()
                    .put("confirmed", true)
                    .put("version", holding.optInt("pendingOrderVersion"))
                    .put("purchase", holding),
            )
            // Pending-order confirmation must publish its order projection before the form's completion callback.
            reloadShareOrders()
        } else api.request("/api/bonds/equities", "POST", holding)
        completed()
        refreshAfterWrite("Share purchase saved.")
    }

    suspend fun linkImportedShare(order: JsonRecord, purchase: JsonRecord, completed: () -> Unit) {
        linkImportedSharePurchase(api, order, purchase)
        completed()
        refreshAfterWrite("Pending purchase linked to the imported contract. Counted once.")
    }

    suspend fun linkImportedBond(pending: JsonRecord, purchase: JsonRecord, completed: () -> Unit) {
        linkImportedBondPurchase(api, pending, purchase)
        completed()
        refreshAfterWrite("Pending bond linked to the imported confirmation. Counted once.")
    }
}
