package br.com.wdc.petshop.presentation.presenter.restricted.campaigns;

import java.util.List;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/** The section {@code campaigns}: the status the list shows (none: every one), and the screen its editor tells. */
public class CampaignsKeys extends RestrictedKeys {

    public static final String PREFIX = "cm";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("campaigns", CampaignsPresenter::new);

    /** The statuses. */
    public static final List<String> STATUSES = List.of("DRAFT", "SCHEDULED", "SENT");

    private static final class P {
        static final String STATUS = PREFIX + "-status";
    }

    private static final class A {
        /** The list's screen, which the editor tells of a change. */
        static final String SCREEN = PREFIX + "-screen";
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
    public String status() {
        return statusOf(intent().getParameterAsString(P.STATUS, null));
    }

    public CampaignsKeys withStatus(String status) {
        intent().setParameter(P.STATUS, statusOf(status));
        return this;
    }

    public CampaignsPresenter screen() {
        return (CampaignsPresenter) intent().getAttribute(A.SCREEN);
    }

    public CampaignsKeys withScreen(CampaignsPresenter screen) {
        intent().setAttribute(A.SCREEN, screen);
        return this;
    }

    public static String statusOf(String text) {
        return text != null && STATUSES.contains(text) ? text : null;
    }
}
