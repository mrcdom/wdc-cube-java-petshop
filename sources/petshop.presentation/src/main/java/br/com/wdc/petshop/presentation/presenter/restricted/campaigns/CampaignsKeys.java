package br.com.wdc.petshop.presentation.presenter.restricted.campaigns;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignStatus;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/**
 * The section {@code campaigns}: the status the list shows (none: every one) and its page, and the list itself, the
 * owner its editor tells.
 */
public class CampaignsKeys extends RestrictedKeys {

    public static final String PREFIX = "cm";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("campaigns", CampaignsPresenter::new);

    private static final class P {
        static final String STATUS = PREFIX + "-status";

        static final String PAGE = PREFIX + "-page";
    }

    private static final class A {
        /** The list, the owner the editor tells of a change. */
        static final String OWNER = PREFIX + "-owner";
    }

    public CampaignsKeys(PetshopApplication app) {
        this(app, null);
    }

    public CampaignsKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    protected CampaignsKeys(PetshopApplication app, CubeIntent intent, CubePlace place) {
        super(app, intent, place);
    }

    /** One of {@link #STATUSES}; {@code null}: every one. */
    public CampaignStatus status() {
        return intent().getParameterAsEnum(P.STATUS, CampaignStatus.class, null);
    }

    public CampaignsKeys withStatus(CampaignStatus status) {
        intent().setParameter(P.STATUS, status);
        return this;
    }

    /** The page, from 1; the first stays out of the address. */
    public int page() {
        return intent().getParameterAsPage(P.PAGE);
    }

    public CampaignsKeys withPage(int page) {
        intent().setPageParameter(P.PAGE, page);
        return this;
    }

    public CampaignsPresenter owner() {
        return (CampaignsPresenter) intent().getAttribute(A.OWNER);
    }

    public CampaignsKeys withOwner(CampaignsPresenter owner) {
        intent().setAttribute(A.OWNER, owner);
        return this;
    }
}
