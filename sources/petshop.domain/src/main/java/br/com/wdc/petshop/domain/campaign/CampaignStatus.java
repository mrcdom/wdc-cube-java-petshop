package br.com.wdc.petshop.domain.campaign;

/** A campaign's status: its recipients are frozen once it is scheduled. */
public enum CampaignStatus {
    DRAFT,
    SCHEDULED,
    SENT
}
