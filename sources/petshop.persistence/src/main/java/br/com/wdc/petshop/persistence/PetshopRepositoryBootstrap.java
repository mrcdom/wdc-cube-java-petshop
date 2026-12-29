package br.com.wdc.petshop.persistence;

import java.sql.Connection;
import java.time.Duration;
import java.util.function.Function;
import javax.sql.DataSource;

import br.com.wdc.framework.auth.AuthSettings;
import br.com.wdc.framework.auth.AuthTables;
import br.com.wdc.framework.auth.AuthenticationServiceImpl;
import br.com.wdc.framework.commons.concurrent.ScheduledExecutor;
import br.com.wdc.framework.commons.util.Defer;
import br.com.wdc.framework.domain.security.AuthenticationService;
import br.com.wdc.framework.jooq.DataGuardListener;
import br.com.wdc.framework.jooq.TransactionAwareConnectionProvider;
import br.com.wdc.framework.persistence.transaction.TransactionServiceImpl;
import br.com.wdc.petshop.domain.PetshopTransactions;
import br.com.wdc.petshop.domain.breed.BreedRepository;
import br.com.wdc.petshop.domain.campaign.CampaignRepository;
import br.com.wdc.petshop.domain.cashregister.CashRegisterRepository;
import br.com.wdc.petshop.domain.category.CategoryRepository;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.filerecord.FileRecordRepository;
import br.com.wdc.petshop.domain.filerecord.FileStore;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteRepository;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderRepository;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.service.ServiceRepository;
import br.com.wdc.petshop.domain.species.SpeciesRepository;
import br.com.wdc.petshop.domain.stocklevel.StockLevelRepository;
import br.com.wdc.petshop.domain.stockmovement.StockMovementRepository;
import br.com.wdc.petshop.domain.supplier.SupplierRepository;
import br.com.wdc.petshop.domain.unit.UnitRepository;
import br.com.wdc.petshop.domain.user.UserRepository;
import br.com.wdc.petshop.domain.vaccine.VaccineRepository;
import br.com.wdc.petshop.domain.visit.VisitRepository;
import br.com.wdc.petshop.persistence.repository.BreedRepositoryImpl;
import br.com.wdc.petshop.persistence.repository.CampaignRepositoryImpl;
import br.com.wdc.petshop.persistence.repository.CashRegisterRepositoryImpl;
import br.com.wdc.petshop.persistence.repository.CategoryRepositoryImpl;
import br.com.wdc.petshop.persistence.repository.CustomerRepositoryImpl;
import br.com.wdc.petshop.persistence.repository.FileRecordRepositoryImpl;
import br.com.wdc.petshop.persistence.repository.FileStoreImpl;
import br.com.wdc.petshop.persistence.repository.MedicalNoteRepositoryImpl;
import br.com.wdc.petshop.persistence.repository.PetRepositoryImpl;
import br.com.wdc.petshop.persistence.repository.ProductRepositoryImpl;
import br.com.wdc.petshop.persistence.repository.PurchaseOrderRepositoryImpl;
import br.com.wdc.petshop.persistence.repository.SaleRepositoryImpl;
import br.com.wdc.petshop.persistence.repository.ServiceRepositoryImpl;
import br.com.wdc.petshop.persistence.repository.SpeciesRepositoryImpl;
import br.com.wdc.petshop.persistence.repository.StockLevelRepositoryImpl;
import br.com.wdc.petshop.persistence.repository.StockMovementRepositoryImpl;
import br.com.wdc.petshop.persistence.repository.SupplierRepositoryImpl;
import br.com.wdc.petshop.persistence.repository.UnitRepositoryImpl;
import br.com.wdc.petshop.persistence.repository.UserRepositoryImpl;
import br.com.wdc.petshop.persistence.repository.VaccineRepositoryImpl;
import br.com.wdc.petshop.persistence.repository.VisitRepositoryImpl;
import br.com.wdc.petshop.persistence.security.PetshopAuthUsers;
import org.jooq.ConnectionProvider;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.conf.Settings;
import org.jooq.impl.DSL;
import org.jooq.impl.DefaultConfiguration;
import org.jooq.impl.DefaultConnectionProvider;

/**
 * Binds the pet shop's data to its database: the jOOQ context over the pool (aware of the transaction in progress),
 * each repository's {@code BEAN}, the module's transactions, and the sign-in (framework ADR 0105). Called by the host,
 * the composition root; {@code cleanUp} takes it all back.
 */
public final class PetshopRepositoryBootstrap {

    private PetshopRepositoryBootstrap() {
    }

