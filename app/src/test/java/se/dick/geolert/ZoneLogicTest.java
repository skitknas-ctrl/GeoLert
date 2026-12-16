package se.dick.geolert;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ZoneLogicTest {

    private static final long CEILING = 15 * 60_000L;

    @Test
    public void restsAtTheCeilingWhenStillHoweverCloseTheZoneIs() {
        assertEquals(CEILING, ZoneLogic.nextIntervalMs(CEILING, 0, false, 0, true));
        assertEquals(CEILING, ZoneLogic.nextIntervalMs(CEILING, 300, false, -1, true));
        assertEquals(CEILING, ZoneLogic.nextIntervalMs(CEILING, 5_000, false, 0, true));
        assertEquals(CEILING, ZoneLogic.nextIntervalMs(CEILING, Double.MAX_VALUE, false, 0, true));
    }

    @Test
    public void withoutMotionSensorAStillPhoneIsWatchedAsBefore() {
        // 5 km at 35 m/s
        assertEquals(142_857, ZoneLogic.nextIntervalMs(CEILING, 5_000, false, 0, false));
        assertEquals(ZoneLogic.NEAR_FLOOR_MS, ZoneLogic.nextIntervalMs(CEILING, 100, false, 0, false));
        assertEquals(CEILING, ZoneLogic.nextIntervalMs(CEILING, Double.MAX_VALUE, false, 0, false));
    }

    @Test
    public void movingNeverWaitsLongerThanThirtySeconds() {
        assertEquals(30_000, ZoneLogic.nextIntervalMs(CEILING, 50_000, true, 1.4, true));
        assertEquals(30_000, ZoneLogic.nextIntervalMs(CEILING, Double.MAX_VALUE, true, -1, true));
        assertEquals(30_000, ZoneLogic.nextIntervalMs(60_000, 50_000, true, 30, true));
    }

    @Test
    public void tenSecondsNearAZoneOnlyAtSpeed() {
        // In a vehicle 300 m from the edge: as often as allowed
        assertEquals(10_000, ZoneLogic.nextIntervalMs(CEILING, 300, true, 14, true));
        assertEquals(10_000, ZoneLogic.nextIntervalMs(CEILING, 300, true, -1, true));
        // Walking 300 m from the edge: 300 m at the assumed 10 m/s
        assertEquals(30_000, ZoneLogic.nextIntervalMs(CEILING, 300, true, 1.4, true));
        assertEquals(15_000, ZoneLogic.nextIntervalMs(CEILING, 150, true, 1.4, true));
        // At the edge: the floor
        assertEquals(10_000, ZoneLogic.nextIntervalMs(CEILING, 0, true, 1.4, true));
        assertEquals(10_000, ZoneLogic.nextIntervalMs(CEILING, -40, true, 1.4, true));
    }

    @Test
    public void neverLongerThanTheCeiling() {
        assertEquals(60_000, ZoneLogic.nextIntervalMs(60_000, 50_000, false, 0, false));
        assertEquals(60_000, ZoneLogic.nextIntervalMs(60_000, 50_000, false, 0, true));
    }

    @Test
    public void assumedSpeed() {
        assertEquals(35, ZoneLogic.assumedSpeedMps(-1), 1e-9);
        assertEquals(35, ZoneLogic.assumedSpeedMps(Double.NaN), 1e-9);
        assertEquals(10, ZoneLogic.assumedSpeedMps(0), 1e-9);
        assertEquals(10, ZoneLogic.assumedSpeedMps(1.4), 1e-9);
        assertEquals(24, ZoneLogic.assumedSpeedMps(6), 1e-9);
        assertEquals(35, ZoneLogic.assumedSpeedMps(14), 1e-9);
    }

    @Test
    public void arriveFiresOnceAndRearmsBeyondTheHysteresis() {
        ZoneLogic.Step s = ZoneLogic.evaluate(Alarm.STATE_UNKNOWN, true, 50, 100);
        assertEquals(Alarm.STATE_INSIDE, s.newState);
        assertFalse(s.fire);
        s = ZoneLogic.evaluate(Alarm.STATE_INSIDE, true, 120, 100);
        assertEquals(Alarm.STATE_INSIDE, s.newState);
        s = ZoneLogic.evaluate(Alarm.STATE_INSIDE, true, 131, 100);
        assertEquals(Alarm.STATE_OUTSIDE, s.newState);
        assertFalse(s.fire);
        s = ZoneLogic.evaluate(Alarm.STATE_OUTSIDE, true, 100, 100);
        assertEquals(Alarm.STATE_INSIDE, s.newState);
        assertTrue(s.fire);
    }

    @Test
    public void leaveFiresWhenGoingOut() {
        ZoneLogic.Step s = ZoneLogic.evaluate(Alarm.STATE_INSIDE, false, 101, 100);
        assertEquals(Alarm.STATE_OUTSIDE, s.newState);
        assertTrue(s.fire);
        s = ZoneLogic.evaluate(Alarm.STATE_OUTSIDE, false, 80, 100);
        assertEquals(Alarm.STATE_OUTSIDE, s.newState);
        s = ZoneLogic.evaluate(Alarm.STATE_OUTSIDE, false, 69, 100);
        assertEquals(Alarm.STATE_INSIDE, s.newState);
        assertFalse(s.fire);
    }
}
