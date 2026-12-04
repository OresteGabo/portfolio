package dev.orestegabo.portfolio.investments

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlinx.datetime.LocalDate

internal data class PortfolioReportData(
    val snapshot: PortfolioSnapshot,
    val quotes: JsonRecord?,
    val statementItems: List<JsonRecord>,
    val email: String,
    val monthlyTarget: Long,
    val today: LocalDate,
    val language: String,
    val couponReceipts: List<JsonRecord>? = null,
    val ledgerEntries: List<JsonRecord> = emptyList(),
    val investmentGoal: InvestmentGoal? = null,
) {
    val goal
        get() = investmentGoal ?: InvestmentGoal(monthlyAmount = monthlyTarget)
}

/** Uses the same valuation and contribution rules as the dashboard; never a truncated preview. */
internal fun generatePortfolioReport(data: PortfolioReportData): ByteArray {
    require(data.snapshot.recentPurchaseIds == null && data.snapshot.recentHoldingIds == null)
    require(validInvestmentTarget(data.monthlyTarget))
    return PortfolioReportWriter(data).generate()
}

/** Keeps renderer mutation in document order; sections do not own or mutate persisted records. */
private class PortfolioReportWriter(private val data: PortfolioReportData) {
    private val french = data.language == "fr"
    private val pdf =
        ReportPdf(
            t("INZIRA / PORTFOLIO REPORT", "INZIRA / RAPPORT DE PORTEFEUILLE"),
            t("Private financial report - All years", "Rapport financier privé - Toutes les années"),
            french = french,
        )
    private val snapshot =
        data.snapshot.copy(
            holdings =
                shareBalances(
                    data.snapshot.holdings,
                    data.ledgerEntries.filter { it.text("date") <= data.today.toString() },
                ),
        )

    fun generate(): ByteArray {
        appendOverview()
        appendCouponReceipts()
        appendShareGains()
        appendGoals()
        appendBondPurchases()
        appendSharePurchases()
        appendDocumentsAndCash()
        return pdf.finish(archive().toString())
    }

    private fun t(en: String, fr: String) = if (french) fr else en

    private fun number(value: Double): String {
        if (!value.isFinite()) return t("Unavailable", "Indisponible")
        val whole =
            abs(floor(value))
                .toLong()
                .toString()
                .reversed()
                .chunked(3)
                .joinToString(if (french) " " else ",")
                .reversed()
        return (if (value < 0) "-" else "") + whole
    }

    private fun cash(value: Double, currency: String = "RWF"): String {
        if (!value.isFinite()) return "$currency ${number(value)}"
        val rounded = roundedMoney(value)
        val cents = (abs(rounded) * 100).roundToLong()
        val whole = (cents / 100).toString().reversed().chunked(3).joinToString(if (french) " " else ",").reversed()
        val fraction =
            if (currency == "RWF" && cents % 100 == 0L) {
                ""
            } else {
                (if (french) "," else ".") + (cents % 100).toString().padStart(2, '0')
            }
        return "$currency " + (if (rounded < 0) "-" else "") + whole + fraction
    }

    /** Legacy report percentages truncate to tenths; this is separate from monetary rounding. */
    private fun rate(value: Double?): String {
        val finite = value?.takeIf { it.isFinite() } ?: return t("Unavailable", "Indisponible")
        val text = ((finite * 1000).toLong() / 10.0).toString()
        return if (french) text.replace('.', ',') + " %" else "$text%"
    }

    private fun status(value: String) =
        if (!french) value
        else
            when (InvestmentStatus.fromWireOrNull(value)) {
                InvestmentStatus.ACTIVE -> "Actif"
                InvestmentStatus.SUBMITTED -> "En attente"
                InvestmentStatus.SOLD -> "Vendu"
                InvestmentStatus.MATURED -> "Échu"
                InvestmentStatus.CANCELLED -> "Annulé"
                null -> value
            }

