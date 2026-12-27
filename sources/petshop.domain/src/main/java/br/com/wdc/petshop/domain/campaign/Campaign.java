package br.com.wdc.petshop.domain.campaign;

import java.util.List;

import br.com.wdc.framework.commons.serialization.KeyedEntity;
import br.com.wdc.petshop.domain.filerecord.FileRecord;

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

    /** The audience ({@link CampaignAudience}): {@code key=value;key=value}. */
    private String audienceFilter;

    public String audienceFilter() {
        return audienceFilter;
    }

    public Campaign withAudienceFilter(String audienceFilter) {
        this.audienceFilter = audienceFilter;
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
