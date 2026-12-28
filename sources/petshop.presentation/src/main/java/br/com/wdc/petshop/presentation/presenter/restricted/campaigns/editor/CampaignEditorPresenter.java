package br.com.wdc.petshop.presentation.presenter.restricted.campaigns.editor;

import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.campaign.CampaignAudience;
import br.com.wdc.petshop.api.campaign.CampaignAudience.AudienceFilter;
import br.com.wdc.petshop.api.campaign.CampaignCreate;
import br.com.wdc.petshop.api.campaign.CampaignDelete;
import br.com.wdc.petshop.api.campaign.CampaignGet;
import br.com.wdc.petshop.api.campaign.CampaignStructs;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignFields;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignRow;
import br.com.wdc.petshop.api.campaign.CampaignUpdate;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.CampaignsKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.CampaignsPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.CampaignsScope.UnitName;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.editor.CampaignEditorScope.Recipient;

/**
 * A campaign's editor, in a dialog over the list. The campaign and the tab go in the address; what is half typed does
 * not (a reload drops it, as an unsaved e-mail draft). A save tells the list; closing does not. A sent campaign is
 * read only; the test is simulated (the demo sends no e-mail).
 */
public class CampaignEditorPresenter extends AbstractCubePresenter<PetshopApplication, CampaignEditorScope> {

    /** The modal layer, from the level above on each trip: the release takes the dialog away. */
    private ScopeSlot modalSlot;

    private CampaignsPresenter screen;

    /** The campaign at hand (or on its way); "new" for a new one. */
    private String loadedFor;

    /** The banner of the campaign at hand: a save keeps it (the editor does not change it). */
    private Long bannerId;

    private final Delivery<CampaignRow> load = this.<CampaignRow>delivery(this::show, this::failed);

    public CampaignEditorPresenter(PetshopApplication app) {
        super(app, new CampaignEditorScope());
        var s = this.scope;
        s.onClose.bind(this::onClose);
        s.onSelectTab.bind(this::onSelectTab);
        s.onSyncSubject.bind(this::onSyncSubject);
        s.onSyncHtml.bind(this::onSyncHtml);
        s.onSpecies.bind(this::onSpecies);
        s.onUnit.bind(this::onUnit);
        s.onSituation.bind(this::onSituation);
        s.onMarketing.bind(this::onMarketing);
        s.onCalculate.bind(this::onCalculate);
        s.onToggleTest.bind(this::onToggleTest);
        s.onSave.bind(this::onSave);
        s.onSchedule.bind(this::onSchedule);
        s.onDelete.bind(this::onDelete);
        s.onSendTest.bind(this::onSendTest);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new CampaignEditorKeys(this.app, intent);
        this.screen = keys.screen();
        var s = this.scope;
        if (initialization) {
            var profile = this.app.getProfile();
            s.units.set(profile == null ? List.of()
                    : profile.units()
                            .stream()
                            .map(unit -> new UnitName(unit.id(), unit.name()))
                            .toList());
        }
        s.tab.set(keys.tab());
        s.campaignId.set(keys.campaign());
        var signature = keys.campaign() == null ? "new" : String.valueOf(keys.campaign());
        if (!signature.equals(this.loadedFor)) {
            this.loadedFor = signature;
            s.message.set(null);
            if (keys.campaign() == null) {
                showNew();
            } else {
                s.loading.set(true);
                var id = keys.campaign();
                this.load.start(() -> this.app.actions()
                        .run(new CampaignGet().withCampaignId(id))
                        .campaign());
            }
        }
        this.modalSlot = keys.modalSlot();
        this.modalSlot.setScope(s);
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new CampaignEditorKeys(this.app, intent).withCampaign(this.scope.campaignId.get())
                .withTab(this.scope.tab.get());
    }

    /** Only while the layer still shows this dialog: from one dialog to another, the next one holds it already. */
    @Override
    public void release() {
        if (this.modalSlot != null && this.app.getRootScope().modal.get() == this.scope) {
            this.modalSlot.setScope(null);
        }
        super.release();
    }