    private fun appendOverview() {
        pdf.heading(t("Your investment record", "Vos investissements"), large = true)
        pdf.paragraph("${data.email}  |  ${data.today}")
        pdf.paragraph(
            t(
                "All saved bond and share purchases, current holdings and target progress. Amounts are grouped by currency; currencies are never added together.",
                "Tous les achats d'obligations et d'actions enregistrés, les positions actuelles et la progression des objectifs. Les devises sont présentées séparément.",
            ),
        )
        if (
            snapshot.shareOrders.isNotEmpty() ||
                snapshot.purchases.any {
                    InvestmentStatus.fromWireOrNull(it.text("status")) == InvestmentStatus.SUBMITTED
                }
        )
            pdf.paragraph(
                t(
                    "Pending requests are included in totals and projections at their recorded amounts. They remain pending until confirmed.",
                    "Les demandes en attente sont incluses dans les totaux et projections à leurs montants enregistrés jusqu’à confirmation.",
                ),
            )
        val valuations = snapshot.valuation(data.today, data.quotes)
        if (valuations.isEmpty()) pdf.paragraph(t("No investments recorded yet.", "Aucun investissement enregistré."))
        valuations.forEach { value ->
            val cost = value.cost
            pdf.ensure(410.0)
            pdf.banner(
                t("Estimated investment worth", "Patrimoine investi estimé"),
                cash(value.estimatedNetWorth, cost.currency),
            )
            val gains = value.shares.mapNotNull { it.gainLoss }
            pdf.summaryMetrics(
                listOf(
                    ReportMetric(t("Bond principal", "Capital obligataire"), cash(cost.bondFaceValue, cost.currency)),
                    ReportMetric(
                        t("RSE equity value", "Valeur des actions RSE"),
                        cash(value.shareValue, cost.currency),
                    ),
                    ReportMetric(
                        t("Total cash cost of active holdings", "Coût total des positions actives"),
                        cash(cost.investedCash, cost.currency),
                    ),
                    ReportMetric(
                        t("Annual net coupon (including pending)", "Coupon net annuel (attente incluse)"),
                        cash(cost.netAnnualCoupon, cost.currency),
                    ),
                    ReportMetric(
                        t(
                            "Unrealized share gain / loss (priced holdings)",
                            "Gain / perte latent(e) des actions cotées",
                        ),
                        if (gains.isEmpty()) t("Unavailable", "Indisponible") else cash(gains.sum(), cost.currency),
                        gains.takeIf { it.isNotEmpty() }?.sum(),
                    ),
                ),
            )
            if (cost.pendingAnnualCoupon > 0)
                pdf.paragraph(
                    t(
                        "Annual net coupon: ${cash(cost.confirmedAnnualCoupon,cost.currency)} confirmed + ${cash(cost.pendingAnnualCoupon,cost.currency)} pending. Missing pending rates are estimates from public treasury coupons by tenor, after saved withholding tax. Contracts and payment dates are unchanged.",
                        "Coupon net annuel : ${cash(cost.confirmedAnnualCoupon,cost.currency)} confirmé + ${cash(cost.pendingAnnualCoupon,cost.currency)} en attente. Les taux manquants sont estimés selon les coupons publics par durée, après la retenue enregistrée. Contrats et échéances inchangés.",
                    ),
                )
            if (cost.unavailablePendingCouponCount > 0)
                pdf.paragraph(
                    t(
                        "Some pending coupons could not be estimated and are excluded.",
                        "Certains coupons en attente n’ont pas pu être estimés et sont exclus.",
                    ),
                )
            pdf.allocation(
                t("Asset allocation", "Répartition des actifs"),
                t("Bonds", "Obligations"),
                t("Shares", "Actions"),
                cost.bondFaceValue,
                value.shareValue,
            )
            if (value.unpricedShares > 0)
                pdf.paragraph(
                    t(
                        "${value.unpricedShares} unpriced position(s) use purchase cash cost; their gains are unavailable.",
                        "${value.unpricedShares} position(s) sans cours sont valorisées au coût d'achat ; leurs gains sont indisponibles.",
                    ),
                )
            pdf.gap()
        }
        val quoteDate = data.quotes?.optJSONObject("source")?.text("publishedAt").orEmpty().take(10)
        pdf.paragraph(
            t(
                "Quote date: ${quoteDate.ifBlank { "unavailable" }}. These are unrealized changes since purchase, after recorded buying costs. The main valuation excludes cash, dividends and realized gains; recorded cash and income appear separately below. Liabilities and future selling fees are not calculated. Coupons are annual estimates, not income received. Bond principal is not a market valuation.",
                "Date des cours : ${quoteDate.ifBlank { "indisponible" }}. Les gains latents incluent les frais d'achat enregistrés. Produits de vente, gains réalisés, dividendes, liquidités, dettes et frais de vente futurs ne sont pas calculés. Les coupons sont des estimations annuelles, pas des revenus reçus. Le capital obligataire n'est pas une valeur de marché.",
            ),
        )
        if (
            data.quotes?.optJSONObject("source")?.let { it.optBoolean("stale") || it.text("status") == "error" } == true
        )
            pdf.paragraph(
                t(
                    "Available prices may be stale. Check the quote date before relying on this estimate.",
                    "Les cours disponibles peuvent être anciens. Vérifiez leur date avant de vous fier à cette estimation.",
                ),
            )
    }

