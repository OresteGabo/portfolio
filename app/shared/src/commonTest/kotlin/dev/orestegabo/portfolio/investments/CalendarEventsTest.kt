package dev.orestegabo.portfolio.investments

import kotlin.test.*
import kotlinx.datetime.LocalDate

class CalendarEventsTest {
    @Test
    fun sevenYearPublicCatalogTermsSupportBothPublishedReopeningsWithoutAnyPersonalHolding() {
        val original = JsonRecord().put("id", "2026-07-7y-new").put("tenorYears", 7).put("maturityDate", "2033-07-08")
        fun reopening(id: String) =
            JsonRecord()
                .put("id", id)
                .put("kind", "reopen")
                .put("reopensIssueId", "2026-07-7y-new")
                .put("tenorYears", 7)
                .put("maturityDate", "2033-07-08")
        val publicTerms =
            JsonRecord()
                .put("isin", "RWBO7Y000682")
                .put("issuer", "Government of Rwanda")
                .put("currency", "RWF")
                .put("tenorYears", 7)
                .put("maturityDate", "2033-07-08")
                .put("couponRate", .115)
        val calendar =
            mergeBondIssuances(
                listOf(original, reopening("2026-12-7y-reopen"), reopening("2027-06-7y-reopen")),
                emptyList(),
                listOf(publicTerms),
            )
        calendar.forEach { assertEquals(.115, calendarCouponRate(it, emptyList(), listOf(publicTerms))) }
    }

    @Test
    fun calendarCanUseExtractedSecurityTermsWithoutAVisiblePrivateDocument() {
        val issue =
            JsonRecord()
                .put("id", "reopen")
                .put("kind", "reopen")
                .put("tenorYears", 7)
                .put("maturityDate", "2033-07-08")
        val terms =
            JsonRecord()
                .put("isin", "RWTEST000001")
                .put("maturityDate", "2033-07-08")
                .put("couponRate", .115)
                .put("tenorYears", 7)
                .put("issuer", "Government of Rwanda")
                .put("currency", "RWF")
        val merged = mergeBondIssuances(listOf(issue), emptyList(), listOf(terms)).single()
        assertEquals(.115, calendarCouponRate(merged, emptyList(), listOf(terms)))
        assertFalse(merged.has("issuance"))
        assertFalse(merged.has("pricePercent"))
        assertEquals(
            "",
            mergeBondIssuances(
                    listOf(issue),
                    emptyList(),
                    listOf(terms, JsonRecord(terms.toString()).put("isin", "RWOTHER00001")),
                )
                .single()
                .text("isin"),
        )
    }

    @Test
    fun explicitReopeningUsesOriginalVerifiedSecurityWithoutInheritingAuctionPrice() {
        val original =
            JsonRecord().put("id", "original").put("settlementDate", "2026-07-17").put("maturityDate", "2033-07-08")
        val reopen =
            JsonRecord()
                .put("id", "reopen")
                .put("kind", "reopen")
                .put("reopensIssueId", "original")
                .put("settlementDate", "2026-12-18")
                .put("maturityDate", "2033-07-08")
        val document =
            JsonRecord()
                .put("id", "result")
                .put("category", "Bond issuance")
                .put(
                    "issuance",
                    JsonRecord()
                        .put("isin", "RWTEST001")
                        .put("tenorYears", 7)
                        .put("settlementDate", "2026-07-17")
                        .put("maturityDate", "2033-07-08")
                        .put("couponRate", .115)
                        .put("pricePercent", 101),
                )
        val merged = mergeBondIssuances(listOf(original, reopen), listOf(document)).last()
        assertEquals(.115, calendarCouponRate(merged, listOf(document)))
        assertEquals("2026-12-18", merged.text("settlementDate"))
        assertFalse(merged.has("pricePercent"))
        assertNull(calendarCouponRate(reopen, listOf(document))) // No broad title/tenor match.
    }

    @Test
    fun reopeningCouponRequiresVerifiedSecurityAndMaturityAndRejectsConflicts() {
        val issue = JsonRecord().put("isin", "RWTEST001/MN").put("maturityDate", "2033-07-01")
        fun doc(rate: Double, isin: String = "RWTEST001", maturity: String = "2033-07-01") =
            JsonRecord()
                .put("category", "Bond issuance")
                .put(
                    "issuance",
                    JsonRecord()
                        .put("isin", isin)
                        .put("maturityDate", maturity)
                        .put("couponRate", rate)
                        .put("yieldRate", .2),
                )
        assertNull(calendarCouponRate(issue, emptyList()))
        assertEquals(.115, calendarCouponRate(issue, listOf(doc(.115))))
        assertNull(calendarCouponRate(issue, listOf(doc(.115, "OTHER"))))
        assertNull(calendarCouponRate(issue, listOf(doc(.115, maturity = "2034-07-01"))))
        assertNull(calendarCouponRate(issue, listOf(doc(.115), doc(.12))))
    }