    private boolean readOnly() {
        return "SENT".equals(this.scope.status.get());
    }

    // :: Showing

    private void showNew() {
        var s = this.scope;
        s.subject.set("");
        s.html.set(Messages.campaignsEditorNewHtml()
                .in(br.com.wdc.petshop.i18n.PetshopMessages.language(this.app.clientLocale()
                        .language())));
        s.status.set("DRAFT");
        s.banner.set(null);
        this.bannerId = null;
        showAudience("marketing=1");
        s.loading.set(false);
    }

    private void show(CampaignRow campaign) {
        var s = this.scope;
        s.loading.set(false);
        s.subject.set(campaign.title());
        s.html.set(campaign.html());
        s.status.set(campaign.status());
        this.bannerId = campaign.banner() == null ? null
                : campaign.banner()
                        .id();
        s.banner.set(campaign.banner() == null ? null
                : this.app.pictures()
                        .file(campaign.banner()));
        showAudience(campaign.audienceFilter());
    }

    private void failed(Exception caught) {
        this.loadedFor = null;
        this.scope.loading.set(false);
        say(caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                : Messages.campaignsListLoadFailed(), true);
    }

    /** The filter's choices on the form; the count and the test go. */
    private void showAudience(String filter) {
        var s = this.scope;
        String species = null;
        Long unitId = null;
        String situation = null;
        var marketing = false;
        for (var part : (filter == null ? "" : filter).split(";")) {
            var pair = part.split("=", 2);
            if (pair.length < 2) {
                continue;
            }
            var value = pair[1].trim();
            switch (pair[0].trim()) {
            case "species" -> species = CampaignStructs.SPECIES.contains(value) ? value : null;
            case "unit" -> unitId = value.matches("\\d{1,6}") ? Long.valueOf(value) : null;
            case "situation" -> {
                var upper = value.toUpperCase(java.util.Locale.ROOT);
                situation = CampaignStructs.SITUATIONS.contains(upper) ? upper : null;
            }
            case "marketing" -> marketing = "1".equals(value);
            default -> {
            }
            }
        }
        s.species.set(species);
        s.unitId.set(unitId);
        s.situation.set(situation);
        s.marketing.set(marketing);
        s.audienceTotal.set(null);
        s.recipients.set(List.of());
        s.testIds.set(List.of());
    }

    /** The form's audience, in the actions' text. */
    private String audienceFilter() {
        var s = this.scope;
        var parts = new ArrayList<String>();
        if (s.species.get() != null) {
            parts.add("species=" + s.species.get());
        }
        if (s.unitId.get() != null) {
            parts.add("unit=" + s.unitId.get());
        }
        if (Boolean.TRUE.equals(s.marketing.get())) {
            parts.add("marketing=1");
        }
        if (s.situation.get() != null) {
            parts.add("situation=" + s.situation.get());
        }
        return String.join(";", parts);
    }

    private void say(Message message, boolean error) {
        this.scope.message.set(message);
        this.scope.messageIsError.set(error);
    }

    // :: Events

    private void onClose() {
        new CampaignsKeys(this.app).flipReplacing();
    }

    private void onSyncSubject(String text) {
        this.scope.subject.setSilently(text == null ? "" : text);
    }

    private void onSyncHtml(String html) {
        this.scope.html.setSilently(html == null ? "" : html);
    }

    private void onSpecies(String species) {
        this.scope.species.set(CampaignStructs.SPECIES.contains(species) ? species : null);
    }

    private void onUnit(Long unitId) {
        this.scope.unitId.set(this.scope.units.get()
                .stream()
                .anyMatch(unit -> unit.id.equals(unitId)) ? unitId : null);
    }

    private void onSituation(String situation) {
        this.scope.situation.set(situation != null && CampaignStructs.SITUATIONS.contains(
                situation) ? situation : null);
    }

    private void onMarketing(Integer on) {
        this.scope.marketing.set(on != null && on == 1);
    }

