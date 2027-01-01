package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.EnumSet;

import org.junit.After;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import br.com.wdc.framework.api.ActionRunner;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ImplementationChecks;
import br.com.wdc.framework.jooq.TransactionAwareConnectionProvider;
import br.com.wdc.framework.persistence.transaction.TransactionServiceImpl;
import br.com.wdc.petshop.api.campaign.CampaignCreate;
import br.com.wdc.petshop.api.campaign.CampaignDelete;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignFields;
import br.com.wdc.petshop.api.impl.PetshopApiImpls;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.domain.PetshopTransactions;
import br.com.wdc.petshop.persistence.PetshopDSLContext;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;

/**
 * Who may is decided in the implementation's constructor (framework ADRs 0158, 0163, 0164): a write refused for its
 * role, or for want of a user, begins no transaction; the same write by who may begins one, which shows the count
 * counts; and no implementation of the registry, made with no user, with a user of no role or with one of every role,
 * touches the database.
 */
public class NoTransactionForARefusalTest {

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

    @After
    public void stop() {
        if (this.app != null) {
            this.app.release();
        }
    }

    private ActionRunner as(String login) {
        if (this.app != null) {
            this.app.release();
        }
        this.app = new PetshopTestApplication();
        this.app.host.startAt("");
        if (login != null) {
            var signIn = (SignInScope) this.app.content();
            signIn.onSignIn.run(login, "petshop");
            assertEquals(0, signIn.error.code());
        }
        return this.app.actions();
    }

    private static long begun() {
        return ((TransactionServiceImpl) PetshopTransactions.BEAN.get()).transactionsBegun();
    }

    private static CampaignCreate aCampaign() {
        return new CampaignCreate().withFields(new CampaignFields("Sem transação", "", null, null, null));
    }

    @Test
    public void noImplementation_touchesTheDatabase_whenItIsMade() {
        var transactions = (TransactionServiceImpl) PetshopTransactions.BEAN.get();
        var connections = (TransactionAwareConnectionProvider) PetshopDSLContext.BEAN.get()
                .configuration()
                .connectionProvider();
        ImplementationChecks.assertMadeWithoutTheDatabase(PetshopApiImpls.REGISTRY.get(),
                Profile.roles(EnumSet.allOf(Profile.class)),
                () -> transactions.transactionsBegun() + connections.connectionsAcquired());
    }

    @Test
    public void aWriteRefusedForItsRole_beginsNoTransaction() {
        var frontDesk = as("bruno");
        var campaign = aCampaign();
        var before = begun();
        var refused = assertThrows(ApiException.class, () -> frontDesk.run(campaign));
        assertEquals(Api.Error.FORBIDDEN.code(), refused.code());
        assertEquals("a refusal for the role opens none", before, begun());
    }

    @Test
    public void aWriteWithNoUser_beginsNoTransaction() {
        var nobody = as(null);
        var campaign = aCampaign();
        var before = begun();
        assertThrows(ApiException.class, () -> nobody.run(campaign));
        assertEquals("a refusal for want of a user opens none", before, begun());
    }

    @Test
    public void theSameWrite_byWhoMay_beginsOne() {
        var manager = as("ana");
        var before = begun();
        var made = manager.run(aCampaign())
                .campaign();
        assertTrue("the write ran in a transaction of its own", begun() > before);
        manager.run(new CampaignDelete().withCampaignId(made.id()));
    }
}
