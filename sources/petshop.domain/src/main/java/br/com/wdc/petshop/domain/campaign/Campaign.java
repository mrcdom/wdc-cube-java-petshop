package br.com.wdc.petshop.domain.campaign;

import java.util.List;

import br.com.wdc.framework.commons.serialization.KeyedEntity;
import br.com.wdc.petshop.domain.customer.CustomerSituation;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.domain.unit.Unit;

/** A marketing campaign. */
public class Campaign implements KeyedEntity {

    private Long id;

    public Long id() {
        return id;
    }

    public Campaign withId(Long id) {
        this.id = id;
        return this;
    }

    /** Translated. */
    private String title;

    public String title() {
        return title;
    }

    public Campaign withTitle(String title) {
        this.title = title;
        return this;
    }

    /** Translated. */
    private String html;

    public String html() {
        return html;
    }

    public Campaign withHtml(String html) {
        this.html = html;
        return this;
    }

    /** By key; no foreign key: the demonstration's banners are drawn from the campaign. */
    private FileRecord banner;

    public FileRecord banner() {
        return banner;
    }

    public Campaign withBanner(FileRecord banner) {
        this.banner = banner;
        return this;
    }

    // :: The audience ({@link CampaignAudience}): who it goes to

    /** Of the customers with a pet of this species; {@code null}: of any. */
    private Species audienceSpecies;

    public Species audienceSpecies() {
        return audienceSpecies;
    }

    public Campaign withAudienceSpecies(Species audienceSpecies) {
        this.audienceSpecies = audienceSpecies;
        return this;
    }

    /** Of the customers of this unit; {@code null}: of any. */
    private Unit audienceUnit;

    public Unit audienceUnit() {
        return audienceUnit;
    }

    public Campaign withAudienceUnit(Unit audienceUnit) {
        this.audienceUnit = audienceUnit;
        return this;
    }

    /** Only of the customers who opted in to the e-mails. */
    private Boolean audienceMarketing;

    public Boolean audienceMarketing() {
        return audienceMarketing;
    }

    public Campaign withAudienceMarketing(Boolean audienceMarketing) {
        this.audienceMarketing = audienceMarketing;
        return this;
    }

    /** Of the customers in this situation on the day it is worked out; {@code null}: in any. */
    private CustomerSituation audienceSituation;

    public CustomerSituation audienceSituation() {
        return audienceSituation;
    }

    public Campaign withAudienceSituation(CustomerSituation audienceSituation) {
        this.audienceSituation = audienceSituation;
        return this;
    }

    /** Frozen when scheduled or sent, in order (owned: written with the campaign). */
    private List<CampaignRecipient> recipients;

    public List<CampaignRecipient> recipients() {
        return recipients;
    }

    public Campaign withRecipients(List<CampaignRecipient> recipients) {
        this.recipients = recipients;
        return this;
    }

    /** Derived, read-only: how many recipients, without reading them. */
    private Integer recipientCount;

    public Integer recipientCount() {
        return recipientCount;
    }

    public Campaign withRecipientCount(Integer recipientCount) {
        this.recipientCount = recipientCount;
        return this;
    }

    private CampaignStatus status;

    public CampaignStatus status() {
        return status;
    }

    public Campaign withStatus(CampaignStatus status) {
        this.status = status;
        return this;
    }

    @Override
    public Long key() {
        return id;
    }
}
