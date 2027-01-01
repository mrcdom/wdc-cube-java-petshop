package br.com.wdc.petshop.presentation.presenter.restricted.campaigns;

import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.commons.util.PageCount;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.campaign.CampaignQuery;
import br.com.wdc.petshop.api.campaign.CampaignQuery.CampaignPage;
import br.com.wdc.petshop.api.campaign.CampaignStructs.Audience;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignStatus;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.CampaignsScope.AudienceItem;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.CampaignsScope.Row;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.CampaignsScope.UnitName;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.editor.CampaignEditorKeys;

/**
 * The campaigns: the list by status (in the address) and the door to the editor, a dialog over it. Whoever saves in the
 * editor tells the list; opening and closing the editor reads nothing again.
 */
public class CampaignsPresenter extends AbstractCubePresenter<PetshopApplication, CampaignsScope> {

    /** Cards per page. */
    public static final int PAGE_SIZE = 25;

    /** What a page is of: the status and the page, from 1. */
    private record Signature(CampaignStatus status, int page) {
    }

    /** A page read, with what it was asked for. */
    private record Loaded(Signature signature, CampaignPage page) {
    }

    /** What the page at hand (or on its way) is for; {@code null} before the first, or after one failed. */
    private final Prop<Signature> loadedFor = state("loadedFor");

    private final Delivery<Loaded> load = this.<Loaded>delivery(this::loaded, this::failed);

    public CampaignsPresenter(PetshopApplication app) {
        super(app, new CampaignsScope());
        var s = this.scope;
        s.onFilter.bind(this::onFilter);
        s.onNew.bind(this::onNew);
        s.onOpen.bind(this::onOpen);
        s.onRetry.bind(this::onRetry);
        s.onPage.bind(this::onPage);
    }

    private void onNew() {
        new CampaignEditorKeys(this.app).flip();
    }

    private void onRetry() {
        reload();
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new CampaignsKeys(this.app, intent);
        if (!keys.shell()
                .allowEntry(Section.CAMPAIGNS, intent)) {
            return false;
        }
        if (initialization) {
            var profile = this.app.getProfile();
            this.scope.units.set(profile == null ? List.of()
                    : profile.units()
                            .stream()
                            .map(unit -> new UnitName(unit.id(), unit.name()))
                            .toList());
        }
        this.scope.status.set(keys.status());
        this.scope.page.set(keys.page());
        keys.showInParent(this.scope);
        if (!deepest) {
            keys.withOwner(this);
        }
        if (!signature().equals(this.loadedFor.get())) {
            reload();
        }
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new CampaignsKeys(this.app, intent).withStatus(this.scope.status.get())
                .withPage(this.scope.page.get());
    }

    /** The editor saved or deleted: the list is read again. */
    public void refresh() {
        reload();
    }

    private void onFilter(CampaignStatus status) {
        if (status != this.scope.status.get()) {
            this.scope.status.set(status);
            this.scope.page.set(1);
            reload();
        }
    }

    private void onPage(Integer page) {
        var to = new PageCount(this.scope.total.get(), PAGE_SIZE).clamp(page == null ? 1 : page);
        if (to != this.scope.page.get()) {
            this.scope.page.set(to);
            reload();
        }
    }

    private void onOpen(Long campaignId) {
        if (campaignId != null) {
            new CampaignEditorKeys(this.app).withCampaign(campaignId)
                    .flip();
        }
    }

    private Signature signature() {
        return new Signature(this.scope.status.get(), this.scope.page.get());
    }

    private void reload() {
        var signature = signature();
        this.loadedFor.set(signature);
        this.scope.loading.set(true);
        this.load.start(() -> new Loaded(signature, this.app.actions()
                .run(new CampaignQuery()
                        .withStatus(signature.status())
                        .withPage(signature.page() - 1)
                        .withSize(PAGE_SIZE))
                .page()));
    }

    private void loaded(Loaded loaded) {
        var pictures = this.app.pictures();
        var s = this.scope;
        var page = loaded.page();
        s.loading.set(false);
        s.error.clear();
        s.total.set(page.totalItems());
        // past the last page the action answers the last: the list follows, and the address is set right in place
        var served = page.page() + 1;
        if (served != loaded.signature()
                .page() && page.totalItems() > 0) {
            this.app.replaceHistoryEntry();
            s.page.set(served);
            this.loadedFor.set(signature());
        }
        s.rows.set(page.items()
                .stream()
                .map(campaign -> new Row(campaign.id(), campaign.title(), campaign.status(), audienceOf(campaign
                        .audience()), campaign.recipientCount(), pictures.campaignBanner(campaign.id(),
                                campaign
                                        .bannerId(),
                                campaign.banner())))
                .toList());
    }

    private AudienceItem audienceOf(Audience audience) {
        if (audience == null) {
            return new AudienceItem();
        }
        var species = audience.speciesId() == null ? null : this.app.species(audience.speciesId());
        return new AudienceItem(audience.speciesId(), species == null ? "" : species.name(), audience.unitId(),
                audience.marketing(), audience.situation());
    }

    private void failed(Exception caught) {
        this.loadedFor.set(null);
        this.scope.loading.set(false);
        this.scope.error.set(1, caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                : Messages.campaignsListLoadFailed());
    }
}
