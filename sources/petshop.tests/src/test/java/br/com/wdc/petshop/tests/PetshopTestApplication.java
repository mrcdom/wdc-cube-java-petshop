package br.com.wdc.petshop.tests;

import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.framework.cube.test.TestHost;
import br.com.wdc.petshop.api.impl.PetshopApiImpls;
import br.com.wdc.petshop.presentation.PetshopApplication;

/** The pet shop's presentation on a test host (framework ADR 0107), running the actions of the test's server. */
final class PetshopTestApplication extends PetshopApplication {

    final TestHost host = new TestHost(this);

    PetshopTestApplication() {
        super(PetshopApiImpls::actions);
        this.useHost(this.host);
    }

    /** The place of the last navigation accepted. */
    CubePlace lastPlace() {
        return getLastPlace();
    }

    /** What fills the page: the door's screen or the store's shell. */
    Object content() {
        return getRootScope().content.get();
    }
}
