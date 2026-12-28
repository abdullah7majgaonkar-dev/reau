package com.reau.app.settings

import com.reau.app.data.FuelCostTracker
import com.reau.app.data.RideHistory
import com.reau.app.navigation.SharedPlaceParser
import com.reau.app.phone.HeadsetBatteryReader
import com.reau.app.safety.CrashDetector
import com.reau.app.service.QuietRidingController
import com.reau.app.ui.SettingsSearch
import com.reau.app.video.DashVisualStyle
import com.reau.app.video.TelemetryOverlayRenderer
import com.reau.app.weather.RainSoonChecker
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TierFeaturesTest {
    @Test
    fun `rider profile papers encode decode and evaluate expiry states`() {
        val today = LocalDate.of(2026, 12, 28)
        assertEquals(RiderProfile.DueState.EXPIRED, RiderProfile.dueState("2026-12-01", today))
        assertEquals(RiderProfile.DueState.DUE_SOON, RiderProfile.dueState("2027-01-10", today))
        assertEquals(RiderProfile.DueState.OK, RiderProfile.dueState("2027-06-01", today))
        assertEquals(RiderProfile.DueState.NONE, RiderProfile.dueState("", today))

        val papers = listOf(
            RiderProfile.Paper(RiderProfile.PaperKind.INSURANCE, "POL-123", "2027-06-01"),
            RiderProfile.Paper(RiderProfile.PaperKind.PUC, "PUC-9", "2027-01-05"),
        )
        val decoded = RiderProfile.decodePapers(RiderProfile.encodePapers(papers))
        assertEquals("POL-123", decoded.first { it.kind == RiderProfile.PaperKind.INSURANCE }.reference)
        assertEquals("2027-01-05", decoded.first { it.kind == RiderProfile.PaperKind.PUC }.expiryIso)
    }

    @Test
    fun `fuel cost tracker computes km per liter monthly cost and csv`() {
        val entries = listOf(
            FuelCostTracker.Entry("1", "2026-12-01", 1000.0, 10.0, 1000.0, "Full"),
            FuelCostTracker.Entry("2", "2026-12-15", 1300.0, 10.0, 1050.0, "Highway"),
        )
        val summary = FuelCostTracker.summarize(entries, "2026-12")
        assertEquals(300.0, summary.totalDistanceKm, 0.01)
        assertEquals(30.0, summary.avgKmPerLiter ?: 0.0, 0.01)
        assertEquals(2050.0, summary.monthCost, 0.01)
        val roundTrip = FuelCostTracker.decode(FuelCostTracker.encode(entries))
        assertEquals(2, roundTrip.size)
        assertTrue(FuelCostTracker.toCsv(entries).contains("2026-12-15,1300.0,10.00,1050.00,Highway"))
    }

    @Test
    fun `quiet riding saves and restores previous interruption filter`() {
        val q = QuietRidingController()
        assertNull(q.onBikeStreaming(enabled = false, policyGranted = true, currentFilter = 1))
        assertNull(q.onBikeStreaming(enabled = true, policyGranted = false, currentFilter = 1))
        assertEquals(QuietRidingController.FILTER_PRIORITY, q.onBikeStreaming(enabled = true, policyGranted = true, currentFilter = 1))
        assertEquals(1, q.onBikeStopped())
        assertNull(q.onBikeStopped())
    }

    @Test
    fun `headset battery summary flags low battery`() {
        val low = HeadsetBatteryReader.formatSummary(listOf(HeadsetBatteryReader.Reading("Intercom", 15)))
        assertTrue(low != null && "15 percent" in low && "low" in low)
        assertTrue(HeadsetBatteryReader.isLow(15))
        assertFalse(HeadsetBatteryReader.isLow(80))
    }

    @Test
    fun `dash visual style computes positions and falls back cleanly`() {
        assertEquals(DashVisualStyle.ClockSpot.BOTTOM_CENTER, DashVisualStyle.ClockSpot.fromStorage("INVALID"))
        assertEquals(DashVisualStyle.AccentLook.AMBER, DashVisualStyle.AccentLook.fromStorage(null))
        assertNull(DashVisualStyle.position(DashVisualStyle.ClockSpot.HIDDEN, 120, 32))
        assertNotNull(DashVisualStyle.position(DashVisualStyle.ClockSpot.TOP_CENTER, 120, 32))
    }

    @Test
    fun `crash detector requires impact spike plus stillness and supports cancel`() {
        val d = CrashDetector(impactThresholdG = 4.0, stillnessWindowMs = 10_000L, countdownSec = 20)
        assertEquals(CrashDetector.State.IDLE, d.onSample(0L, 0.0, 9.8, 0.0, 40.0))
        // Impact spike at t=1000
        assertEquals(CrashDetector.State.CHECKING_STILLNESS, d.onSample(1_000L, 45.0, 0.0, 0.0, 0.0))
        // Still after 5s -> still checking
        assertEquals(CrashDetector.State.CHECKING_STILLNESS, d.onSample(6_000L, 0.0, 9.8, 0.0, 0.0))
        // Still after 10s -> countdown begins
        assertEquals(CrashDetector.State.COUNTDOWN, d.onSample(11_000L, 0.0, 9.8, 0.0, 0.0))
        assertEquals(20, d.remainingSec)
        assertEquals(CrashDetector.State.ALERT_READY, d.onSample(31_000L, 0.0, 9.8, 0.0, 0.0))
        d.cancel()
        assertEquals(CrashDetector.State.CANCELLED, d.state)
    }

    @Test
    fun `ride history encodes and decodes cleanly`() {
        val rides = listOf(RideHistory.Ride("r1", "Morning Loop", "2026-12-28", 85.5, 95, 54.0, 98.0, 620, "loop.gpx"))
        val decoded = RideHistory.decode(RideHistory.encode(rides))
        assertEquals(rides, decoded)
    }

    @Test
    fun `rain soon checker classifies dry light heavy and now`() {
        assertEquals(RainSoonChecker.Level.DRY, RainSoonChecker.evaluate(emptyList()).level)
        assertEquals(
            RainSoonChecker.Level.RAINING_NOW,
            RainSoonChecker.evaluate(listOf(RainSoonChecker.HourSlot(10, 80, 1.2))).level,
        )
        assertEquals(
            RainSoonChecker.Level.HEAVY_SOON,
            RainSoonChecker.evaluate(listOf(RainSoonChecker.HourSlot(60, 90, 4.0))).level,
        )
    }

    @Test
    fun `telemetry overlay summary and shared place parser work`() {
        val sample = TelemetryOverlayRenderer.HudSample(speedKmh = 68, altitudeM = 1240, headingDeg = 270)
        assertEquals("RALLY | 68 km/h | 1240 m | 270°", TelemetryOverlayRenderer.hudSummaryLine(sample, TelemetryOverlayRenderer.Style.RALLY))

        val geo = SharedPlaceParser.parse("geo:18.52,73.85?q=Pune+Camp", "1", "2026-12-28")
        assertNotNull(geo)
        assertEquals("Pune Camp", geo?.label)
        val link = SharedPlaceParser.parse("Cafe Ride https://maps.app.goo.gl/abc123", "2", "2026-12-28")
        assertEquals("https://maps.app.goo.gl/abc123", link?.targetUri)
        assertEquals(listOf(geo!!, link!!), SharedPlaceParser.decode(SharedPlaceParser.encode(listOf(geo, link))))
    }

    @Test
    fun `settings search matches relevant targets`() {
        assertTrue(SettingsSearch.Target.CRASH_DETECTION in SettingsSearch.search("sos"))
        assertTrue(SettingsSearch.Target.RIDER_PROFILE in SettingsSearch.search("insurance"))
        assertTrue(SettingsSearch.Target.FUEL_COST in SettingsSearch.search("mileage"))
        assertTrue(SettingsSearch.search("").isEmpty())
    }
}
