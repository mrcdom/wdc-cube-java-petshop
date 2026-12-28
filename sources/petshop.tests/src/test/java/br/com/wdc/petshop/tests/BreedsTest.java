package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedScope;
import br.com.wdc.petshop.presentation.presenter.restricted.breeds.BreedsKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.breeds.BreedsScope;
import br.com.wdc.petshop.presentation.presenter.restricted.breeds.BreedsScope.TaxonKind;
import br.com.wdc.petshop.presentation.presenter.restricted.breeds.BreedsScope.TaxonNode;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

/** The breeds' screen, on a test host over a server of its own. */
public class BreedsTest {

    private static TestServer server;

    private PetshopTestApplication app;

    @BeforeClass
    public static void startServer() throws Exception {
        server = new TestServer();
    }

    @AfterClass
    public static void stopServer() throws Exception {
        server.close();
    }

    @Before
    public void start() {
        this.app = new PetshopTestApplication();
    }

    @After
    public void stop() {
        this.app.release();
    }

    @Test
    public void theTaxonomy_aTree_andTheBreedInFocusInTheAddress() {
        this.app.host.startAt("");
        var signIn = (SignInScope) this.app.content();
        signIn.onSignIn.run("ana", "petshop");
        this.app.flip("breeds");
        assertSame(BreedsKeys.PLACE, this.app.lastPlace());
        var s = (BreedsScope) ((RestrictedScope) this.app.content()).content.get();
        var tree = s.tree.get();
        assertNotNull(tree);
        assertEquals(TaxonKind.ROOT, tree.kind);
        assertTrue(s.speciesCount.get() > 0);
        assertEquals(s.petCount.get(), tree.pets);
        var species = tree.children.get(0);
        assertTrue(species.id.startsWith("s:"));
        assertEquals("the species' pets are its groups'", species.pets.intValue(), species.children.stream()
                .mapToInt(group -> group.pets)
                .sum());
        assertEquals("root", s.centerId.get());

        // a species: only the chart goes to it
        s.onFocusNode.run(species.id);
        assertEquals(species.id, s.centerId.get());
        assertEquals("breeds", address());

        // a breed: the focus, in the address
        TaxonNode breed = species.children.get(0).children.get(0);
        var breedId = Long.valueOf(breed.id.substring(2));
        s.onFocusNode.run(breed.id);
        assertEquals("breeds?rc-breed=" + breedId, address());
        assertEquals(breed.name, s.focusName.get());
        assertEquals(breed.pets, s.focusPets.get());
        assertEquals(breed.id, s.centerId.get());
        assertFalse(s.focusGroup.get()
                .isEmpty());

        // an id the taxonomy does not have: nothing changes
        s.onFocusBreed.run(999_999L);
        assertEquals("breeds?rc-breed=" + breedId, address());

        // the address brings the focus
        this.app.flip("dashboard");
        this.app.flip("breeds?rc-breed=" + breedId);
        s = (BreedsScope) ((RestrictedScope) this.app.content()).content.get();
        assertEquals(breed.name, s.focusName.get());
    }

    private String address() {
        return this.app.host.history()
                .current();
    }
}
