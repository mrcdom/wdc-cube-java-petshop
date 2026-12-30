package br.com.wdc.petshop.backend.supports;

import java.nio.file.Path;

import com.arjuna.ats.arjuna.common.CoreEnvironmentBeanException;
import com.arjuna.ats.arjuna.common.arjPropertyManager;
import com.arjuna.ats.internal.jta.transaction.arjunacore.TransactionManagerImple;
import com.arjuna.ats.internal.jta.transaction.arjunacore.UserTransactionImple;
import com.arjuna.ats.jta.TransactionManager;
import com.arjuna.ats.jta.common.jtaPropertyManager;

import br.com.wdc.framework.domain.config.AppConfig;
import br.com.wdc.framework.commons.log.Log;
import br.com.wdc.framework.commons.util.Defer;
import br.com.wdc.framework.persistence.transaction.JtaTransactionManager;

/**
 * The transactions' mode, from {@code database.transaction} of the configuration (framework ADR 0009):
 * {@code "non-jta"} (the default), each transaction a JDBC one on its connection; or {@code "jta"}, each a JTA one that
 * Narayana coordinates, the pool enlisted in it over PostgreSQL's XA driver ({@link DataSourceSupport}). The code is
 * the same in both: the module's {@code TransactionService} demarcates, and the repositories never do.
 *
 * <p>
 * JTA is what a transaction over more than one resource needs (two databases, a database and a broker): the pet shop
 * has one, so it runs JTA to show the mode and to keep it tested, not because a JDBC transaction would not do. Narayana
 * keeps its transaction log under the work directory's {@code data/tx-logs}, and names its node by
 * {@code database.jta.nodeId}: each instance of a cluster needs its own.
 * </p>
 */
public final class JtaSupport {

    private static final Log LOG = Log.getLogger(JtaSupport.class);

    /** The default mode: plain JDBC transactions. */
    public static final String NON_JTA = "non-jta";

    /** Narayana's JTA transactions. */
    public static final String JTA = "jta";

    private JtaSupport() {
    }

    /**
     * Starts Narayana when the configuration asks for JTA; {@code cleanUp} takes the transaction manager away again.
     *
     * @return whether the transactions are JTA's
     * @throws IllegalStateException for a mode that is neither
     */
    public static boolean init(AppConfig config, Path dataDir, Defer cleanUp) {
        var mode = config.get("database.transaction", NON_JTA);
        if (NON_JTA.equalsIgnoreCase(mode)) {
            return false;
        }
        if (!JTA.equalsIgnoreCase(mode)) {
            throw new IllegalStateException("database.transaction is \"" + JTA + "\" or \"" + NON_JTA + "\", not \""
                    + mode + "\"");
        }
        var logs = dataDir.resolve("tx-logs")
                .toAbsolutePath()
                .toString();
        var store = arjPropertyManager.getObjectStoreEnvironmentBean();
        store.setObjectStoreDir(logs);
        store.setLocalOSRoot("defaultStore");
        var nodeId = config.get("database.jta.nodeId", "petshop-1");
        try {
            arjPropertyManager.getCoreEnvironmentBean()
                    .setNodeIdentifier(nodeId);
        } catch (CoreEnvironmentBeanException invalid) {
            throw new IllegalStateException("database.jta.nodeId: " + invalid.getMessage(), invalid);
        }
        var jta = jtaPropertyManager.getJTAEnvironmentBean();
        jta.setTransactionManagerClassName(TransactionManagerImple.class.getName());
        jta.setUserTransactionClassName(UserTransactionImple.class.getName());
        JtaTransactionManager.BEAN.set(TransactionManager.transactionManager());
        cleanUp.push(() -> JtaTransactionManager.BEAN.set(null));
        LOG.info("JTA transactions, coordinated by Narayana (node {}, log in {})", nodeId, logs);
        return true;
    }
}
