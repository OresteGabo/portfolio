package dev.orestegabo.portfolio.investments

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.orestegabo.portfolio.design.StructColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val exchangeTileWidth = 58.dp
private val exchangeTileHeight = 40.dp
private val purchaseSceneGap = 14.dp
private val purchaseSceneHeight = 440.dp

@Composable
internal fun RecapTreasuryPurchases(purchases: InvestmentRecapPurchases, progress: Float, reducedMotion: Boolean) {
    val exchange =
        when {
            !purchases.hasShareActivity -> 0f
            reducedMotion -> if (progress >= .875f) 1f else 0f
            else -> easedBetween(progress, .75f, .97f)
        }
    val dock = if (reducedMotion) exchange else easedBetween(progress, .87f, 1f) * exchange
    var headerHeight by remember { mutableIntStateOf(0) }
    var logoCenterY by remember { mutableStateOf(0f) }
    var stageOrigin by remember { mutableStateOf(Offset.Zero) }
    val dark = MaterialTheme.colorScheme.background.luminance() < .5f
    BoxWithConstraints(
        Modifier.fillMaxWidth().heightIn(min = purchaseSceneHeight).onGloballyPositioned {
            stageOrigin = it.positionInRoot()
        },
    ) {
        val width = maxWidth
        Column(verticalArrangement = Arrangement.spacedBy(purchaseSceneGap)) {
            Box(
                Modifier.fillMaxWidth().heightIn(min = 54.dp).onSizeChanged { headerHeight = it.height },
                contentAlignment = Alignment.CenterStart,
            ) {
                if (dock < .98f) {
                    Box(Modifier.graphicsLayer { alpha = 1f - dock }.hiddenWhileTransparent(1f - dock)) {
                        RecapFilmHeading("Your purchases")
                    }
                }
                if (dock > 0f) {
                    RecapExchangeHeader(
                        Modifier.graphicsLayer { alpha = dock }.hiddenWhileTransparent(dock),
                        showsMark = false,
                    )
                }
            }
            Box(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge)) {
                if (exchange > 0f) {
                    Box(
                        Modifier.matchParentSize()
                            .background(Brush.linearGradient(StructColors.Dashboard.paymentGradient.resolve(dark))),
                    )
                }
                Box(Modifier.graphicsLayer { alpha = 1f - exchange }.hiddenWhileTransparent(1f - exchange)) {
                    RecapFilmPanel(StructColors.Dashboard.worthGradient) {
                        RecapPurchaseHeading("Treasury bond purchases", Modifier.align(Alignment.CenterHorizontally))
                        Box(
                            Modifier.fillMaxWidth().height(132.dp).onGloballyPositioned {
                                logoCenterY = it.positionInRoot().y + it.size.height / 2f
                            },
                        )
                        RecapFilmSummaryLine(
                            "Confirmed purchases",
                            formatNumber(purchases.treasuryBondPurchases.toDouble()),
                        )
                        if (purchases.pendingTreasuryBondApplications > 0) {
                            RecapFilmSummaryLine(
                                "Pending bond applications",
                                formatNumber(purchases.pendingTreasuryBondApplications.toDouble()),
                            )
                        }
                    }
                }
                if (exchange > 0f) {
                    RecapPurchaseHeading(
                        "Rwanda Stock Exchange",
                        Modifier.align(Alignment.TopCenter)
                            .padding(20.dp)
                            .graphicsLayer { alpha = exchange * (1f - dock) }
                            .hiddenWhileTransparent(exchange * (1f - dock)),
                    )
                }
            }
        }
        if (logoCenterY > 0f) {
            val tileWidth = 156.dp
            val tileHeight = 104.dp
            Box(
                Modifier.size(tileWidth, tileHeight)
                    .clearAndSetSemantics {}
                    .graphicsLayer {
                        val originX = width.toPx() / 2f
                        val originY = logoCenterY - stageOrigin.y
                        val destinationX = exchangeTileWidth.toPx() / 2f
                        val destinationY = headerHeight / 2f
                        translationX = originX + (destinationX - originX) * dock - size.width / 2f
                        translationY = originY + (destinationY - originY) * dock - size.height / 2f
                        scaleX = 1f + (exchangeTileWidth / tileWidth - 1f) * dock
                        scaleY = 1f + (exchangeTileHeight / tileHeight - 1f) * dock
                    }
                    .clip(MaterialTheme.shapes.large)
                    .background(StructColors.Document.issuerLogoBacking),
                contentAlignment = Alignment.Center,
            ) {
                if (exchange < 1f) {
                    InvestmentLogo(
                        bond = true,
                        prominent = true,
                        modifier =
                            Modifier.size(90.dp).graphicsLayer {
                                alpha = 1f - exchange
                                scaleX = 1f - exchange * .24f
                                scaleY = scaleX
                            },
                    )
                }
                if (exchange > 0f) {
                    RecapRseMark(
                        Modifier.fillMaxSize().graphicsLayer {
                            alpha = exchange
                            scaleX = .76f + .24f * exchange
                            scaleY = scaleX
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun RecapShareSpotlight(company: InvestmentRecapShareCompany, progress: Float, reducedMotion: Boolean) {
    val arrival = if (reducedMotion) 1f else easedBetween(progress, 0f, .23f)
    val departure = if (reducedMotion) 0f else easedBetween(progress, .79f, 1f)
    val opacity = (.3f + .7f * arrival) * (1f - .5f * departure)
    Column(
        Modifier.fillMaxWidth().heightIn(min = purchaseSceneHeight),
        verticalArrangement = Arrangement.spacedBy(purchaseSceneGap),
    ) {
        RecapExchangeHeader()
        RecapFilmPanel(StructColors.Dashboard.paymentGradient) {
            Box(
                Modifier.fillMaxWidth().height(150.dp).clearAndSetSemantics {},
                contentAlignment = Alignment.Center,
            ) {
                RecapLogoGlow(Modifier.matchParentSize())
                InvestmentLogo(
                    ticker = company.logoTicker(),
                    prominent = true,
                    modifier =
                        Modifier.size(152.dp, 104.dp).graphicsLayer {
                            alpha = opacity
                            scaleX = .8f + .2f * arrival - .08f * departure
                            scaleY = scaleX
                            translationX = (-18 * (1f - arrival) + 10 * departure).dp.toPx()
                        },
                )
            }
            Column(
                Modifier.fillMaxWidth().graphicsLayer {
                    alpha = opacity
                    translationY = ((1f - arrival) * 12).dp.toPx()
                },
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RecapPurchaseHeading(company.displayName())
                FinancialText(
                    company.shareQuantityLabel(),
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
                FinancialText(
                    company.purchaseCountLabel(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
internal fun RecapShareSummary(purchases: InvestmentRecapPurchases, progress: Float, reducedMotion: Boolean) {
    val confirmedSharePurchases = purchases.shareCompanies.sumOf { it.purchaseCount.toLong() }
    val labelAppearance =
        if (reducedMotion || purchases.shareCompanies.isEmpty()) 1f else easedBetween(progress, .18f, .30f)
    Column(
        Modifier.fillMaxWidth().heightIn(min = purchaseSceneHeight),
        verticalArrangement = Arrangement.spacedBy(purchaseSceneGap),
    ) {
        RecapExchangeHeader()
        RecapFilmPanel(StructColors.Dashboard.paymentGradient) {
            Column(
                Modifier.fillMaxWidth()
                    .graphicsLayer { alpha = labelAppearance }
                    .hiddenWhileTransparent(labelAppearance),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RecapFilmSummaryLine("Confirmed share purchases", formatNumber(confirmedSharePurchases.toDouble()))
                if (purchases.pendingShareOrders > 0) {
                    RecapFilmSummaryLine("Pending share orders", formatNumber(purchases.pendingShareOrders.toDouble()))
                }
            }
            if (purchases.shareCompanies.isNotEmpty()) {
                RecapShareCompanyGather(purchases.shareCompanies, progress, reducedMotion, labelAppearance)
            }
        }
    }
}

@Composable
private fun RecapExchangeHeader(modifier: Modifier = Modifier, showsMark: Boolean = true) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 54.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showsMark) {
            RecapRseMark(Modifier.size(exchangeTileWidth, exchangeTileHeight).clearAndSetSemantics {})
        } else {
            Spacer(Modifier.size(exchangeTileWidth, exchangeTileHeight))
        }
        AppText(
            "Rwanda Stock Exchange",
            Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun RecapShareCompanyGather(
    companies: List<InvestmentRecapShareCompany>,
    progress: Float,
    reducedMotion: Boolean,
    labelAppearance: Float,
) {
    val density = LocalDensity.current
    val slots = remember(companies) { mutableStateMapOf<Int, Offset>() }
    var sceneOrigin by remember { mutableStateOf(Offset.Zero) }
    val accent = MaterialTheme.colorScheme.primary
    val tileWidth = 52.dp
    val tileHeight = 42.dp
    // Each logo moves from the shared hub to its measured row. Measured destinations keep large text scrollable.
    BoxWithConstraints(
        Modifier.fillMaxWidth().heightIn(min = 112.dp).onGloballyPositioned { sceneOrigin = it.positionInRoot() },
    ) {
        val hub = with(density) { Offset(maxWidth.toPx() / 2f, 68.dp.toPx()) }
        val radiusX = with(density) { (maxWidth * .28f).coerceAtMost(84.dp).toPx() }
        val radiusY = with(density) { 40.dp.toPx() }
        val bendDistance = with(density) { 26.dp.toPx() }
        val arrivals =
            companies.indices.map { index ->
                val start = .04f + (.028f * index).coerceAtMost(.23f)
                if (reducedMotion) 1f else easedBetween(progress, start, start + .20f)
            }
        val positions =
            companies.indices.map { index ->
                val angle = -PI / 2 + 2 * PI * index / companies.size
                val origin = hub + Offset(cos(angle).toFloat() * radiusX, sin(angle).toFloat() * radiusY)
                val destination = slots[index]?.minus(sceneOrigin) ?: origin
                val arrival = arrivals[index]
                val bend = sin(PI * arrival).toFloat() * bendDistance
                origin + (destination - origin) * arrival + Offset(bend, -.42f * bend)
            }
        Column(Modifier.fillMaxWidth()) {
            companies.forEachIndexed { index, company ->
                val labels = labelAppearance * arrivals[index]
                HorizontalDivider(
                    Modifier.graphicsLayer { alpha = labels },
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(tileWidth, tileHeight).onGloballyPositioned {
                            slots[index] = it.positionInRoot() + Offset(it.size.width / 2f, it.size.height / 2f)
                        },
                    ) {
                        if (reducedMotion) {
                            InvestmentLogo(
                                ticker = company.logoTicker(),
                                prominent = true,
                                modifier = Modifier.fillMaxSize().clearAndSetSemantics {},
                            )
                        }
                    }
                    Column(
                        Modifier.weight(1f).graphicsLayer { alpha = labels }.hiddenWhileTransparent(labels),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AppText(
                            company.displayName(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        FinancialText(company.shareQuantityLabel(), style = MaterialTheme.typography.bodyMedium)
                        FinancialText(
                            company.purchaseCountLabel(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
        if (!reducedMotion) {
            Canvas(Modifier.matchParentSize().clearAndSetSemantics {}) {
                positions.forEachIndexed { index, position ->
                    val opacity = .28f * (1f - arrivals[index])
                    if (opacity > 0f) drawLine(accent.copy(alpha = opacity), hub, position, 1.dp.toPx())
                }
                val hubOpacity = .28f * (1f - arrivals.max())
                if (hubOpacity > 0f) drawCircle(accent.copy(alpha = hubOpacity), 7.dp.toPx(), hub)
            }
            companies.forEachIndexed { index, company ->
                val position = positions[index]
                val arrival = arrivals[index]
                InvestmentLogo(
                    ticker = company.logoTicker(),
                    prominent = true,
                    modifier =
                        Modifier.size(tileWidth, tileHeight)
                            .clearAndSetSemantics {}
                            .graphicsLayer {
                                translationX = position.x - size.width / 2f
                                translationY = position.y - size.height / 2f
                                scaleX = 1f + (1f - arrival) * .27f
                                scaleY = scaleX
                            },
                )
            }
        }
    }
}

@Composable
private fun RecapLogoGlow(modifier: Modifier) {
    val glow = MaterialTheme.colorScheme.primary.copy(alpha = .14f)
    Canvas(modifier) {
        val radius = size.minDimension * .52f
        if (radius > 0f) drawCircle(Brush.radialGradient(listOf(glow, Color.Transparent), center, radius), radius)
    }
}

@Composable
private fun RecapPurchaseHeading(title: String, modifier: Modifier = Modifier) {
    AppText(
        title,
        modifier.semantics { heading() },
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
    )
}

private fun easedBetween(progress: Float, start: Float, end: Float): Float =
    FastOutSlowInEasing.transform(((progress - start) / (end - start)).coerceIn(0f, 1f))

private fun Modifier.hiddenWhileTransparent(alpha: Float): Modifier =
    if (alpha < .1f) semantics { hideFromAccessibility() } else this

private fun InvestmentRecapShareCompany.logoTicker() = ticker.ifBlank { companyName.ifBlank { "?" } }

private fun InvestmentRecapShareCompany.displayName(): String =
    when {
        companyName.isBlank() -> ticker.ifBlank { "Unidentified company" }
        ticker.isBlank() || companyName.equals(ticker, ignoreCase = true) -> companyName
        else -> "$companyName ($ticker)"
    }

private fun InvestmentRecapShareCompany.purchaseCountLabel(): String {
    val count = formatNumber(purchaseCount.toDouble())
    return if (purchaseCount == 1) "$count purchase" else "$count purchases"
}

private fun InvestmentRecapShareCompany.shareQuantityLabel(): String {
    val shares = sharesPurchased ?: return "Share quantity unavailable"
    val quantity = formatNumber(shares)
    return if (shares == 1.0) "$quantity share purchased" else "$quantity shares purchased"
}
