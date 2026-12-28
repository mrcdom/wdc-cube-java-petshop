package br.com.wdc.petshop.presentation.presenter.restricted.campaigns.editor;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.Download;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignStatus;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSituation;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.CampaignsScope.UnitName;
import br.com.wdc.petshop.presentation.presenter.restricted.structs.SpeciesOption;

/**
 * A campaign's editor ({@link CampaignEditorPresenter}), in a dialog: the content (the title and the e-mail), the
 * audience (its filter, the total and a sample, who gets the test) and the preview.
 */
public class CampaignEditorScope extends Scope {

    public static final String CLASS_ID = "ddc6ff551d3c";

    /** The campaign; {@code null}: a new one. */
    public final Prop<Long> campaignId = prop();

    /** The tab on show. */
    public final Prop<CampaignEditorTab> tab = prop(CampaignEditorTab.CONTENT);

    public final Prop<Boolean> loading = prop(false);

    /** The title and the e-mail, as typed. */
    public final Prop<String> subject = prop("");

    public final Prop<String> html = prop("");

    /** DRAFT, SCHEDULED or SENT: a sent one is read only. */
    public final Prop<CampaignStatus> status = prop(CampaignStatus.DRAFT);

    public final Prop<Download> banner = prop();

    /** The audience: a species, a unit, a situation ({@code null}: any), and only who takes e-mail. */
    public final Prop<String> species = prop();

    /** The species the pet shop has, for the audience's. */
    public final Prop<List<SpeciesOption>> speciesOptions = prop(List.of());

    public final Prop<Long> unitId = prop();

    public final Prop<CustomerSituation> situation = prop();

    public final Prop<Boolean> marketing = prop(true);

    public final Prop<List<UnitName>> units = prop(List.of());

    /** The audience counted; {@code null}: not yet. */
    public final Prop<Integer> audienceTotal = prop();

    public final Prop<List<Recipient>> recipients = prop(List.of());

    public final Prop<Boolean> audienceLoading = prop(false);

    /** Who gets the test. */
    public final Prop<List<Long>> testIds = prop(List.of());

    public final Prop<Boolean> saving = prop(false);

    /** How the last save went, and whether it failed (kept: a failed navigation keeps it). */
    public final Prop<Message> message = keptProp(null);

    public final Prop<Boolean> messageIsError = keptProp(false);

    public final Event onClose = event(1);

    public final EventOf<CampaignEditorTab> onSelectTab = eventOf(2, FormParam.asEnum("p.tab", CampaignEditorTab.class));

    /** The title and the e-mail as typed: silent. */
    public final EventOf<String> onSyncSubject = eventOf(3, FormParam.asString("p.text"));

    public final EventOf<String> onSyncHtml = eventOf(4, FormParam.asString("p.html"));

    /** A species; empty: any. */
    public final EventOf<String> onSpecies = eventOf(5, FormParam.asString("p.species"));

    /** A unit; 0: any. */
    public final EventOf<Long> onUnit = eventOf(6, FormParam.asLong("p.unitId"));

    /** A situation; empty: any. */
    public final EventOf<CustomerSituation> onSituation = eventOf(7, FormParam.asEnum("p.situation", CustomerSituation.class));

    /** 1: only who takes e-mail; 0: every one. */
    public final EventOf<Integer> onMarketing = eventOf(8, FormParam.asInt("p.on"));

    public final Event onCalculate = event(9);

    /** A customer in, or out, of the test. */
    public final EventOf<Long> onToggleTest = eventOf(10, FormParam.asLong("p.customerId"));

    public final Event onSave = event(11);

    public final Event onSchedule = event(12);

    public final Event onDelete = event(13);

    public final Event onSendTest = event(14);

    /** A customer of the audience's sample */
    public static final class Recipient {

        public Long id;

        public String name;

        public String email;

        public String unitName;

        /** ACTIVE, INACTIVE or DEBTOR */
        public CustomerSituation situation;

        public Integer petCount;

        public Recipient() {
        }

        public Recipient(Long id, String name, String email, String unitName, CustomerSituation situation, Integer petCount) {
            this.id = id;
            this.name = name;
            this.email = email;
            this.unitName = unitName;
            this.situation = situation;
            this.petCount = petCount;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Recipient that && Objects.equals(this.id, that.id) && Objects.equals(this.name,
                    that.name) && Objects.equals(this.email, that.email) && Objects.equals(this.unitName,
                            that.unitName) && Objects.equals(this.situation,
                                    that.situation) && Objects.equals(this.petCount, that.petCount);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name, this.email, this.unitName, this.situation, this.petCount);
        }
    }
}
