package br.com.wdc.petshop.presentation.presenter.restricted.campaigns;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.petshop.api.campaign.CampaignQuery;
import br.com.wdc.petshop.api.campaign.CampaignStructs.Audience;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignStatus;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignSummary;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.CampaignsScope.AudienceItem;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.CampaignsScope.Row;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.CampaignsScope.UnitName;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.editor.CampaignEditorKeys;

/**
 * The campaigns: the list by status (in the address) and the door to the editor, a dialog over it. Whoever saves in
 * the editor tells the list; opening and closing the editor reads nothing again.
 */
public class CampaignsPresenter extends AbstractCubePresenter<PetshopApplication, CampaignsScope> {

    /** What the list at hand (or on its way) is for: the status. */
    private CampaignStatus loadedFor;

    private boolean loaded;

    private final Delivery<List<CampaignSummary>> load = this.<List<CampaignSummary>>delivery(this::loaded,
            this::failed);

    public CampaignsPresenter(PetshopApplication app) {
        super(app, new CampaignsScope());
        var s = this.scope;
        s.onFilter.bind(this::onFilter);
        s.onNew.bind(this::onNew);
        s.onOpen.bind(this::onOpen);
        s.onRetry.bind(this::onRetry);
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
        keys.showInParent(this.scope);
        if (!deepest) {
            keys.withOwner(this);
        }
        if (!this.loaded || !Objects.equals(keys.status(), this.loadedFor)) {
            reload();
        }
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new CampaignsKeys(this.app, intent).withStatus(this.scope.status.get());
    }

    /** The editor saved or deleted: the list is read again. */
    public void refresh() {
        reload();
    }

    private void onFilter(CampaignStatus status) {
        if (status != this.scope.status.get()) {
            this.scope.status.set(status);
            reload();
        }
    }

    private void onOpen(Long campaignId) {
        if (campaignId != null) {
            new CampaignEditorKeys(this.app).withCampaign(campaignId)
                    .flip();
        }
    }

    private void reload() {
        var status = this.scope.status.get();
        this.loadedFor = status;
        this.loaded = true;
        this.scope.loading.set(true);
        this.load.start(() -> this.app.actions()
                .run(new CampaignQuery().withStatus(status))
                .campaigns());
    }

    private void loaded(List<CampaignSummary> campaigns) {
        var pictures = this.app.pictures();
        this.scope.loading.set(false);
        this.scope.error.clear();
        this.scope.rows.set(campaigns.stream()
                .map(campaign -> new Row(campaign.id(), campaign.title(), campaign.status(), audienceOf(campaign
                        .audience()), campaign.recipientCount(), campaign.banner() == null ? null
                                : pictures.file(campaign.banner())))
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
        this.loaded = false;
        this.scope.loading.set(false);
        this.scope.error.set(1, caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                : Messages.campaignsListLoadFailed());
    }
}
