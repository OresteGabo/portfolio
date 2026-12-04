package dev.orestegabo.portfolio.investments

import androidx.compose.runtime.*
import dev.orestegabo.portfolio.features.documents.StatementItemState
import dev.orestegabo.portfolio.features.documents.statementItemState
import dev.orestegabo.portfolio.network.ApiException
import dev.orestegabo.portfolio.network.PortfolioDataApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Account-facing effects needed by imports; session/job ownership stays in PortfolioModel. */
internal interface PortfolioImportHost {
    val api: PortfolioDataApi
    var portfolio: PortfolioSnapshot
    val documents: List<JsonRecord>
    val shareOrders: List<JsonRecord>
    val statementItems: List<JsonRecord>
    val canPublishPublicData: Boolean
    val canPublishApplicationForms: Boolean
        get() = false

    val calendar: List<JsonRecord>
        get() = emptyList()

    val today: kotlinx.datetime.LocalDate
        get() = Today

    fun action(block: suspend () -> Unit)

    suspend fun refreshAfterWrite(success: String)
}

/** Owns a single account's import journal, selected PDF, review and resumable upload. */
internal class PortfolioImports(
    settings: ServerSettings,
    private val importWorkDispatcher: CoroutineDispatcher,
    private val host: PortfolioImportHost,
) {
    private val api
        get() = host.api

    private val uploader = PdfChunkUploader { api.request("/api/bonds/documents", "POST", it) }
    private val purchaseWriter = ImportedPurchaseWriter({ api }, { uploadedDocument })
    private val canPublishPublicData
        get() = host.canPublishPublicData

    private val shareOrders
        get() = host.shareOrders

    private val statementItems
        get() = host.statementItems

    private val documents
        get() = host.documents

    private var portfolio: PortfolioSnapshot
        get() = host.portfolio
        set(value) {
            host.portfolio = value
        }

    private val importJournal = ImportJournal(settings)
    internal val importHistory
        get() = importJournal.entries

    internal val importHistoryStorageFailed
        get() = importJournal.persistenceFailed

    internal var activeImportId by mutableStateOf<String?>(null)
        private set

    // Selection events, rather than receipt IDs, route every upload source into chat.
    // A dismissed picker emits nothing; retrying an existing receipt emits a new event.
    internal var importSelectionRevision by mutableStateOf(0)
        private set

    private var retryPdf: ByteArray? = null
    private val savedPdfDigests = mutableMapOf<String, String>()
    private var retryBondOnly = false
    private var retryStatement: JsonRecord? = null

    internal fun activeImportReceipt() = importJournal.find(activeImportId)

    private fun updateImport(change: (ImportReceipt) -> ImportReceipt) {
        activeImportId?.let { importJournal.update(it, change) }
    }

    private fun startSavingImport() {
        updateImport { it.copy(state = ImportState.SAVING, error = "") }
    }

    private fun finishImport(outcome: ImportOutcome?, purchaseId: String = "", recorded: Int = 0, missing: Int = 0) {
        updateImport {
            it.copy(
                state = ImportState.SAVED,
                error = "",
                outcome = outcome,
                documentId = uploadedDocument ?: it.documentId,
                purchaseId = purchaseId,
                recorded = recorded,
                missing = missing,
            )
        }
    }

    fun reconcileImportHistory() {
        importHistory
            .filter { it.state !in listOf(ImportState.SAVED, ImportState.EXISTS) && it.documentId.isNotBlank() }
            .forEach { entry ->
                val purchase =
                    portfolio.purchases.firstOrNull {
                        InvestmentStatus.fromWireOrNull(it.text("status")) != InvestmentStatus.SUBMITTED &&
                            (entry.documentKind == InvestmentDocumentKind.BOND &&
                                it.text("confirmationDocumentId") == entry.documentId ||
                                entry.documentKind == InvestmentDocumentKind.BOND_ISSUANCE &&
                                    entry.targetId.isNotBlank() &&
                                    it.text("id") == entry.targetId &&
                                    it.text("issuanceDocumentId") == entry.documentId &&
                                    it.text("confirmationMethod") == "manual")
                    }
                if (purchase != null)
                    importJournal.update(entry.id) {
                        it.copy(
                            state = ImportState.SAVED,
                            outcome = ImportOutcome.PURCHASE,
                            error = "",
                            purchaseId = purchase.text("id"),
                        )
                    }
                else if (
                    entry.documentKind == InvestmentDocumentKind.BOND_ISSUANCE &&
                        entry.targetId.isBlank() &&
                        portfolio.documents.any { it.text("id") == entry.documentId }
                )
                    importJournal.update(entry.id) {
                        it.copy(state = ImportState.SAVED, outcome = ImportOutcome.ISSUANCE, error = "")
                    }
            }
    }

    private var importedPdf: ByteArray? = null
    private var importedReview: JsonRecord? = null

    internal fun currentImportReview(): JsonRecord? = importedReview

    private var pdfUploadId = ""
    private var uploadedDocument: String? = null
    var pdfImportProgress by mutableStateOf<PdfImportProgress?>(null)
        private set

    fun importPurchasePdf(
        actions: NativeActions,
        engine: InvestmentEngine,
        bondOnly: Boolean = false,
        expectedStatement: JsonRecord? = null,
        targetPurchaseId: String? = null,
        retryEntryId: String? = null,
        completed: (JsonRecord) -> Unit,
    ) = host.action {
        require(importedReview == null || retryEntryId == activeImportId) {
            "Finish or cancel the current import first."
        }
        val previous = retryEntryId?.let { importJournal.find(it) }
        if (retryEntryId != activeImportId) retryPdf = null
        require(previous?.state !in listOf(ImportState.SAVED, ImportState.EXISTS)) {
            "This import is already complete."
        }
        importedPdf = null
        importedReview = null
        uploadedDocument = null
        retryBondOnly = bondOnly
        retryStatement = expectedStatement
        var selected = false
        try {
            readPurchasePdf(
                    actions,
                    engine,
                    bondOnly,
                    expectedStatement,
                    openedPdf = { bytes ->
                        val digest = withContext(importWorkDispatcher) { importPdfDigest(bytes) }
                        require(previous == null || previous.digest.isBlank() || previous.digest == digest) {
                            "This is a different PDF. Start a new import for this file."
                        }
                        retryPdf = bytes
                        updateImport {
                            it.copy(
                                fileName = actions.pickedPdfName?.let(::importDisplayName) ?: it.fileName,
                                digest = digest,
                            )
                        }
                    },
                    selectedPdf = { importedPdf = it },
                    progress = { progress ->
                        if (!selected && progress?.stage == PdfImportStage.OPENING) {
                            selected = true
                            val entry =
                                previous
                                    ?: importJournal.begin(
                                        actions.pickedPdfName ?: "Investment PDF",
                                        targetPurchaseId.orEmpty(),
                                        expectedStatement?.text("id").orEmpty(),
                                    )
                            activeImportId = entry.id
                            importSelectionRevision++
                            pdfUploadId = entry.id
                            uploadedDocument = entry.documentId.takeIf(String::isNotBlank)
                            updateImport { it.copy(state = ImportState.READING, error = "") }
                        }
                        pdfImportProgress = progress
                    },
                )
                ?.let { review ->
                    val kind = review.documentKind
                    require(kind != InvestmentDocumentKind.BOND_ISSUANCE || canPublishPublicData) {
                        PUBLIC_DATA_PERMISSION_ERROR
                    }
                    if (kind == InvestmentDocumentKind.STATEMENT) {
                        retryBondOnly = false
                        retryStatement = null
                        updateImport { it.copy(targetId = "", statementId = "") }
                    }
                    if (targetPurchaseId?.startsWith("share-order:") == true) {
                        require(kind == InvestmentDocumentKind.EQUITY) {
                            "Choose the share purchase contract for this order."
                        }
                        val order =
                            shareOrders.singleOrNull { it.text("id") == targetPurchaseId.removePrefix("share-order:") }
                                ?: error("This order is no longer pending. Refresh your portfolio.")
                        pendingShareContractInput(review, order) // Validate before offering confirmation.
                        review
                            .put("pendingOrderId", order.text("id"))
                            .put("pendingOrderVersion", order.optInt("version"))
                    }
                    updateImport { it.copy(kind = review.text("kind")) }
                    pdfImportProgress = PdfImportProgress(PdfImportStage.CHECKING)
                    val existing = findExistingImportPdf(review)
                    if (kind == InvestmentDocumentKind.EQUITY) {
                        // Corrections and changed references must be reviewed against current owned purchases.
                        val holdings = api.request("/api/bonds/equities").rows("holdings")
                        portfolio = portfolio.copy(holdings = holdings)
                    }
                    val importTarget = targetPurchaseId.takeUnless { kind == InvestmentDocumentKind.STATEMENT }
                    val alreadySaved =
                        review.text("pendingOrderId").isBlank() &&
                            existing != null &&
                            showExistingImport(
                                existing,
                                review,
                                requireComplete = true,
                                targetId = importTarget,
                            )
                    if (!alreadySaved) {
                        if (existing != null) {
                            uploadedDocument = existing.text("id")
                            updateImport { it.copy(documentId = existing.text("id")) }
                        }
                        importedReview = review
                        updateImport { it.copy(state = ImportState.REVIEW, error = "") }
                        completed(review)
                    }
                }
        } finally {
            pdfImportProgress = null
        }
    }

    private suspend fun findExistingImportPdf(review: JsonRecord): JsonRecord? {
        val bytes = importedPdf ?: retryPdf ?: return null
        val digest =
            activeImportReceipt()?.digest?.takeIf(String::isNotBlank)
                ?: withContext(importWorkDispatcher) { importPdfDigest(bytes) }
        // A fresh account-authorized list prevents a stale local receipt from reviving a deleted file.
        val current = api.request("/api/bonds/documents").rows("documents")
        portfolio = portfolio.copy(documents = current)
        sharedIssuanceDocument(review, current)?.let {
            return it
        }
        val knownIds =
            importHistory.filter { it.digest == digest && it.documentId.isNotBlank() }.map { it.documentId }.toSet()
        current
            .firstOrNull { it.text("id") in knownIds }
            ?.let {
                return it
            }
        val candidates = current.filter { duplicatePdfCandidate(it, review, activeImportReceipt()?.fileName.orEmpty()) }
        for (document in candidates) {
            val id = document.text("id")
            require(id.matches(Regex("[A-Za-z0-9_-]{1,120}"))) { "Invalid document URL." }
            val existingDigest =
                savedPdfDigests[id]
                    ?: run {
                        val data =
                            try {
                                api.bytes("/api/bonds/documents/$id")
                            } catch (failure: ApiException) {
                                if (failure.status == 404) continue else throw failure
                            }
                        require(
                            data.size in 1..MAX_PDF_BYTES && data.take(5).toByteArray().decodeToString() == "%PDF-",
                        ) {
                            "The server did not return a PDF."
                        }
                        withContext(importWorkDispatcher) { importPdfDigest(data) }.also { savedPdfDigests[id] = it }
                    }
            if (existingDigest == digest) return document
        }
        return null
    }

    private suspend fun showExistingImport(
        document: JsonRecord,
        review: JsonRecord,
        requireComplete: Boolean = false,
        targetId: String? = null,
    ): Boolean {
        val id = document.text("id")
        val rawKind = review.text("kind")
        val kind = review.documentKind
        val prior = importHistory.firstOrNull {
            it.documentId == id && it.kind == rawKind && it.state == ImportState.SAVED
        }
        val records =
            try {
                when (kind) {
                    InvestmentDocumentKind.BOND,
                    InvestmentDocumentKind.BOND_ISSUANCE ->
                        api.request("/api/bonds/purchases").rows("purchases").also {
                            portfolio = portfolio.copy(purchases = it)
                        }
                    InvestmentDocumentKind.EQUITY ->
                        api.request("/api/bonds/equities").rows("holdings").also {
                            portfolio = portfolio.copy(holdings = it)
                        }
                    else -> emptyList()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (requireComplete || failure is ApiException && failure.status == 401) throw failure
                emptyList()
            }
        val purchase = completedImportPurchase(document, review, records, targetId)
        val statementRows =
            if (kind == InvestmentDocumentKind.STATEMENT)
                try {
                    api.request("/api/bonds/statement-items?documentId=$id").rows("items").filter { row ->
                        row.rows("sources").any { it.text("documentId") == id }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: ApiException) {
                    if (failure.status in listOf(404, 405)) emptyList() else throw failure
                }
            else emptyList()
        val outcome =
            when {
                purchase != null -> ImportOutcome.PURCHASE
                kind == InvestmentDocumentKind.BOND_ISSUANCE &&
                    targetId.isNullOrBlank() &&
                    (document.has("issuance") || prior?.outcome == ImportOutcome.ISSUANCE) -> ImportOutcome.ISSUANCE
                kind == InvestmentDocumentKind.STATEMENT &&
                    (statementRows.isNotEmpty() || prior?.outcome == ImportOutcome.STATEMENT) -> ImportOutcome.STATEMENT
                else -> null
            }
        if ((requireComplete || kind == InvestmentDocumentKind.STATEMENT) && outcome == null) return false
        updateImport {
            it.copy(
                state = ImportState.EXISTS,
                kind = rawKind,
                error = "",
                documentId = id,
                purchaseId = purchase?.text("id").orEmpty(),
                outcome = outcome,
                recorded =
                    if (outcome == ImportOutcome.STATEMENT)
                        if (statementRows.isEmpty()) prior?.recorded ?: 0
                        else statementRows.count { it.statementItemState == StatementItemState.RECORDED }
                    else 0,
                missing =
                    if (outcome == ImportOutcome.STATEMENT)
                        if (statementRows.isEmpty()) prior?.missing ?: 0
                        else
                            statementRows.count {
                                it.statementItemState in
                                    listOf(StatementItemState.MISSING, StatementItemState.REVIEW_REQUIRED)
                            }
                    else 0,
            )
        }
        importedPdf = null
        importedReview = null
        uploadedDocument = null
        retryPdf = null
        return true
    }

    /** A concurrent import may have saved this file since the review was opened. */
    private suspend fun checkExistingBeforeSave(
        review: JsonRecord,
        completed: () -> Unit,
        targetId: String? = null,
    ): Boolean {
        val requestedTarget = targetId ?: activeImportReceipt()?.targetId?.takeIf(String::isNotBlank)
        if (uploadedDocument != null) {
            val existing = documents.firstOrNull { it.text("id") == uploadedDocument }
            if (
                existing != null &&
                    showExistingImport(
                        existing,
                        review,
                        requireComplete = true,
                        targetId = requestedTarget,
                    )
            ) {
                completed()
                return true
            }
            return false
        }
        pdfImportProgress = PdfImportProgress(PdfImportStage.CHECKING)
        try {
            val existing = findExistingImportPdf(review) ?: return false
            if (showExistingImport(existing, review, requireComplete = true, targetId = requestedTarget)) {
                completed()
                return true
            }
            // The file can outlive its investment. Reuse the bytes, but still save the missing record.
            uploadedDocument = existing.text("id")
            updateImport { it.copy(documentId = existing.text("id")) }
            return false
        } finally {
            pdfImportProgress = null
        }
    }

    internal fun retryImport(
        id: String,
        actions: NativeActions,
        engine: InvestmentEngine,
        completed: (JsonRecord) -> Unit,
    ) {
        val entry = importJournal.find(id) ?: return
        val same = id == activeImportId && retryPdf != null
        val target = entry.targetId.takeIf(String::isNotBlank)
        val statement = if (same) retryStatement else statementItems.firstOrNull { it.text("id") == entry.statementId }
        val picker = if (same) ReceivedPdfActions(actions, retryPdf!!, entry.fileName) else actions
        importPurchasePdf(
            picker,
            engine,
            bondOnly = if (same) retryBondOnly else target != null && !target.startsWith("share-order:"),
            expectedStatement = statement,
            targetPurchaseId = target,
            retryEntryId = id,
            completed = completed,
        )
    }

    internal fun cancelImportReview(review: JsonRecord) {
        discardImportedPdf(review)
    }

    fun discardImportedPdf(review: JsonRecord) {
        if (importedReview === review) {
            if (activeImportReceipt()?.state !in listOf(ImportState.SAVED, ImportState.EXISTS))
                updateImport { it.copy(state = ImportState.CANCELLED, error = "") }
            importedPdf = null
            importedReview = null
            uploadedDocument = null
            retryPdf = null
        }
    }

    fun saveImportedPurchase(
        review: JsonRecord,
        purchase: JsonRecord,
        id: String?,
        completed: () -> Unit,
        selectedPendingOrderId: String? = null,
        expectedShare: JsonRecord? = null,
        clearShareOrderSelection: Boolean = false,
    ) = host.action {
        require(importedReview === review && importedPdf != null) { "Choose the PDF again before confirming." }
        if (expectedShare != null || selectedPendingOrderId != null || clearShareOrderSelection) {
            // A failed attempt can return to review and choose another action. Never retain its old order selection.
            review.put("pendingOrderId", "").put("pendingOrderVersion", 0)
        }
        if (expectedShare != null) {
            require(
                review.documentKind == InvestmentDocumentKind.EQUITY &&
                    id == expectedShare.text("id") &&
                    !id.isNullOrBlank() &&
                    id.matches(Regex("[A-Za-z0-9_-]{1,160}")) &&
                    sameShareContractSecurity(expectedShare, purchase),
            ) {
                "Review the saved purchase before updating it."
            }
            review.put("shareCorrectionExpected", JsonRecord(expectedShare.toString()))
        }
        if (selectedPendingOrderId != null) {
            val order =
                matchingPendingShareOrders(review, shareOrders).singleOrNull { it.text("id") == selectedPendingOrderId }
                    ?: error("This pending purchase has changed. Review it again before confirming.")
            pendingShareContractInput(review, order)
            review.put("pendingOrderId", order.text("id")).put("pendingOrderVersion", order.optInt("version"))
        }
        startSavingImport()
        val pendingOrderId = review.text("pendingOrderId")
        if (pendingOrderId.isNotBlank()) {
            val order =
                shareOrders.singleOrNull { it.text("id") == pendingOrderId }
                    ?: error("This order is no longer pending. Refresh your portfolio.")
            pendingShareContractInput(review, order)
        }
        if (
            pendingOrderId.isBlank() &&
                expectedShare == null &&
                checkExistingBeforeSave(review, completed, targetId = id)
        )
            return@action
        val bond = review.documentKind == InvestmentDocumentKind.BOND
        val reusingDocument = uploadedDocument != null
        try {
            if (uploadedDocument == null) {
                uploadPrivatePdf {
                    JsonRecord()
                        .put("label", if (bond) "Bond confirmation" else "Share purchase contract")
                        .put("instrumentName", purchase.text(if (bond) "bondName" else "securityName"))
                        .put("issuer", purchase.text(if (bond) "issuer" else "broker"))
                        .put("documentDate", purchase.text(if (bond) "purchaseDate" else "tradeDate"))
                        .put("category", if (bond) "Bond confirmation" else "Share contract")
                }
            }
            pdfImportProgress = PdfImportProgress(PdfImportStage.SAVING)
            val purchaseId = purchaseWriter.save(review, purchase, id, bond, reusingDocument, pendingOrderId)
            finishImport(ImportOutcome.PURCHASE, purchaseId)
            importedPdf = null
            importedReview = null
            uploadedDocument = null
            retryPdf = null
            completed()
            host.refreshAfterWrite("Purchase and PDF saved.")
        } finally {
            pdfImportProgress = null
        }
    }

    internal fun saveImportedStatement(review: JsonRecord, completed: () -> Unit) = host.action {
        require(
            importedReview === review && importedPdf != null && review.documentKind == InvestmentDocumentKind.STATEMENT,
        ) {
            "Choose the PDF again before saving."
        }
        val rows =
            review.rows("rows").map { JsonRecord(it.toString()).put("currency", "RWF").put("broker", "BK Capital") }
        val movements =
            review.rows("movements").map {
                JsonRecord(it.toString()).put("currency", "RWF").put("broker", "BK Capital")
            }
        require(rows.size + movements.size in 1..500) { "No records were found in this statement." }
        startSavingImport()
        if (checkExistingBeforeSave(review, completed)) return@action
        try {
            if (uploadedDocument == null) {
                uploadPrivatePdf {
                    JsonRecord()
                        .put("label", "BK Capital statement")
                        .put("category", "Statement")
                        .put("instrumentName", "Investment account statement")
                        .put("issuer", "BK Capital")
                        .put("documentDate", review.text("toDate"))
                }
            }
            pdfImportProgress = PdfImportProgress(PdfImportStage.SAVING)
            val result =
                api.request(
                    "/api/bonds/statement-items",
                    "POST",
                    JsonRecord()
                        .put("items", JsonList(rows))
                        .put("movements", JsonList(movements))
                        .put("documentId", uploadedDocument),
                )
            val checked = result.rows("rows")
            require(checked.isNotEmpty()) { "Statement results could not be verified. Try again." }
            finishImport(
                ImportOutcome.STATEMENT,
                recorded = checked.count { it.statementItemState == StatementItemState.RECORDED },
                missing =
                    checked.count {
                        it.statementItemState in listOf(StatementItemState.MISSING, StatementItemState.REVIEW_REQUIRED)
                    },
            )
            discardImportedPdf(review)
            completed()
            host.refreshAfterWrite("Statement PDF saved and records checked.")
        } finally {
            pdfImportProgress = null
        }
    }

    /** Journal the private evidence before validating the response, so a failed save retains its retry state. */
    private suspend fun uploadPrivatePdf(metadata: () -> JsonRecord) {
        val pdf = importedPdf!!
        val result =
            uploader.upload(
                pdf,
                pdfUploadId,
                metadata = metadata,
                progress = { sent, count ->
                    pdfImportProgress = PdfImportProgress(PdfImportStage.UPLOADING, "$sent / $count")
                },
            )
        uploadedDocument = result.text("documentId").takeIf(String::isNotBlank)
        updateImport { it.copy(documentId = uploadedDocument.orEmpty()) }
        require(uploadedDocument != null) { "The PDF could not be saved. Try again." }
    }

    fun saveImportedApplicationForm(review: JsonRecord, sharingConfirmed: Boolean, completed: () -> Unit) =
        host.action {
            require(host.canPublishApplicationForms) { "Only the owner can upload bond application forms." }
            require(importedReview === review && importedPdf != null) { "Choose the PDF again before saving." }
            require(sharingConfirmed) { "Confirm this is a blank form with no personal details." }
            val issue =
                applicationFormIssue(review, host.calendar)
                    ?: error("This form does not match a published calendar issuance.")
            require(bondApplicationUploadAllowed(issue, host.today)) {
                "Application form uploads are unavailable for this issuance."
            }
            startSavingImport()
            try {
                val response =
                    uploader.uploadApplicationForm(issue, requireNotNull(importedPdf), pdfUploadId) { sent, count ->
                        pdfImportProgress = PdfImportProgress(PdfImportStage.UPLOADING, "$sent / $count")
                    }
                uploadedDocument = response.text("documentId")
                finishImport(null)
                if (response.optBoolean("duplicate")) updateImport { it.copy(state = ImportState.EXISTS) }
                importedPdf = null
                importedReview = null
                retryPdf = null
                host.refreshAfterWrite("Shared application form saved.")
                completed()
            } finally {
                pdfImportProgress = null
            }
        }

    fun saveImportedIssuance(
        review: JsonRecord,
        confirmationTarget: JsonRecord? = null,
        sharingConfirmed: Boolean = false,
        completed: () -> Unit,
    ) = host.action {
        require(canPublishPublicData) { PUBLIC_DATA_PERMISSION_ERROR }
        require(importedReview === review && importedPdf != null) { "Choose the PDF again before saving." }
        val issuance = importedIssuanceInput(review)
        val expectedConfirmation = confirmationTarget?.let { pendingIssuanceConfirmation(review, it) }
        startSavingImport()
        if (checkExistingBeforeSave(review, completed, targetId = confirmationTarget?.text("id"))) return@action
        try {
            require(uploadedDocument != null || sharingConfirmed) {
                "Confirm that this report is public before sharing it."
            }
            val pdf = importedPdf!!
            val metadata =
                JsonRecord()
                    .put("visibility", "shared")
                    .put("label", "Bond issuance results")
                    .put("category", "Bond issuance")
                    .put("instrumentName", issuance.text("bondName"))
                    .put("issuer", issuance.text("issuer"))
                    .put("documentDate", issuance.text("issuanceDate"))
                    .put("issuance", issuance)
            var duplicate = false
            if (uploadedDocument == null) {
                val response =
                    uploader.upload(
                        pdf,
                        pdfUploadId,
                        metadata = { metadata },
                        stopAtDocument = true,
                        progress = { sent, count ->
                            pdfImportProgress = PdfImportProgress(PdfImportStage.UPLOADING, "$sent / $count")
                        },
                    )
                if (response.text("documentId").isNotBlank()) {
                    uploadedDocument = response.text("documentId").takeIf(String::isNotBlank)
                    require(uploadedDocument != null) { "The issuance report could not be saved. Try again." }
                    updateImport { it.copy(documentId = uploadedDocument.orEmpty()) }
                    duplicate = response.optBoolean("duplicate")
                }
            }
            if (confirmationTarget != null && expectedConfirmation != null) {
                pdfImportProgress = PdfImportProgress(PdfImportStage.SAVING)
                val current =
                    api.request("/api/bonds/purchases").rows("purchases").singleOrNull {
                        it.text("id") == confirmationTarget.text("id")
                    } ?: error("This pending purchase is no longer available. Refresh your portfolio.")
                require(current.text("issuanceDocumentId") == uploadedDocument) {
                    "This PDF does not match the pending bond or applied amount."
                }
                // A retry after a lost success response must not apply the purchase twice.
                if (InvestmentStatus.fromWireOrNull(current.text("status")) == InvestmentStatus.ACTIVE) {
                    require(
                        current.text("confirmationMethod") == "manual" &&
                            listOf("faceValue", "feesPaid", "pricePercent", "couponRate").all {
                                current.optDouble(it, Double.NaN) == expectedConfirmation.optDouble(it, Double.NaN)
                            },
                    ) {
                        "The purchase changed. Review its latest details before confirming."
                    }
                } else {
                    val latest = pendingIssuanceConfirmation(review, current)
                    require(current.optBoolean("canConfirmWithoutPdf")) {
                        "Use your personal PDF to confirm the final allocation and price."
                    }
                    require(
                        listOf("faceValue", "feesPaid", "accruedInterestPaid", "amountInvested").all {
                            latest.optDouble(it) == expectedConfirmation.optDouble(it)
                        },
                    ) {
                        "The purchase changed. Review its latest details before confirming."
                    }
                    api.request(
                        "/api/bonds/purchases/${current.text("id")}/confirm",
                        "POST",
                        JsonRecord().put("confirmed", true).put("issuanceDocumentId", uploadedDocument),
                    )
                }
            }
            finishImport(
                if (confirmationTarget != null) ImportOutcome.PURCHASE else ImportOutcome.ISSUANCE,
                confirmationTarget?.text("id").orEmpty(),
            )
            if (duplicate && confirmationTarget == null) updateImport { it.copy(state = ImportState.EXISTS) }
            discardImportedPdf(review)
            completed()
            host.refreshAfterWrite(
                if (confirmationTarget != null) "PDF saved and purchase confirmed."
                else if (duplicate) "This issuance is already saved. No extra copy was stored."
                else "Bond issuance and PDF saved.",
            )
        } finally {
            pdfImportProgress = null
        }
    }

    fun attach(account: String?) = importJournal.attach(account)

    fun recordCancellation() {
        if (activeImportReceipt()?.state in listOf(ImportState.READING, ImportState.SAVING))
            updateImport { it.copy(state = ImportState.CANCELLED, error = "") }
    }

    fun recordFailure(message: String) {
        if (activeImportReceipt()?.state in listOf(ImportState.READING, ImportState.SAVING))
            updateImport { it.copy(state = ImportState.FAILED, error = message) }
    }

    fun release() {
        importedPdf = null
        importedReview = null
        retryPdf = null
    }

    fun clear() {
        release()
        uploadedDocument = null
        activeImportId = null
        importJournal.detach()
        savedPdfDigests.clear()
        pdfImportProgress = null
    }
}
