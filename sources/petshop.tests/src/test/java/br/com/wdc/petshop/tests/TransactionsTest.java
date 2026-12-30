package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import jakarta.transaction.Status;

import br.com.wdc.framework.persistence.transaction.JtaTransactionManager;
import br.com.wdc.petshop.backend.supports.JtaSupport;
import br.com.wdc.petshop.domain.PetshopTransactions;
import br.com.wdc.petshop.domain.category.Category;
import br.com.wdc.petshop.domain.category.CategoryCriteria;
import br.com.wdc.petshop.domain.category.CategoryRepository;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * The pet shop's transactions (framework ADR 0009), in the mode the suite runs on ({@link TestServer#TRANSACTION}):
 * plain JDBC's, or JTA's, coordinated by Narayana. The same code, and the same answers, in both. A write action runs in
 * one of them by the framework's hand; here the transactions are opened by hand, to show what each rule does.
 */
public class TransactionsTest {

    /** Keys far past the seed's, for the categories a test writes. */
    private static final long FIRST_KEY = 900_000L;

    private static TestServer server;

    @BeforeClass
    public static void startServer() throws Exception {
        server = new TestServer();
    }

    @AfterClass
    public static void stopServer() throws Exception {
        server.close();
    }

    @Test
    public void theMode_isTheConfigurations() {
        var jta = JtaSupport.JTA.equals(TestServer.TRANSACTION);
        assertEquals(jta, JtaTransactionManager.BEAN.get() != null);
        PetshopTransactions.BEAN.get()
                .required(tx -> {
                    if (jta) {
                        // a JTA transaction is on the thread, Narayana's
                        assertEquals(Status.STATUS_ACTIVE, status());
                    } else {
                        assertNull(JtaTransactionManager.BEAN.get());
                    }
                });
    }

    @Test
    public void aWrite_thatFailsHalfway_leavesNothing() {
        var transactions = PetshopTransactions.BEAN.get();
        var failed = assertThrows(IllegalStateException.class, () -> transactions.required(tx -> {
            insert(FIRST_KEY + 1);
            insert(FIRST_KEY + 2);
            throw new IllegalStateException("halfway");
        }));
        assertEquals("halfway", failed.getMessage());
        assertFalse("the first insert went with the failure", exists(FIRST_KEY + 1));
        assertFalse(exists(FIRST_KEY + 2));
    }

    @Test
    public void requiresNew_commitsApart_fromTheOneAroundIt() {
        var transactions = PetshopTransactions.BEAN.get();
        assertThrows(IllegalStateException.class, () -> transactions.required(tx -> {
            insert(FIRST_KEY + 11);
            // the one around waits; this one commits on its own
            transactions.requiresNew(inner -> insert(FIRST_KEY + 12));
            throw new IllegalStateException("the outer one fails");
        }));
        assertFalse(exists(FIRST_KEY + 11));
        assertTrue("committed apart", exists(FIRST_KEY + 12));
    }

    @Test
    public void afterCommit_runsOnTheCommit_andNotOnARollback() {
        var transactions = PetshopTransactions.BEAN.get();
        var committed = new AtomicBoolean();
        transactions.required(tx -> {
            insert(FIRST_KEY + 21);
            transactions.afterCommit(() -> committed.set(exists(FIRST_KEY + 21)));
            assertFalse("not before the commit", committed.get());
        });
        assertTrue("after it, the row there", committed.get());

        var rolledBack = new AtomicBoolean();
        transactions.required(tx -> {
            insert(FIRST_KEY + 22);
            transactions.afterCommit(() -> rolledBack.set(true));
            tx.setRollbackOnly();
        });
        assertFalse("discarded with the rollback", rolledBack.get());
        assertFalse(exists(FIRST_KEY + 22));
    }

    private static void insert(long key) {
        CategoryRepository.BEAN.get()
                .insert(new Category()
                        .withId(key)
                        .withName("Transactions " + key)
                        .withAttributes(List.of())
                        .withRelations(List.of()));
    }

    private static boolean exists(long key) {
        return CategoryRepository.BEAN.get()
                .count(new CategoryCriteria().withCategoryId(key)) == 1;
    }

    private static int status() {
        try {
            return JtaTransactionManager.get()
                    .getStatus();
        } catch (jakarta.transaction.SystemException failed) {
            throw new IllegalStateException(failed);
        }
    }
}
