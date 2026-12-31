package br.com.wdc.petshop.presentation.presenter.restricted.campaigns;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.Download;
import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignStatus;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSituation;
import br.com.wdc.petshop.i18n.Message;

/** The campaigns ({@link CampaignsPresenter}): the status filter, a page of cards and the pages. */
public class CampaignsScope extends Scope {

    public static final String CLASS_ID = "d10356bcb748";

    public final Prop<Boolean> loading = prop("loading", false);

    public final ErrorProp<Message> error = errorProp("error");

    /** The status shown (from the address); {@code null}: every one. */
    public final Prop<CampaignStatus> status = prop("status");

    /** The page, from 1 (from the address). */
    public final Prop<Integer> page = prop("page", 1);

    /** Cards per page. */
    public final Prop<Integer> pageSize = prop("pageSize", CampaignsPresenter.PAGE_SIZE);

    public final Prop<List<Row>> rows = prop("rows", List.of());

    /** How many campaigns the status has. */
    public final Prop<Integer> total = prop("total", 0);

    /** The user's units, for the audiences' words. */
    public final Prop<List<UnitName>> units = prop("units", List.of());

    /** A status; none (or empty): every one. */
    public final EventOf<CampaignStatus> onFilter = eventOf(1, FormParam.asEnum("p.status", CampaignStatus.class));

    public final Event onNew = event(2);

    public final EventOf<Long> onOpen = eventOf(3, FormParam.asLong("p.campaignId"));

    public final Event onRetry = event(4);

    /** Goes to a page, from 1. */
    public final EventOf<Integer> onPage = eventOf(5, FormParam.asInt("p.page"));

    /** A campaign of the list */
    public static final class Row {

        public Long id;

        public String title;

        /** DRAFT, SCHEDULED or SENT */
        public CampaignStatus status;

        /** Who it goes to; the view words it */
        public AudienceItem audience;

        public Integer recipientCount;

        /** Its banner; null for none */
        public Download banner;

        public Row() {
        }

        public Row(Long id, String title, CampaignStatus status, AudienceItem audience, Integer recipientCount,
                Download banner) {
            this.id = id;
            this.title = title;
            this.status = status;
            this.audience = audience;
            this.recipientCount = recipientCount;
            this.banner = banner;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Row that && Objects.equals(this.id, that.id) && Objects.equals(this.title,
                    that.title) && Objects.equals(this.status, that.status)
                    && Objects.equals(this.audience,
                            that.audience)
                    && Objects.equals(this.recipientCount,
                            that.recipientCount)
                    && Objects.equals(this.banner, that.banner);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.title, this.status, this.audience, this.recipientCount,
                    this.banner);
        }
    }

    /** Who a campaign goes to: each part narrows it; none set, every customer */
    public static final class AudienceItem {

        /** Of the customers with a pet of this species; null: of any */
        public String speciesId;

        /** The species' name, in the page's language; empty for any */
        public String speciesName;

        /** Of the customers of this unit; null: of any */
        public Long unitId;

        /** Only of the customers who opted in to the e-mails */
        public Boolean marketing;

        /** ACTIVE, INACTIVE or DEBTOR; null: in any */
        public CustomerSituation situation;

        public AudienceItem() {
        }

        public AudienceItem(String speciesId, String speciesName, Long unitId, Boolean marketing,
                CustomerSituation situation) {
            this.speciesId = speciesId;
            this.speciesName = speciesName;
            this.unitId = unitId;
            this.marketing = marketing;
            this.situation = situation;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof AudienceItem that && Objects.equals(this.speciesId, that.speciesId)
                    && Objects.equals(
                            this.speciesName, that.speciesName)
                    && Objects
                            .equals(this.unitId, that.unitId)
                    && Objects.equals(this.marketing, that.marketing) && Objects
                            .equals(this.situation, that.situation);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.speciesId, this.speciesName, this.unitId, this.marketing, this.situation);
        }
    }

    /** One of the user's units */
    public static final class UnitName {

        public Long id;

        public String name;

        public UnitName() {
        }

        public UnitName(Long id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof UnitName that && Objects.equals(this.id, that.id) && Objects.equals(this.name,
                    that.name);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name);
        }
    }
}
