package br.com.wdc.petshop.domain.unit;

import java.time.LocalTime;

/** The hours a unit is open on a weekday: a child of the unit, written with it. A closed weekday has none. */
public class UnitHours {

    /** 0 is Sunday. */
    private Integer weekday;

    public Integer weekday() {
        return weekday;
    }

    public UnitHours withWeekday(Integer weekday) {
        this.weekday = weekday;
        return this;
    }

    private LocalTime opensAt;

    public LocalTime opensAt() {
        return opensAt;
    }

    public UnitHours withOpensAt(LocalTime opensAt) {
        this.opensAt = opensAt;
        return this;
    }

    private LocalTime closesAt;

    public LocalTime closesAt() {
        return closesAt;
    }

    public UnitHours withClosesAt(LocalTime closesAt) {
        this.closesAt = closesAt;
        return this;
    }
}