    /** The repositories and the transactions over {@code dataSource}. */
    public static void initialize(DataSource dataSource, Defer cleanUp) {
        PetshopDSLContext.BEAN.set(dslOver(new TransactionAwareConnectionProvider(dataSource)));
        UnitRepository.BEAN.set(new UnitRepositoryImpl());
        UserRepository.BEAN.set(new UserRepositoryImpl());
        SpeciesRepository.BEAN.set(new SpeciesRepositoryImpl());
        BreedRepository.BEAN.set(new BreedRepositoryImpl());
        CustomerRepository.BEAN.set(new CustomerRepositoryImpl());
        PetRepository.BEAN.set(new PetRepositoryImpl());
        VaccineRepository.BEAN.set(new VaccineRepositoryImpl());
        MedicalNoteRepository.BEAN.set(new MedicalNoteRepositoryImpl());
        ServiceRepository.BEAN.set(new ServiceRepositoryImpl());
        VisitRepository.BEAN.set(new VisitRepositoryImpl());
        CategoryRepository.BEAN.set(new CategoryRepositoryImpl());
        SupplierRepository.BEAN.set(new SupplierRepositoryImpl());
        ProductRepository.BEAN.set(new ProductRepositoryImpl());
        StockLevelRepository.BEAN.set(new StockLevelRepositoryImpl());
        PurchaseOrderRepository.BEAN.set(new PurchaseOrderRepositoryImpl());
        StockMovementRepository.BEAN.set(new StockMovementRepositoryImpl());
        CashRegisterRepository.BEAN.set(new CashRegisterRepositoryImpl());
        SaleRepository.BEAN.set(new SaleRepositoryImpl());
        FileRecordRepository.BEAN.set(new FileRecordRepositoryImpl());
        FileStore.BEAN.set(new FileStoreImpl());
        CampaignRepository.BEAN.set(new CampaignRepositoryImpl());
        PetshopTransactions.BEAN.set(new TransactionServiceImpl(() -> dataSource));
        cleanUp.push(() -> {
            PetshopTransactions.BEAN.set(null);
            CampaignRepository.BEAN.set(null);
            FileStore.BEAN.set(null);
            FileRecordRepository.BEAN.set(null);
            SaleRepository.BEAN.set(null);
            CashRegisterRepository.BEAN.set(null);
            StockMovementRepository.BEAN.set(null);
            PurchaseOrderRepository.BEAN.set(null);
            StockLevelRepository.BEAN.set(null);
            ProductRepository.BEAN.set(null);
            SupplierRepository.BEAN.set(null);
            CategoryRepository.BEAN.set(null);
            VisitRepository.BEAN.set(null);
            ServiceRepository.BEAN.set(null);
            MedicalNoteRepository.BEAN.set(null);
            VaccineRepository.BEAN.set(null);
            PetRepository.BEAN.set(null);
            CustomerRepository.BEAN.set(null);
            BreedRepository.BEAN.set(null);
            SpeciesRepository.BEAN.set(null);
            UserRepository.BEAN.set(null);
            UnitRepository.BEAN.set(null);
            PetshopDSLContext.BEAN.set(null);
        });
    }

    /**
     * The sign-in over the pet shop's staff: sessions, challenges, failures and persistent sign-ins in the framework's
     * tables ({@code tables}), tokens signed with {@code jwtSecret}. After {@link #initialize}.
     */
    public static void initializeSecurity(String jwtSecret, AuthTables tables, Duration refreshTokenTtl,
            ScheduledExecutor scheduler, Defer cleanUp) {
        var auth = new AuthenticationServiceImpl(new AuthSettings(new PetshopAuthUsers(), jwtSecret,
                PetshopDSLContext::current, scheduler)
                        .withTables(tables)
                        .withRefreshTokenTtl(refreshTokenTtl));
        AuthenticationService.BEAN.set(auth);
        cleanUp.push(() -> AuthenticationService.BEAN.set(null));
        // cancels the hourly eviction of expired sessions, nonces and forgotten sign-in failures
        cleanUp.push(auth::close);
    }

    /**
     * Runs {@code work} with the repositories writing over {@code connection} alone (the seed): the context is the
     * work's own thread's ({@link PetshopDSLContext#over}). The connection is the caller's: neither committed nor
     * closed here.
     */
    public static <T> T overConnection(Connection connection, Function<SeedRepositories, T> work) {
        var dsl = dslOver(new DefaultConnectionProvider(connection));
        return PetshopDSLContext.over(dsl, () -> work.apply(new SeedRepositories(new UnitRepositoryImpl(),
                new UserRepositoryImpl(), dsl)));
    }

    /** The repositories {@link #overConnection} hands its work, and the context they write with. */
    public record SeedRepositories(UnitRepository units, UserRepository users, DSLContext dsl) {
    }

    /** Every statement through the data guard: a value no column can hold is the request's fault. */
    private static DSLContext dslOver(ConnectionProvider provider) {
        return DSL.using(new DefaultConfiguration()
                .set(provider)
                .set(SQLDialect.POSTGRES)
                .set(new Settings().withExecuteLogging(false))
                .set(new DataGuardListener()));
    }
}
