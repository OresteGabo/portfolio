package dev.orestegabo.portfolio.investments

import dev.orestegabo.portfolio.network.PortfolioDataApi

/**
 * Records a personal purchase after the import owner has admitted its review and stored its PDF. Resolving a possibly
 * completed write before another POST belongs here; selected bytes, receipts, progress and refresh belong to the owner.
 * Suppliers preserve the account owner's live API/evidence reads across suspended requests.
 */
internal class ImportedPurchaseWriter(
    private val currentApi: () -> PortfolioDataApi,
    private val documentId: () -> String?,
) {
    suspend fun save(
        review: JsonRecord,
        purchase: JsonRecord,
        id: String?,
        bond: Boolean,
        reusingDocument: Boolean,
        pendingOrderId: String,
    ): String {
        require(bond || !reusingDocument || purchase.text("contractNote").isNotBlank()) {
            "This import may already be saved. Check your portfolio before trying again."
        }
        // The lookup uses the evidence at admission. A write still reads the owner's current evidence after suspension.
        val storedDocument = documentId().orEmpty()
        val existing = existingPurchase(purchase, id, bond, storedDocument)
        requireConsistentPurchase(existing, purchase, bond)
        val response = writePurchase(review, purchase, id, bond, pendingOrderId, existing)
        return id ?: response.optJSONObject(if (bond) "purchase" else "holding")?.text("id") ?: response.text("id")
    }

    private suspend fun existingPurchase(
        purchase: JsonRecord,
        id: String?,
        bond: Boolean,
        storedDocument: String,
    ): JsonRecord? {
        // Resolve a completed write before retrying a new-record POST after a lost response.
        val matches =
            if (bond && id == null)
                currentApi().request("/api/bonds/purchases").rows("purchases").filter {
                    it.text("confirmationDocumentId") == storedDocument && it.text("status") != "submitted"
                }
            else if (!bond && purchase.text("contractNote").isNotBlank())
                currentApi().request("/api/bonds/equities").rows("holdings").filter {
                    it.text("contractNote") == purchase.text("contractNote") &&
                        it.text("ticker") == purchase.text("ticker") &&
                        it.text("tradeDate") == purchase.text("tradeDate")
                }
            else emptyList()
        require(matches.size <= 1) {
            "This import may already be saved. Check your portfolio before trying again."
        }
        return matches.singleOrNull()
    }

    private fun requireConsistentPurchase(existing: JsonRecord?, purchase: JsonRecord, bond: Boolean) {
        require(
            bond ||
                existing == null ||
                existing.text("broker").equals(purchase.text("broker"), true) &&
                    listOf("shares", "pricePerShare", "netAmountPayable").all {
                        existing.optDouble(it) == purchase.optDouble(it)
                    },
        ) {
            "The saved purchase differs from this PDF. Review your portfolio before importing again."
        }
    }

    private suspend fun writePurchase(
        review: JsonRecord,
        purchase: JsonRecord,
        id: String?,
        bond: Boolean,
        pendingOrderId: String,
        existing: JsonRecord?,
    ): JsonRecord =
        if (pendingOrderId.isNotBlank()) {
            // Confirming an explicitly chosen order takes precedence over reusing an existing standalone holding.
            currentApi()
                .request(
                    "/api/bonds/share-orders/$pendingOrderId/confirm",
                    "POST",
                    JsonRecord()
                        .put("confirmed", true)
                        .put("version", review.optInt("pendingOrderVersion"))
                        .put("purchase", JsonRecord(purchase.toString()).put("contractDocumentId", documentId())),
                )
        } else if (existing != null && existing.text("contractDocumentId").isNotBlank())
            JsonRecord().put("id", existing.text("id"))
        else
            currentApi()
                .request(
                    if (bond) "/api/bonds/purchases" + (id?.let { "/$it" } ?: "") else "/api/bonds/equities",
                    if (bond && id != null) "PUT" else "POST",
                    JsonRecord(purchase.toString()).apply {
                        if (bond) put("confirmationDocumentId", documentId())
                        else put("contractDocumentId", documentId())
                    },
                )
}