    private fun appendCouponReceipts() {
        data.couponReceipts?.let { receipts ->
            pdf.newPage()
            pdf.heading(t("Coupon receipts", "Réceptions des coupons"), large = true)
            pdf.paragraph(
                t(
                    "Receipts reflect manual confirmations or automatic marking, not bank verification. Due dates use Rwanda time.",
                    "Les réceptions sont confirmées manuellement ou marquées automatiquement, sans vérification bancaire. Les échéances suivent l'heure du Rwanda.",
                ),
            )
            if (receipts.isEmpty()) {
                pdf.paragraph(t("No coupon receipts recorded.", "Aucune réception de coupon enregistrée."))
            } else {
                pdf.table(
                    listOf(
                        t("Due date", "Échéance"),
                        t("Bond", "Obligation"),
                        t("Net amount", "Montant net"),
                        t("Status", "Statut"),
                    ),
                    receipts.map(::couponReceiptRow),
                    listOf(95.0, 160.0, 145.0, 123.0),
                )
            }
        }
    }

    private fun couponReceiptRow(receipt: JsonRecord): List<String> {
        val dueDate = receipt.text("dueDate")
        val name =
            snapshot.purchases.firstOrNull { it.text("id") == receipt.text("purchaseId") }?.text("bondName")
                ?: receipt.text("purchaseId")
        val amount = cash(receipt.optDouble("amount"), receipt.text("currency").ifBlank { "RWF" })
        val state =
            when {
                !receipt.optBoolean("received") -> t("Not received", "Non reçu")
                receipt.text("method") == "automatic" -> t("Automatic", "Automatique")
                else -> t("Confirmed", "Confirmé")
            }
        return listOf(dueDate, name, amount, state)
    }

    private fun appendShareGains() {
        pdf.newPage()
        pdf.heading(t("Shares: gains and losses", "Actions : gains et pertes"), large = true)
        val positions =
            snapshot
                .valuedShares(data.today, data.quotes)
                .sortedWith(
                    compareBy<ValuedSharePosition> { it.position.currency }
                        .thenByDescending { it.gainLoss ?: -Double.MAX_VALUE },
                )
        if (positions.isEmpty()) pdf.paragraph(t("No active shares.", "Aucune action active."))
        positions.forEach { value ->
            val p = value.position
            val name = snapshot.holdings.firstOrNull { it.text("ticker") == p.ticker }?.text("securityName").orEmpty()
            pdf.record(
                listOf(p.ticker, name).filter { it.isNotBlank() }.distinct().joinToString(" / "),
                listOf(
                    t("Shares", "Actions") to number(p.shares),
                    t("Purchase cash cost", "Coût d'achat") to cash(p.cashCost, p.currency),
                    t("Closing price", "Cours de clôture") to
                        (value.closingPrice?.let { cash(it, p.currency) } ?: t("Unavailable", "Indisponible")),
                    t("Estimated value", "Valeur estimée") to cash(value.estimatedValue, p.currency),
                    t("Unrealized gain / loss", "Gain / perte latent(e)") to
                        (value.gainLoss?.let { cash(it, p.currency) + " / " + rate(value.gainLossRate) }
                            ?: t("Unavailable", "Indisponible")),
                ),
                highlightLast = value.gainLoss,
            )
        }
    }

