package br.com.wdc.petshop.tests;

import br.com.wdc.framework.cube.AbstractPresenter;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.framework.cube.UndoProbe;
import br.com.wdc.framework.cube.test.TestHost;
import br.com.wdc.petshop.api.impl.PetshopApiImpls;
import br.com.wdc.petshop.presentation.PetshopApplication;

/**
 * The pet shop's presentation on a test host (framework ADR 0107), running the actions of the test's server through
 * their contracts' codecs, as over REST. Each navigation is first tried and undone (framework ADRs 0037, 0168), and
 * {@link #release()} fails when one did not come back as it was.
 */
final class PetshopTestApplication extends PetshopApplication {

    final TestHost host = new TestHost(this);

    final UndoProbe probe = UndoProbe.install(this);

    PetshopTestApplication() {
        this(PetshopApiImpls::actionsThroughCodecs);
    }

    /** Over {@code actions}: a test that notes the actions run gives them through {@link ActionLog#recording}. */
    PetshopTestApplication(ActionsOf actions) {
        super(actions);
        this.useHost(this.host);
        // the system's clock in the client's time zone, not the host's fixed one: the demonstration's data is anchored
        // on the day the run made it (the actions run at this clock too, framework ADR 0128)
        this.setClock(null);
    }

    @Override
    public void release() {
        super.release();
        this.probe.assertUndoable();
    }

    /** The place of the last navigation accepted. */
    CubePlace lastPlace() {
        return getLastPlace();
    }

    /** The presenter of {@code place}, alive after a navigation reached it: the owner of a component under test. */
    @SuppressWarnings("unchecked")
    AbstractPresenter<PetshopApplication, ?> presenterOf(CubePlace place) {
        return (AbstractPresenter<PetshopApplication, ?>) this.presenterMap.get(place.getId());
    }

    /** What fills the page: the door's screen or the store's shell. */
    Object content() {
        return getRootScope().content.get();
    }
}