    @Test
    fun mondayFirstGridIncludesLeapDayAndYearBoundary() {
        val february = calendarMonthDays(LocalDate(2024, 2, 15))
        assertEquals(42, february.size)
        assertEquals(LocalDate(2024, 1, 29), february.first())
        assertTrue(LocalDate(2024, 2, 29) in february)
        assertEquals(29, february.count { it.month == kotlinx.datetime.Month.FEBRUARY })
        val january = calendarMonthDays(LocalDate(2027, 1, 1))
        assertEquals(LocalDate(2026, 12, 28), january.first())
        assertEquals(42, january.distinct().size)
    }

    @Test
    fun monthNavigationClampsEndOfMonthAndMovesAcrossYears() {
        assertEquals(LocalDate(2024, 2, 29), shiftCalendarMonth(LocalDate(2024, 1, 31), 1))
        assertEquals(LocalDate(2027, 1, 23), shiftCalendarMonth(LocalDate(2026, 12, 23), 1))
        assertEquals(LocalDate(2026, 12, 23), shiftCalendarMonth(LocalDate(2027, 1, 23), -1))
    }

    @Test
    fun issuanceMilestonesAndOpenWindowAppearOnTheirActualDates() {
        val issuance =
            JsonRecord()
                .put("id", "october")
                .put("title", "20-year bond")
                .put("announcementDate", "2026-10-01")
                .put("openBookDate", "2026-10-19")
                .put("closingBookDate", "2026-10-21")
                .put("settlementDate", "2026-10-23")
        val events = investmentCalendarEvents(listOf(issuance), PortfolioSnapshot())
        assertEquals(
            listOf("Announcement", "Book opens", "Book open", "Book closes", "Settlement"),
            events.map { it.label },
        )
        assertEquals(LocalDate(2026, 10, 20), events.single { it.label == "Book open" }.date)
        assertTrue(events.all { it.matches(CalendarFilter.ISSUANCES) })
        assertTrue(events.none { it.matches(CalendarFilter.PAYMENTS) })
    }

    @Test
    fun paymentsUseActivePurchasesAndIncludeFinalCouponAndPrincipalOnMaturity() {
        fun purchase(id: String, status: String) =
            JsonRecord()
                .put("id", id)
                .put("status", status)
                .put("bondName", "Test bond")
                .put("purchaseDate", "2026-01-01")
                .put("maturityDate", "2027-01-01")
                .put("faceValue", 100000)
                .put("couponRate", 0.1)
                .put("withholdingTaxRate", 0.05)
                .put("couponFrequency", 2)
                .put("currency", "RWF")
        val active = purchase("active", "active")
        val events =
            investmentCalendarEvents(
                emptyList(),
                PortfolioSnapshot(purchases = listOf(active, purchase("sold", "sold"))),
            )
        assertEquals(3, events.size)
        assertTrue(events.all { it.record === active && it.matches(CalendarFilter.PAYMENTS) })
        assertEquals(4750.0, events.first().amount)
        val maturity = events.filter { it.date == LocalDate(2027, 1, 1) }
        assertEquals(setOf(CalendarCategory.COUPON, CalendarCategory.MATURITY), maturity.map { it.category }.toSet())
        assertEquals(100000.0, maturity.single { it.category == CalendarCategory.MATURITY }.amount)
    }

    @Test
    fun invalidIssuanceDatesAreSkippedWithoutBreakingTheCalendar() {
        val events =
            investmentCalendarEvents(
                listOf(
                    JsonRecord().put("id", "bad").put("openBookDate", "bad").put("closingBookDate", "2026-10-21"),
                ),
                PortfolioSnapshot(),
            )
        assertEquals(1, events.size)
        assertEquals("Book closes", events.single().label)
    }

    @Test
    fun subscriptionRangesUseInclusiveRealDatesAndCrossMonthBoundaries() {
        fun row(id: String, start: String, end: String) =
            JsonRecord().put("id", id).put("openBookDate", start).put("closingBookDate", end)
        val ranges =
            calendarSubscriptionRanges(
                listOf(
                    row("cross", "2026-12-30", "2027-01-04"),
                    row("single", "2027-01-12", "2027-01-12"),
                    row("reversed", "2027-01-20", "2027-01-15"),
                    row("invalid", "bad", "2027-01-15"),
                ),
            )
        assertEquals(listOf("cross", "single"), ranges.map { it.id })
        assertTrue(LocalDate(2026, 12, 30) in ranges.first())
        assertTrue(LocalDate(2027, 1, 4) in ranges.first())
        assertFalse(LocalDate(2027, 1, 5) in ranges.first())
        assertEquals(listOf("cross"), subscriptionRangesInMonth(ranges, LocalDate(2026, 12, 1)).map { it.id })
        assertEquals(2, subscriptionRangesInMonth(ranges, LocalDate(2027, 1, 1)).size)
        assertTrue(subscriptionRangesInMonth(ranges, LocalDate(2027, 2, 1)).isEmpty())
    }

