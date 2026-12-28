package br.com.wdc.petshop.presentation.presenter.restricted.campaigns.editor;

import java.util.List;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.CampaignsKeys;

/** A campaign's editor, in a dialog over the list: the campaign (none: a new one) and the tab. */
public class CampaignEditorKeys extends CampaignsKeys {

    public static final String PREFIX = "ed";

    public static final CubePlace PLACE = CampaignsKeys.PLACE.child("campaigns-editor", CampaignEditorPresenter::new);

    /** The tabs; the first, the default, stays out of the address. */
    public static final List<String> TABS = List.of("content", "audience", "preview");

    private static final class P {
        static final String CAMPAIGN = PREFIX + "-campaign";
        static final String TAB = PREFIX + "-tab";
    }

    public CampaignEditorKeys(PetshopApplication app) {
        this(app, null);
    }

    public CampaignEditorKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    /** A positive campaign id; {@code null}: a new one. */
    public Long campaign() {
        var id = intent().getParameterAsLong(P.CAMPAIGN, null);
        return id != null && id > 0 ? id : null;
    }

    public CampaignEditorKeys withCampaign(Long campaign) {
        intent().setParameter(P.CAMPAIGN, campaign != null && campaign > 0 ? campaign : null);
        return this;
    }

    public String tab() {
        var tab = intent().getParameterAsString(P.TAB, null);
        return tab != null && TABS.contains(tab) ? tab : TABS.get(0);
    }

    public CampaignEditorKeys withTab(String tab) {
        intent().setParameter(P.TAB, tab != null && TABS.contains(tab) && !TABS.get(0)
                .equals(tab) ? tab : null);
        return this;
    }
}