    private fun appendGoals() {
        pdf.newPage()
        pdf.heading(t("Investment targets", "Objectifs d'investissement"), large = true)
        val yearlyGoal = data.goal.period == InvestmentGoalPeriod.YEARLY
        pdf.paragraph(
            if (yearlyGoal)
                t(
                    "Reference yearly goal: ${cash(data.goal.yearlyAmount.toDouble())}. Calendar year: January-December.",
                    "Objectif annuel de reference : ${cash(data.goal.yearlyAmount.toDouble())}. Annee civile : janvier-decembre.",
                )
            else
                t(
                    "Reference monthly target: ${cash(data.monthlyTarget.toDouble())}. Annual reference: ${cash(data.goal.annualReference)}.",
                    "Objectif mensuel de reference : ${cash(data.monthlyTarget.toDouble())}. Reference annuelle : ${cash(data.goal.annualReference)}.",
                ),
        )
        pdf.paragraph(
            t(
                "The current goal setting is used for every year; historical goal changes are not stored. Progress includes confirmed purchases and pending requests in RWF, including recorded fees. Pending amounts are shown separately as part of the total.",
                "Le reglage actuel est applique a chaque annee ; les anciens objectifs ne sont pas conserves. La progression inclut les achats confirmes et les demandes en attente en RWF, frais compris. Les montants en attente sont detailles separement.",
            ),
        )
        val years = reportYears(data)
        val annualTotals = years.associateWith { year ->
            (1..12).map { month ->
                requireNotNull(
                    monthlyInvestmentProgress(
                        snapshot.copy(monthlyInvestmentTotals = null),
                        LocalDate(year, month, 1),
                        data.monthlyTarget,
                        data.today,
                    ),
                )
            }
        }
        annualTotals.forEach { (year, rows) ->
            val total = rows.sumOf { it.invested }
            pdf.bar(
                year.toString(),
                total,
                maxOf(data.goal.annualReference, total),
                "${cash(total)} / ${cash(data.goal.annualReference)}",
            )
        }
        val months =
            if (french) listOf("Jan", "Fév", "Mars", "Avr", "Mai", "Juin", "Juil", "Août", "Sept", "Oct", "Nov", "Déc")
            else listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        annualTotals.forEach { (year, rows) ->
            pdf.ensure(485.0)
            pdf.heading(year.toString())
            pdf.metric(
                t("Invested / annual reference", "Investi / référence annuelle"),
                "${cash(rows.sumOf { it.invested })} / ${cash(data.goal.annualReference)}",
            )
            if (yearlyGoal)
                pdf.table(
                    listOf(t("Month", "Mois"), t("Confirmed RWF", "Confirme RWF"), t("Pending RWF", "En attente RWF")),
                    rows.mapIndexed { index, row ->
                        val future = LocalDate(year, index + 1, 1) > data.today
                        listOf(
                            months[index],
                            if (future) "-" else number(row.confirmed),
                            if (future) "-" else number(row.pending),
                        )
                    },
                    listOf(100.0, 220.0, 203.0),
                )
            else
                pdf.table(
                    listOf(
                        t("Month", "Mois"),
                        t("Confirmed RWF", "Confirmé RWF"),
                        t("Pending RWF", "En attente RWF"),
                        t("Target RWF", "Objectif RWF"),
                        t("Progress", "Progression"),
                    ),
                    rows.mapIndexed { index, row ->
                        val future = LocalDate(year, index + 1, 1) > data.today
                        listOf(
                            months[index],
                            if (future) "-" else number(row.confirmed),
                            if (future) "-" else number(row.pending),
                            number(row.target.toDouble()),
                            if (future) "-" else rate(row.invested / row.target),
                        )
                    },
                    listOf(64.0, 124.0, 124.0, 124.0, 87.0),
                )
        }
    }