    @Test
    fun automaticRangeFocusChoosesCurrentThenUpcomingThenMostRecent() {
        val ranges =
            calendarSubscriptionRanges(
                listOf(
                    JsonRecord()
                        .put("id", "early")
                        .put("openBookDate", "2026-10-05")
                        .put("closingBookDate", "2026-10-07"),
                    JsonRecord()
                        .put("id", "late")
                        .put("openBookDate", "2026-10-19")
                        .put("closingBookDate", "2026-10-21"),
                ),
            )
        assertEquals("early", preferredSubscriptionRange(ranges, LocalDate(2026, 10, 1))?.id)
        assertEquals("early", preferredSubscriptionRange(ranges, LocalDate(2026, 10, 6))?.id)
        assertEquals("late", preferredSubscriptionRange(ranges, LocalDate(2026, 10, 10))?.id)
        assertEquals("late", preferredSubscriptionRange(ranges, LocalDate(2026, 10, 23))?.id)
        assertNull(preferredSubscriptionRange(emptyList(), LocalDate(2026, 10, 23)))
    }

    @Test
    fun monthlyAgendaIncludesAllDatesWithoutRepeatingEveryOpenBookDay() {
        val issuance =
            JsonRecord()
                .put("id", "october")
                .put("title", "20-year bond")
                .put("announcementDate", "2026-10-01")
                .put("openBookDate", "2026-10-19")
                .put("closingBookDate", "2026-10-21")
                .put("settlementDate", "2026-10-23")
        val events = investmentCalendarEvents(listOf(issuance), PortfolioSnapshot())
        val agenda = calendarMonthEvents(events, LocalDate(2026, 10, 24))
        assertEquals(listOf("Announcement", "Book opens", "Book closes", "Settlement"), agenda.map { it.label })
        assertEquals(agenda, calendarMonthEvents(events, LocalDate(2026, 10, 1)))
        assertTrue(calendarMonthEvents(events, LocalDate(2026, 11, 1)).isEmpty())
        assertEquals(listOf(1, 19, 21, 23), agenda.map { it.date.day })
    }

    @Test
    fun subscriptionStatusUsesTodayRatherThanTheSelectedCalendarDate() {
        val range =
            calendarSubscriptionRanges(
                    listOf(
                        JsonRecord().put("openBookDate", "2026-10-19").put("closingBookDate", "2026-10-21"),
                    ),
                )
                .single()
        assertEquals(SubscriptionStatus.UPCOMING, range.statusOn(LocalDate(2026, 10, 18)))
        assertEquals(SubscriptionStatus.OPEN, range.statusOn(LocalDate(2026, 10, 19)))
        assertEquals(SubscriptionStatus.OPEN, range.statusOn(LocalDate(2026, 10, 20)))
        assertEquals(SubscriptionStatus.CLOSING_TODAY, range.statusOn(LocalDate(2026, 10, 21)))
        assertEquals(SubscriptionStatus.CLOSED, range.statusOn(LocalDate(2026, 10, 22)))
    }

    @Test
    fun singleDayAndCrossYearWindowsKeepTheirClosingDayStatus() {
        fun range(start: String, end: String) =
            calendarSubscriptionRanges(
                    listOf(
                        JsonRecord().put("openBookDate", start).put("closingBookDate", end),
                    ),
                )
                .single()
        assertEquals(
            SubscriptionStatus.CLOSING_TODAY,
            range("2026-10-21", "2026-10-21").statusOn(LocalDate(2026, 10, 21)),
        )
        val crossYear = range("2026-12-30", "2027-01-04")
        assertEquals(SubscriptionStatus.OPEN, crossYear.statusOn(LocalDate(2027, 1, 1)))
        assertEquals(SubscriptionStatus.CLOSING_TODAY, crossYear.statusOn(LocalDate(2027, 1, 4)))
        assertEquals(SubscriptionStatus.CLOSED, crossYear.statusOn(LocalDate(2027, 1, 5)))
    }

    @Test
    fun subscriptionDayChangesAtMidnightInRwanda() {
        assertEquals(LocalDate(2026, 10, 20), bondSubscriptionDate(kotlin.time.Instant.parse("2026-10-20T21:59:59Z")))
        assertEquals(LocalDate(2026, 10, 21), bondSubscriptionDate(kotlin.time.Instant.parse("2026-10-20T22:00:00Z")))
    }
}