    private void onSave() {
        save("DRAFT");
    }

    private void onSchedule() {
        save("SCHEDULED");
    }

    /** The tab: no stop of its own for Back (written over the editor's entry). */
    private void onSelectTab(String tab) {
        if (tab != null && CampaignEditorKeys.TABS.contains(tab) && !tab.equals(this.scope.tab.get())) {
            this.scope.tab.set(tab);
            this.app.replaceHistoryEntry();
        }
    }

    private void onCalculate() {
        var s = this.scope;
        var id = s.campaignId.get();
        if (id == null) {
            return;
        }
        try {
            var preview = this.app.actions()
                    .run(new CampaignAudience().withCampaignId(id)
                            .withFilter(new AudienceFilter(audienceFilter())))
                    .preview();
            s.audienceTotal.set(preview.total());
            s.recipients.set(preview.sample()
                    .stream()
                    .map(row -> new Recipient(row.id(), row.name(), row.email(), row.unitName(), row.situation(), row
                            .petCount()))
                    .toList());
            s.testIds.set(List.of());
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            say(ApiErrorMessages.of(refused), true);
        }
    }

    private void onToggleTest(Long customerId) {
        var s = this.scope;
        if (customerId == null || s.recipients.get()
                .stream()
                .noneMatch(recipient -> recipient.id.equals(customerId))) {
            return;
        }
        var ids = new ArrayList<>(s.testIds.get());
        if (!ids.remove(customerId)) {
            ids.add(customerId);
        }
        s.testIds.set(List.copyOf(ids));
    }

    /** Saves; the title first, in its tab, when too short. A new campaign gets its id in the address, in place. */
    private void save(String status) {
        var s = this.scope;
        if (readOnly()) {
            return;
        }
        var subject = s.subject.get()
                .strip();
        if (subject.length() < 3) {
            say(Messages.campaignsEditorTitleTooShort(), true);
            s.tab.set("content");
            return;
        }
        var fields = new CampaignFields(subject, s.html.get(), audienceFilter(), status, this.bannerId);
        var id = s.campaignId.get();
        CampaignRow saved;
        try {
            saved = id == null ? this.app.actions()
                    .run(new CampaignCreate().withFields(fields))
                    .campaign()
                    : this.app.actions()
                            .run(new CampaignUpdate().withCampaignId(id)
                                    .withFields(fields))
                            .campaign();
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            say(ApiErrorMessages.of(refused), true);
            return;
        }
        this.loadedFor = String.valueOf(saved.id());
        s.campaignId.set(saved.id());
        show(saved);
        say("SCHEDULED".equals(status) ? Messages.campaignsEditorScheduled(saved.recipientCount())
                : Messages.campaignsEditorDraftSaved(), false);
        if (id == null) {
            this.app.replaceHistoryEntry();
        }
        if (this.screen != null) {
            this.screen.refresh();
        }
    }

    /** Deletes once confirmed; back to the list, in place of the campaign gone. */
    private void onDelete() {
        var s = this.scope;
        var id = s.campaignId.get();
        if (id == null || readOnly()) {
            return;
        }
        this.app.getDialogs()
                .confirm(this, Messages.campaignsEditorDeleteQuestion(s.subject.get()), Messages
                        .campaignsEditorConfirmDelete(), yes -> {
                            if (yes) {
                                delete(id);
                            }
                        });
    }

    private void delete(Long id) {
        try {
            this.app.actions()
                    .run(new CampaignDelete().withCampaignId(id));
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            say(ApiErrorMessages.of(refused), true);
            return;
        }
        if (this.screen != null) {
            this.screen.refresh();
        }
        new CampaignsKeys(this.app).flipReplacing();
    }

    /** Simulated: the demo sends no e-mail. */
    private void onSendTest() {
        var count = this.scope.testIds.get()
                .size();
        if (count == 0) {
            say(Messages.campaignsEditorPickTest(), true);
        } else {
            say(Messages.campaignsEditorTestSent(count), false);
        }
    }
}
