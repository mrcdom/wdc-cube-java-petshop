package br.com.wdc.petshop.domain.customer;

import java.time.LocalDateTime;
import java.util.List;

import br.com.wdc.framework.commons.serialization.KeyedEntity;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.unit.Unit;

/** A customer: a pet's owner, registered at a unit. */
public class Customer implements KeyedEntity {

    private Long id;

    public Long id() {
        return id;
    }

    public Customer withId(Long id) {
        this.id = id;
        return this;
    }

    private String name;

    public String name() {
        return name;
    }

    public Customer withName(String name) {
        this.name = name;
        return this;
    }

    /** The CPF's eleven digits. */
    private String cpf;

    public String cpf() {
        return cpf;
    }

    public Customer withCpf(String cpf) {
        this.cpf = cpf;
        return this;
    }

    /** The phones, in order (owned: written with the customer). */
    private List<CustomerPhone> phones;

    public List<CustomerPhone> phones() {
        return phones;
    }

    public Customer withPhones(List<CustomerPhone> phones) {
        this.phones = phones;
        return this;
    }

    private String email;

    public String email() {
        return email;
    }

    public Customer withEmail(String email) {
        this.email = email;
        return this;
    }

    /** The CEP's eight digits. */
    private String cep;

    public String cep() {
        return cep;
    }

    public Customer withCep(String cep) {
        this.cep = cep;
        return this;
    }

    private String address;

    public String address() {
        return address;
    }

    public Customer withAddress(String address) {
        this.address = address;
        return this;
    }

    /** Who referred them: a customer, by key (no foreign key: the referrer may be deleted). */
    private Customer referredBy;

    public Customer referredBy() {
        return referredBy;
    }

    public Customer withReferredBy(Customer referredBy) {
        this.referredBy = referredBy;
        return this;
    }

    /** Whether they take the campaigns. */
    private Boolean marketing;

    public Boolean marketing() {
        return marketing;
    }

    public Customer withMarketing(Boolean marketing) {
        this.marketing = marketing;
        return this;
    }

    /** In cents: negative, the customer owes the store (a debtor). */
    private Integer balance;

    public Integer balance() {
        return balance;
    }

    public Customer withBalance(Integer balance) {
        this.balance = balance;
        return this;
    }

    /** When they were registered, the store's wall clock. */
    private LocalDateTime createdAt;

    public LocalDateTime createdAt() {
        return createdAt;
    }

    public Customer withCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
        return this;
    }

    /** The unit they were registered at. */
    private Unit unit;

    public Unit unit() {
        return unit;
    }

    public Customer withUnit(Unit unit) {
        this.unit = unit;
        return this;
    }

    /** Their pets. */
    private List<Pet> pets;

    public List<Pet> pets() {
        return pets;
    }

    public Customer withPets(List<Pet> pets) {
        this.pets = pets;
        return this;
    }

    /** Derived, read-only: how many pets. */
    private Integer petCount;

    public Integer petCount() {
        return petCount;
    }

    public Customer withPetCount(Integer petCount) {
        this.petCount = petCount;
        return this;
    }

    /** Derived, read-only: the situation on the ambient's day. */
    private CustomerSituation situation;

    public CustomerSituation situation() {
        return situation;
    }

    public Customer withSituation(CustomerSituation situation) {
        this.situation = situation;
        return this;
    }

    @Override
    public Long key() {
        return id;
    }
}
