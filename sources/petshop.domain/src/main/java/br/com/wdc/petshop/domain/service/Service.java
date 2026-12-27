package br.com.wdc.petshop.domain.service;

import java.util.List;

import br.com.wdc.framework.commons.serialization.KeyedEntity;

/** A service of the schedule: a bath, a grooming, a consultation, ... */
public class Service implements KeyedEntity {

    private Long id;

    public Long id() {
        return id;
    }

    public Service withId(Long id) {
        this.id = id;
        return this;
    }

    private ServiceCategory category;

    public ServiceCategory category() {
        return category;
    }

    public Service withCategory(ServiceCategory category) {
        this.category = category;
        return this;
    }

    /** Translated. */
    private String name;

    public String name() {
        return name;
    }

    public Service withName(String name) {
        this.name = name;
        return this;
    }

    /** How long it takes. */
    private Integer minutes;

    public Integer minutes() {
        return minutes;
    }

    public Service withMinutes(Integer minutes) {
        this.minutes = minutes;
        return this;
    }

    /** The price for each size (owned: written with the service). */
    private List<ServicePrice> prices;

    public List<ServicePrice> prices() {
        return prices;
    }

    public Service withPrices(List<ServicePrice> prices) {
        this.prices = prices;
        return this;
    }

    /** Its color on the schedule, {@code #rrggbb}. */
    private String color;

    public String color() {
        return color;
    }

    public Service withColor(String color) {
        this.color = color;
        return this;
    }

    @Override
    public Long key() {
        return id;
    }
}
