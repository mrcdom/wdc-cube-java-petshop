package br.com.wdc.petshop.domain.campaign;

import br.com.wdc.petshop.domain.customer.Customer;

/** A recipient of a campaign: a child of the campaign, written with it. */
public class CampaignRecipient {

    private Campaign campaign;

    public Campaign campaign() {
        return campaign;
    }

    public CampaignRecipient withCampaign(Campaign campaign) {
        this.campaign = campaign;
        return this;
    }

    /** Its place in the list, from 1. */
    private Integer position;

    public Integer position() {
        return position;
    }

    public CampaignRecipient withPosition(Integer position) {
        this.position = position;
        return this;
    }

    /** By key; no foreign key. */
    private Customer customer;

    public Customer customer() {
        return customer;
    }

    public CampaignRecipient withCustomer(Customer customer) {
        this.customer = customer;
        return this;
    }
}
