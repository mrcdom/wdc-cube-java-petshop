package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.Test;

import br.com.wdc.petshop.presentation.IsoTimes;

/** The days, moments and times of the wire and the address, and a time as a person types it. */
public class IsoTimesTest {

    @Test
    public void aDay_isOnlyARealOne() {
        assertEquals(LocalDate.of(2026, 12, 29), IsoTimes.day(" 2026-12-29 "));
        assertNull("no month 13", IsoTimes.day("2026-13-45"));
        assertNull(IsoTimes.day("2026-02-30"));
        assertNull(IsoTimes.day(""));
        assertNull(IsoTimes.day(null));
    }

    @Test
    public void aMoment_withOrWithoutItsSeconds() {
        assertEquals(LocalDateTime.of(2026, 12, 29, 9, 30), IsoTimes.moment("2026-12-29T09:30"));
        assertEquals("the same moment", IsoTimes.moment("2026-12-29T09:30"), IsoTimes.moment("2026-12-29T09:30:00"));
        assertEquals(570, IsoTimes.minuteOf("2026-12-29T09:30:00"));
        assertNull(IsoTimes.moment("2026-12-29 09:30"));
    }

    @Test
    public void aTime_ofTheDay() {
        assertEquals(LocalTime.of(18, 0), IsoTimes.time("18:00"));
        assertEquals(1080, IsoTimes.minuteOf(IsoTimes.time("18:00")));
        assertNull(IsoTimes.time("25:00"));
    }

    @Test
    public void aTimeTyped_inTheWaysAPersonTypesIt() {
        for (var typed : new String[] { "09:30", "9:30", "0930", "930", " 09:30 " }) {
            assertEquals(typed, LocalTime.of(9, 30), IsoTimes.typedTime(typed));
        }
        for (var wrong : new String[] { "12345", "09:5", "24:00", "09:60", "9", "", "ab:cd" }) {
            assertNull(wrong, IsoTimes.typedTime(wrong));
        }
        assertNull(IsoTimes.typedTime(null));
    }
}
