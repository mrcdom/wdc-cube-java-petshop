package br.com.wdc.petshop.domain.unit;

import java.time.LocalDate;

/** A day a unit is closed: a child of the unit, written with it. */
public class UnitHoliday {

    private LocalDate day;

    public LocalDate day() {
        return day;
    }

    public UnitHoliday withDay(LocalDate day) {
        this.day = day;
        return this;
    }
}