    private fun appendBondPurchases() {
        pdf.newPage()
        pdf.heading(t("All bond purchases", "Tous les achats d'obligations"), true)
        pdf.paragraph(
            t(
                "${snapshot.purchases.size} record(s). Pending requests are included in estimated portfolio worth; inactive records are excluded.",
                "${snapshot.purchases.size} entrée(s). Les demandes en attente sont incluses dans la valeur estimée ; les entrées inactives sont exclues.",
            ),
        )
        snapshot.purchases
            .sortedByDescending { it.text("purchaseDate") }
            .forEach { bond ->
                val c = bond.text("currency")
                pdf.record(
                    bond.text("bondName").ifBlank { bond.text("id") },
                    listOf(
                        t("Status / purchase date", "Statut / date d'achat") to
                            "${status(bond.text("status"))} / ${bond.text("purchaseDate")}",
                        "ISIN" to bond.text("isin"),
                        t("Issuer", "Émetteur") to bond.text("issuer"),
                        t("Principal / cash cost", "Capital / coût total") to
                            "${cash(bond.optDouble("faceValue", 0.0), c)} / ${cash(bond.bondCashCost(), c)}",
                        t("Coupon / withholding tax", "Coupon / retenue fiscale") to
                            "${rate(bond.optDouble("couponRate", 0.0))} / ${rate(bond.optDouble("withholdingTaxRate", 0.0))}",
                        t("Annual net coupon (contract)", "Coupon net annuel (contrat)") to
                            cash(bond.netAnnualBondCoupon(), c),
                        t("Settlement / maturity", "Règlement / échéance") to
                            "${bond.text("settlementDate")} / ${bond.text("maturityDate")}",
                        t("Broker", "Courtier") to bond.text("broker"),
                        t("Record ID", "Identifiant") to bond.text("id"),
                    ),
                )
            }
    }

    private fun appendSharePurchases() {
        pdf.newPage()
        pdf.heading(t("All share purchases", "Tous les achats d'actions"), true)
        pdf.paragraph(t("${snapshot.holdings.size} record(s).", "${snapshot.holdings.size} entrée(s)."))
        snapshot.holdings
            .sortedByDescending { it.text("tradeDate") }
            .forEach { share ->
                val c = share.text("currency")
                pdf.record(
                    "${share.text("ticker")} / ${share.text("securityName")}",
                    listOf(
                        t("Status / trade date", "Statut / date d'achat") to
                            "${status(share.text("status"))} / ${share.text("tradeDate")}",
                        "ISIN" to share.text("isin"),
                        t("Shares", "Actions") to number(share.optDouble("shares", 0.0)),
                        t("Purchase price per share", "Prix d'achat unitaire") to
                            cash(share.optDouble("pricePerShare", 0.0), c),
                        t("Total cash cost", "Coût total décaissé") to
                            cash(share.optDouble("netAmountPayable", 0.0), c),
                        t("Contract / broker", "Contrat / courtier") to
                            "${share.text("contractNote")} / ${share.text("broker")}",
                        t("Record ID", "Identifiant") to share.text("id"),
                    ),
                )
            }
        if (snapshot.shareOrders.isNotEmpty()) {
            pdf.heading(t("Pending share orders", "Ordres d’actions en attente"))
            snapshot.shareOrders.forEach { order ->
                pdf.record(
                    order.text("securityName"),
                    listOf(
                        t("Status", "Statut") to t("Pending", "En attente"),
                        t("Shares", "Actions") to number(order.optDouble("shares")),
                        t("Estimated cash cost", "Coût estimé") to
                            cash(order.optDouble("estimatedTotal"), order.text("currency")),
                    ),
                )
            }
        }
    }

