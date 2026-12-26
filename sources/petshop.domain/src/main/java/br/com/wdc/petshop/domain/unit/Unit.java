package br.com.wdc.petshop.domain.unit;

import br.com.wdc.framework.commons.serialization.KeyedEntity;

/** A unit of the chain: a store with its address, its monthly sales goal and, later, its opening hours. */
public class Unit implements KeyedEntity {

    private Long id;

    public Long id() {
        return id;
    }

    public Unit withId(Long id) {
        this.id = id;
        return this;
    }

    private String name;

    public String name() {
        return name;
    }

    public Unit withName(String name) {
        this.name = name;
        return this;
    }

    private String city;

    public String city() {
        return city;
    }

    public Unit withCity(String city) {
        this.city = city;
        return this;
    }

    /** The state's two letters ({@code SP}). */
    private String state;

    public String state() {
        return state;
    }

    public Unit withState(String state) {
        this.state = state;
        return this;
    }

    private Double latitude;

    public Double latitude() {
        return latitude;
    }

    public Unit withLatitude(Double latitude) {
        this.latitude = latitude;
        return this;
    }

    private Double longitude;

    public Double longitude() {
        return longitude;
    }

    public Unit withLongitude(Double longitude) {
        this.longitude = longitude;
        return this;
    }

    /** The month's sales goal, in cents of BRL. */
    private Long monthlyGoal;

    public Long monthlyGoal() {
        return monthlyGoal;
    }

    public Unit withMonthlyGoal(Long monthlyGoal) {
        this.monthlyGoal = monthlyGoal;
        return this;
    }

    @Override
    public Long key() {
        return id;
    }
}
