package dev.orestegabo.portfolio.investments

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.orestegabo.portfolio.design.StructColors
import dev.orestegabo.portfolio.design.ThemeGradient
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun RecapFilmAtmosphere(positionSeconds: Float, reducedMotion: Boolean) {
    val dark = MaterialTheme.colorScheme.background.luminance() < .5f
    val gold = StructColors.Dashboard.balanceGlow.resolve(dark)
    Canvas(Modifier.fillMaxSize().clearAndSetSemantics {}) {
        val drift = if (reducedMotion) 0f else sin(positionSeconds * .36f) * .075f
        drawRect(
            Brush.radialGradient(
                colors = listOf(gold.copy(alpha = if (dark) .15f else .17f), Color.Transparent),
                center = Offset(size.width * (.83f + drift), size.height * .28f),
                radius = size.width * .92f,
            ),
        )
    }
}

@Composable
internal fun RecapFilmFrame(
    recap: InvestmentYearRecap,
    film: InvestmentRecapFilm,
    shot: RecapShot,
    progress: Float,
    steadyFrame: Boolean,
    hidden: Boolean,
    yearToDate: Boolean,
) {
    // The RSE stage is continuous through its spotlights and the final logo gathering.
    val continuous =
        shot == RecapShot.TreasuryPurchases || shot is RecapShot.ShareSpotlight || shot == RecapShot.ShareSummary
    val rise = if (steadyFrame || continuous || shot == RecapShot.Opening) 1f else recapEase(progress * 10f)
    val fade = if (steadyFrame || continuous || shot == RecapShot.Closing) 1f else recapEase((1 - progress) * 12f)
    Box(
        Modifier.fillMaxWidth().padding(vertical = 12.dp).graphicsLayer {
            alpha = .26f + .74f * minOf(rise, fade)
            translationY = (1 - rise) * 10.dp.toPx()
        },
    ) {
        when (shot) {
            RecapShot.Opening -> RecapFilmOpening(recap.year, progress, steadyFrame, yearToDate)
            RecapShot.Closing ->
                RecapFilmClosing(recap, film.goals, hidden, yearToDate, if (steadyFrame) 0f else progress)
            else ->
                RecapFilmFinancialContent(hidden) {
                    when (shot) {
                        RecapShot.Contributions ->
                            RecapFilmContributions(recap, if (steadyFrame) 1f else progress, yearToDate)
                        RecapShot.TreasuryPurchases ->
                            recap.purchases?.let { RecapTreasuryPurchases(it, progress, steadyFrame) }
                        is RecapShot.ShareSpotlight -> RecapShareSpotlight(shot.company, progress, steadyFrame)
                        RecapShot.ShareSummary -> recap.purchases?.let { RecapShareSummary(it, progress, steadyFrame) }
                        is RecapShot.Goal -> RecapFilmGoal(shot, if (steadyFrame) 1f else progress)
                        RecapShot.UntrackedGoals -> RecapFilmHeading("No goal was recorded for this year.")
                        RecapShot.Opening,
                        RecapShot.Closing -> Unit
                    }
                }
        }
    }
}

@Composable
private fun RecapFilmFinancialContent(hidden: Boolean, content: @Composable () -> Unit) {
    if (hidden) AppText("Financial numbers hidden", style = MaterialTheme.typography.titleLarge)
    else
        CaptureRedactionRegion(
            Modifier.fillMaxWidth(),
            masked = { AppText("Financial numbers hidden", style = MaterialTheme.typography.titleLarge) },
        ) {
            CompositionLocalProvider(LocalCaptureBackdropRegistry provides null, content = content)
        }
}

