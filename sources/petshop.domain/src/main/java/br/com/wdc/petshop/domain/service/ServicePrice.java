package br.com.wdc.petshop.domain.service;

import br.com.wdc.petshop.domain.AnimalSize;

/** A service's price for a size: a child of the service, written with it. */
public class ServicePrice {

    private AnimalSize size;

    public AnimalSize size() {
        return size;
    }

    public ServicePrice withSize(AnimalSize size) {
        this.size = size;
        return this;
    }

    private Integer cents;

    public Integer cents() {
        return cents;
    }

    public ServicePrice withCents(Integer cents) {
        this.cents = cents;
        return this;
    }
}
