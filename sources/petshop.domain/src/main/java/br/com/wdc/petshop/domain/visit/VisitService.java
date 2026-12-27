package br.com.wdc.petshop.domain.visit;

import br.com.wdc.petshop.domain.service.Service;

/** A service of a visit: a child of the visit, written with it. */
public class VisitService {

    private Visit visit;

    public Visit visit() {
        return visit;
    }

    public VisitService withVisit(Visit visit) {
        this.visit = visit;
        return this;
    }

    /** Its place in the list, from 1. */
    private Integer position;

    public Integer position() {
        return position;
    }

    public VisitService withPosition(Integer position) {
        this.position = position;
        return this;
    }

    /** By key. */
    private Service service;

    public Service service() {
        return service;
    }

    public VisitService withService(Service service) {
        this.service = service;
        return this;
    }
}