    private fun appendDocumentsAndCash() {
        pdf.newPage()
        pdf.heading(t("Documents and missing records", "Documents et entrées à compléter"), true)
        pdf.paragraph(
            t(
                "Original PDFs are not included in this report. Download them separately from Documents before deleting your account. A structured portfolio-data.json attachment inside this PDF preserves saved investment fields and document metadata. This is an archive, not an automatic restore file.",
                "Les PDF originaux ne sont pas inclus dans ce rapport. Téléchargez-les séparément depuis Documents avant de supprimer votre compte. Une pièce jointe portfolio-data.json dans ce PDF conserve les champs enregistrés et les métadonnées des documents. Il s'agit d'une archive, pas d'un fichier de restauration automatique.",
            ),
        )
        snapshot.documents.forEach { document ->
            pdf.record(
                document.text("label").ifBlank { document.text("originalFileName").ifBlank { document.text("id") } },
                listOf(
                    t("Document ID", "Identifiant du document") to document.text("id"),
                    t("Created", "Créé le") to document.text("createdAt"),
                ),
            )
        }
        if (snapshot.documents.isEmpty()) pdf.paragraph(t("No saved documents.", "Aucun document enregistré."))
        data.statementItems.forEach { row ->
            pdf.record(
                row.text("title").ifBlank { t("Missing purchase contract", "Contrat d'achat manquant") },
                listOf(
                    t("Date", "Date") to row.text("date"),
                    t("Amount", "Montant") to cash(row.optDouble("amount")),
                    t("Contract", "Contrat") to row.text("contractNote"),
                    t("Record ID", "Identifiant") to row.text("id"),
                ),
            )
        }
        pdf.heading(t("Recorded cash and income", "Tresorerie et revenus enregistres"), true)
        pdf.paragraph(
            t(
                "Separate from investment worth. Reconcile opening funding, missing cash movements and manually confirmed coupons with your broker. Automatic markings are excluded. Realized gains allocate purchase costs proportionally within the selected purchase; this is not a tax calculation.",
                "Separe du patrimoine investi. Rapprochez le financement initial, les mouvements manquants et les coupons confirmes manuellement avec votre courtier. Les marquages automatiques sont exclus. Ce calcul ne constitue pas un calcul fiscal.",
            ),
        )
        recordedCash(data.snapshot, data.couponReceipts.orEmpty(), data.ledgerEntries, data.today).forEach { row ->
            pdf.record(
                row.currency,
                listOf(
                    t("Recorded cash", "Tresorerie enregistree") to cash(row.balance, row.currency),
                    t("Dividends received", "Dividendes recus") to cash(row.dividends, row.currency),
                    t("Realized gain / loss", "Gain / perte realise(e)") to cash(row.realizedGain, row.currency),
                ),
            )
        }
    }

    private fun archive(): JsonRecord {
        return JsonRecord()
            .put("format", "gabo-portfolio-report-v1")
            .put("generatedOn", data.today.toString())
            .put("cashLedger", JsonList(data.ledgerEntries))
            .put("couponReceipts", data.couponReceipts?.let(::JsonList))
            .put("email", data.email)
            .put("monthlyTargetRwf", data.monthlyTarget)
            .put("targetBasis", "current-setting-not-historical")
            .put("goalPeriod", data.goal.period.key)
            .put("yearlyTargetRwf", data.goal.yearlyAmount)
            .put("activeTargetRwf", data.goal.amount)
            .put("purchases", JsonList(snapshot.purchases))
            .put("holdings", JsonList(snapshot.holdings))
            .put("shareOrders", JsonList(snapshot.shareOrders))
            .put("couponReferences", JsonList(snapshot.couponReferences))
            .put("documents", JsonList(snapshot.documents))
            .put("missingStatementItems", JsonList(data.statementItems))
    }
}

internal fun reportYears(data: PortfolioReportData): List<Int> =
    (data.snapshot.purchases.mapNotNull { calendarDate(it.text("purchaseDate"))?.year } +
            data.snapshot.holdings.mapNotNull { calendarDate(it.text("tradeDate"))?.year } +
            data.snapshot.shareOrders.mapNotNull { calendarDate(it.text("requestDate"))?.year } +
            data.today.year)
        .filter { it in 1900..data.today.year }
        .distinct()
        .sortedDescending()
