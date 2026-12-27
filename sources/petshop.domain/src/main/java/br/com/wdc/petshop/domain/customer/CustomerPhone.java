package br.com.wdc.petshop.domain.customer;



/** A phone of a customer: a child of the customer, written with them. */
public class CustomerPhone {

    private Customer customer;

    public Customer customer() {
        return customer;
    }

    public CustomerPhone withCustomer(Customer customer) {
        this.customer = customer;
        return this;
    }

    /** Its place in the list, from 1. */
    private Integer position;

    public Integer position() {
        return position;
    }

    public CustomerPhone withPosition(Integer position) {
        this.position = position;
        return this;
    }

    /** Digits only. */
    private String phone;

    public String phone() {
        return phone;
    }

    public CustomerPhone withPhone(String phone) {
        this.phone = phone;
        return this;
    }
}