@Composable
private fun RecapFilmOpening(year: Int, progress: Float, steadyFrame: Boolean, yearToDate: Boolean) {
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        RecapFilmSignature(if (steadyFrame) 0f else progress)
        Spacer(Modifier.height(34.dp))
        AppText(
            if (yearToDate) "Your year so far" else "Your year in Inzira",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        AppText(
            year.toString(),
            modifier = Modifier.fillMaxWidth(),
            style =
                MaterialTheme.typography.displayLarge.copy(lineHeight = TextUnit.Unspecified, letterSpacing = (-3).sp),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 32.sp, maxFontSize = 108.sp, stepSize = 1.sp),
        )
        val accent = MaterialTheme.colorScheme.primary
        Canvas(Modifier.width(58.dp).height(5.dp).clearAndSetSemantics {}) {
            val revealed = recapEase(.58f + progress * 2f)
            drawLine(
                accent,
                Offset(size.height / 2f, center.y),
                Offset((size.width - size.height / 2f) * revealed, center.y),
                size.height,
                StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun RecapFilmSignature(progress: Float) {
    val dark = MaterialTheme.colorScheme.background.luminance() < .5f
    Row(
        Modifier.clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(52.dp)) {
            val unit = size.width / 440f
            translate(0f, (size.height - 400f * unit) / 2f) {
                scale(unit, unit, pivot = Offset.Zero) {
                    // The dashboard mark follows the film playhead here, including when a viewer seeks or pauses.
                    drawRotatingInziraInitial(360f * progress, dark)
                    drawInziraMetalFrame(dark)
                }
            }
        }
        InziraWordmark(Modifier.height(36.dp), onDark = dark, sculpted = true)
    }
}

@Composable
private fun RecapFilmClosing(
    recap: InvestmentYearRecap,
    goals: List<RecapShot.Goal>,
    hidden: Boolean,
    yearToDate: Boolean,
    progress: Float,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        RecapFilmSignature(progress)
        AppText(
            (if (yearToDate) recap.year else recap.year + 1).toString(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        RecapFilmHeading(if (yearToDate) "Your year so far" else "Looking ahead")
        RecapFilmFinancialContent(hidden) {
            RecapFilmPanel(StructColors.Dashboard.worthGradient) {
                if (goals.isNotEmpty()) {
                    val reached = goals.count { it.confirmedReached }
                    val inProgress = goals.count { !it.progress.achieved }
                    val awaiting = goals.size - reached - inProgress
                    RecapFilmSummaryLine("Goals reached", reached.toString())
                    RecapFilmSummaryLine("Goals in progress", inProgress.toString())
                    if (awaiting > 0) RecapFilmSummaryLine("Goals awaiting confirmation", awaiting.toString())
                }
                RecapFilmAmountLine(if (yearToDate) "Invested so far" else "Invested during the year", recap.invested)
                if (recap.pending > 0.0) RecapFilmAmountLine("Pending purchases", recap.pending)
            }
        }
    }
}

@Composable
private fun RecapFilmContributions(recap: InvestmentYearRecap, progress: Float, yearToDate: Boolean) {
    val colors = MaterialTheme.colorScheme
    val totals = rememberCumulativeInvestments(recap.months)
    val reveal = recapEase(progress / .62f)
    val position = reveal * totals.lastIndex
    val previous = position.toInt()
    val visible =
        if (previous == totals.lastIndex) recap.invested
        else totals[previous] + (totals[previous + 1] - totals[previous]) * (position - previous)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        RecapFilmHeading("Your investment timeline")
        RecapFilmPanel(StructColors.Dashboard.worthGradient) {
            AppText(
                if (yearToDate) "Invested so far" else "Invested during the year",
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant,
            )
            FinancialText(
                money(visible),
                modifier =
                    Modifier.fillMaxWidth().clearAndSetSemantics { text = AnnotatedString(money(recap.invested)) },
                color = colors.onBackground,
                style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Medium,
            )
            if (recap.invested > 0.0) {
                RecapFilmCurve(recap.months, totals, position)
            } else {
                AppText("No purchases were recorded this year.", color = colors.onSurfaceVariant)
            }
            RecapFilmAmountLine("Confirmed purchases", recap.confirmed)
            if (recap.pending > 0.0) RecapFilmAmountLine("Pending purchases", recap.pending)
        }
    }
}

@Composable
internal fun RecapFilmPanel(gradient: ThemeGradient, content: @Composable ColumnScope.() -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < .5f
    Column(
        Modifier.fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.linearGradient(gradient.resolve(dark)))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun RecapFilmCurve(months: List<InvestmentRecapMonth>, totals: List<Double>, position: Float) {
    val line = MaterialTheme.colorScheme.primary
    val quiet = MaterialTheme.colorScheme.outlineVariant
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.fillMaxWidth().height(144.dp).clearAndSetSemantics {}) {
            val peak = totals.last().coerceAtLeast(1.0)
            val lastIndex = totals.lastIndex
            val frame = position.toInt()
            val inset = 4.dp.toPx()
            fun point(index: Int) =
                Offset(
                    inset + (size.width - 2 * inset).coerceAtLeast(0f) * index / lastIndex,
                    size.height - inset - (size.height - 2 * inset) * (totals[index] / peak).toFloat(),
                )
            val before = point(frame)
            val edge = if (frame == lastIndex) before else before + (point(frame + 1) - before) * (position - frame)
            fun tracing(): Path =
                Path().apply {
                    moveTo(point(0).x, point(0).y)
                    for (index in 1..frame) {
                        val entry = point(index)
                        lineTo(entry.x, entry.y)
                    }
                    lineTo(edge.x, edge.y)
                }
            val area =
                tracing().apply {
                    lineTo(edge.x, size.height)
                    lineTo(point(0).x, size.height)
                    close()
                }
            for (level in 1..3) {
                val y = inset + (size.height - 2 * inset) * level / 3
                drawLine(quiet.copy(alpha = .7f), Offset(inset, y), Offset(size.width - inset, y), 1.dp.toPx())
            }
            drawPath(area, Brush.verticalGradient(listOf(line.copy(alpha = 0.18f), Color.Transparent)))
            drawPath(tracing(), line, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(line, 4.dp.toPx(), edge)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            AppText(months.first().date.monthLabel(), style = MaterialTheme.typography.labelMedium)
            AppText(months.last().date.monthLabel(), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun rememberCumulativeInvestments(months: List<InvestmentRecapMonth>): List<Double> =
    remember(months) { months.runningFold(0.0) { total, month -> total + month.invested } }

@Composable
private fun RecapFilmGoal(goal: RecapShot.Goal, progress: Float) {
    val figures = goal.progress
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < .5f
    val accent = StructColors.Dashboard.paymentAccent.resolve(dark)
    val ratio = figures.invested / figures.target
    val reveal = recapEase(progress / .49f)
    val goalTitle =
        when {
            goal.confirmedReached && goal.yearly -> "Yearly goal reached"
            goal.confirmedReached -> "Monthly goal reached"
            figures.achieved -> "Goal reached, including pending"
            goal.yearly -> "Yearly goal progress"
            else -> "Monthly goal progress"
        }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppIcon(if (goal.confirmedReached) Icons.Outlined.CheckCircle else Icons.Outlined.Flag, null, tint = accent)
            AppText(
                if (goal.yearly) figures.month.year.toString() else figures.month.monthLabel(),
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        RecapFilmHeading(goalTitle)
        RecapFilmPanel(StructColors.Dashboard.paymentGradient) {
            Box(Modifier.fillMaxWidth()) {
                if (goal.confirmedReached) RecapFilmSparks(progress, Modifier.matchParentSize())
                FinancialText(
                    percent(ratio * reveal),
                    modifier = Modifier.fillMaxWidth().clearAndSetSemantics { text = AnnotatedString(percent(ratio)) },
                    color = colors.onSurface,
                    style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Medium,
                )
            }
            InvestmentGoalProgressBar(figures, reveal)
            RecapFilmAmountLine("Invested", figures.invested)
            RecapFilmAmountLine("Recorded target", figures.target.toDouble())
            if (figures.pending > 0.0) RecapFilmAmountLine("Pending purchases", figures.pending)
            if (figures.remaining > 0.0) {
                FinancialText("${money(figures.remaining)} remaining", color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RecapFilmSparks(progress: Float, modifier: Modifier) {
    val dark = MaterialTheme.colorScheme.background.luminance() < .5f
    val gold = StructColors.Dashboard.worthAccent.resolve(dark)
    Canvas(modifier.clearAndSetSemantics {}) {
        val time = progress * 4.8f
        val burst = recapEase((time - .42f) * 1.28f)
        val brightness = recapEase(burst * 2.5f) * (1f - recapEase((time - 1.05f) / .95f))
        val center = Offset(size.width * .83f, size.height * .48f)
        repeat(14) { index ->
            val angle = (index * 137.5) * PI / 180
            val distance = (30 + index % 5 * 6).dp.toPx() * burst
            val point = center + Offset((cos(angle) * distance).toFloat(), (sin(angle) * distance).toFloat())
            drawCircle(gold.copy(alpha = .85f * brightness), (1 + index % 3 * .55f).dp.toPx(), point)
        }
    }
}

private fun recapEase(value: Float): Float {
    val remaining = 1f - value.coerceIn(0f, 1f)
    return 1f - remaining * remaining * remaining
}

@Composable
internal fun RecapFilmHeading(title: String) {
    AppText(
        title,
        Modifier.semantics { heading() },
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable private fun RecapFilmAmountLine(label: String, amount: Double) = RecapFilmSummaryLine(label, money(amount))

@Composable
internal fun RecapFilmSummaryLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val style = MaterialTheme.typography.bodyMedium
        AppText(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = style)
        FinancialText(
            value,
            Modifier.weight(1f),
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            style = style,
        )
    }
}
