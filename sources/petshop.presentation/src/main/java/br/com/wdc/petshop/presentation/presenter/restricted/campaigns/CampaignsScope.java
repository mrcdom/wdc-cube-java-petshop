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
import br.com.wdc.petshop.i18n.Message;

/** The campaigns ({@link CampaignsPresenter}): the status filter and the cards. */
public class CampaignsScope extends Scope {

    public static final String CLASS_ID = "d10356bcb748";

    public final Prop<Boolean> loading = prop(false);

    public final ErrorProp<Message> error = errorProp();

    /** The status shown (from the address); {@code null}: every one. */
    public final Prop<String> status = prop();

    public final Prop<List<Row>> rows = prop(List.of());

    /** The user's units, for the audiences' words. */
    public final Prop<List<UnitName>> units = prop(List.of());

    /** A status; none (or empty): every one. */
    public final EventOf<String> onFilter = eventOf(1, FormParam.asString("p.status"));

    public final Event onNew = event(2);

    public final EventOf<Long> onOpen = eventOf(3, FormParam.asLong("p.campaignId"));

    public final Event onRetry = event(4);

    /** A campaign of the list */
    public static final class Row {

        public Long id;

        public String title;

        /** DRAFT, SCHEDULED or SENT */
        public String status;

        /** The view words it */
        public String audienceFilter;

        public Integer recipientCount;

        /** Its banner; null for none */
        public Download banner;

        public Row() {
        }

        public Row(Long id, String title, String status, String audienceFilter, Integer recipientCount,
                Download banner) {
            this.id = id;
            this.title = title;
            this.status = status;
            this.audienceFilter = audienceFilter;
            this.recipientCount = recipientCount;
            this.banner = banner;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Row that && Objects.equals(this.id, that.id) && Objects.equals(this.title,
                    that.title) && Objects.equals(this.status, that.status) && Objects.equals(this.audienceFilter,
                            that.audienceFilter) && Objects.equals(this.recipientCount,
                                    that.recipientCount) && Objects.equals(this.banner, that.banner);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.title, this.status, this.audienceFilter, this.recipientCount,
                    this.banner);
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
