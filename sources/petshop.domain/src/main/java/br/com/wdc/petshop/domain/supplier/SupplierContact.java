package br.com.wdc.petshop.domain.supplier;



/** A contact of a supplier: a child of the supplier, written with it. */
public class SupplierContact {

    private Supplier supplier;

    public Supplier supplier() {
        return supplier;
    }

    public SupplierContact withSupplier(Supplier supplier) {
        this.supplier = supplier;
        return this;
    }

    /** Its place in the list, from 1. */
    private Integer position;

    public Integer position() {
        return position;
    }

    public SupplierContact withPosition(Integer position) {
        this.position = position;
        return this;
    }

    private String name;

    public String name() {
        return name;
    }

    public SupplierContact withName(String name) {
        this.name = name;
        return this;
    }

    /** Digits only; empty when none. */
    private String phone;

    public String phone() {
        return phone;
    }

    public SupplierContact withPhone(String phone) {
        this.phone = phone;
        return this;
    }

    /** Empty when none. */
    private String email;

    public String email() {
        return email;
    }

    public SupplierContact withEmail(String email) {
        this.email = email;
        return this;
    }
}
