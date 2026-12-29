package br.com.wdc.petshop.api.impl;

import java.time.Clock;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import br.com.wdc.framework.api.ActionRunner;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiSession;
import br.com.wdc.framework.api.server.ApiAuthenticator;
import br.com.wdc.framework.api.server.ApiLocales;
import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.framework.api.server.LocalActionRunner;
import br.com.wdc.framework.commons.concurrent.ProgressSink;
import br.com.wdc.framework.auth.api.SessionApiImpls;
import br.com.wdc.framework.commons.locale.ClientLocale;
import br.com.wdc.framework.commons.util.Defer;
import br.com.wdc.framework.domain.security.AuthenticationService;
import br.com.wdc.petshop.api.PetshopApi;
import br.com.wdc.petshop.api.impl.account.AccountApiImpls;
import br.com.wdc.petshop.api.impl.catalog.CatalogApiImpls;
import br.com.wdc.petshop.api.impl.customer.CustomerApiImpls;
import br.com.wdc.petshop.api.impl.file.FileApiImpls;
import br.com.wdc.petshop.api.impl.campaign.CampaignApiImpls;
import br.com.wdc.petshop.api.impl.cash.CashApiImpls;
import br.com.wdc.petshop.api.impl.pet.PetApiImpls;
import br.com.wdc.petshop.api.impl.report.ReportApiImpls;
import br.com.wdc.petshop.api.impl.sale.SaleApiImpls;
import br.com.wdc.petshop.api.impl.service.ServiceApiImpls;
import br.com.wdc.petshop.api.impl.stock.StockApiImpls;
import br.com.wdc.petshop.api.impl.supplier.SupplierApiImpls;
import br.com.wdc.petshop.api.impl.unit.UnitApiImpls;
import br.com.wdc.petshop.api.impl.user.UserApiImpls;
import br.com.wdc.petshop.api.impl.visit.VisitApiImpls;
import br.com.wdc.petshop.api.impl.profile.ProfileApiImpls;
import br.com.wdc.petshop.domain.PetshopTransactions;
import br.com.wdc.petshop.i18n.PetshopMessages;

/**
 * The pet shop's actions on the server: each one's implementation, registered with the session's (framework ADR 0105).
 * The web server publishes them; a presentation running in this process runs them through {@link #actions}, with no
 * network between.
 */
public final class PetshopApiImpls {

    /** The registry of the running server, once {@link #start} ran. */
    public static final AtomicReference<ApiRegistry> REGISTRY = new AtomicReference<>();

    private PetshopApiImpls() {
    }

    /**
     * Starts the actions in this process; {@code cleanUp} undoes it. {@code signInsPerMinute} limits the sign-in's
     * requests per client address ({@code <= 0}: no limit).
     */
    public static ApiRegistry start(IntSupplier signInsPerMinute, Defer cleanUp) {
        var registry = registry(token -> {
            var service = AuthenticationService.BEAN.get();
            return service == null ? null : service.resolveToken(token);
        }, signInsPerMinute);
        REGISTRY.set(registry);
        cleanUp.push(() -> REGISTRY.compareAndSet(registry, null));
        return registry;
    }

    /** A registry with every action, started: exactly {@link PetshopApi#ALL}. */
    public static ApiRegistry registry(ApiAuthenticator authenticator, IntSupplier signInsPerMinute) {
        var registry = new ApiRegistry(PetshopTransactions.BEAN::get, authenticator);
        AccountApiImpls.register(registry);
        ProfileApiImpls.register(registry);
        CustomerApiImpls.register(registry);
        PetApiImpls.register(registry);
        FileApiImpls.register(registry);
        SupplierApiImpls.register(registry);
        SaleApiImpls.register(registry);
        UserApiImpls.register(registry);
        ServiceApiImpls.register(registry);
        CashApiImpls.register(registry);
        StockApiImpls.register(registry);
        CatalogApiImpls.register(registry);
        VisitApiImpls.register(registry);
        ReportApiImpls.register(registry);
        CampaignApiImpls.register(registry);
        UnitApiImpls.register(registry);
        SessionApiImpls.register(registry, signInsPerMinute);
        registry.requireExactly(PetshopApi.ALL);
        // an action reads the client's language among the catalog's, and its time zone, or the server's
        registry.invoker()
                .setLocales(ApiLocales.of(PetshopMessages.DEFAULT_LANGUAGE, PetshopMessages.LANGUAGES));
        return registry;
    }

    /**
     * The actions of a presentation in this process for the user of {@code session}: counted per {@code clientAddress}
     * (the sign-in's limit), read in {@code locale} and run at the presentation's {@code clock} (framework ADR 0128),
     * each asked at each call.
     */
    public static ActionRunner actions(ApiSession session, Supplier<String> clientAddress,
            Supplier<ClientLocale> locale, Supplier<Clock> clock) {
        return actions(session, clientAddress, locale, clock, false);
    }

    /**
     * As {@link #actions(ApiSession, Supplier, Supplier, Supplier)}, the action and its answer going through the
     * contract's codecs as over REST: a test runs in the process and still proves the contracts.
     */
    public static ActionRunner actionsThroughCodecs(ApiSession session, Supplier<String> clientAddress,
            Supplier<ClientLocale> locale, Supplier<Clock> clock) {
        return actions(session, clientAddress, locale, clock, true);
    }

    private static ActionRunner actions(ApiSession session, Supplier<String> clientAddress,
            Supplier<ClientLocale> locale, Supplier<Clock> clock, boolean throughCodecs) {
        return new ActionRunner() {
            @Override
            public <O> O run(ApiAction<O> action) {
                return local().run(action);
            }

            /** The action's reports go on to the sink: the default would drop them. */
            @Override
            public <O, P> O run(ApiAction.Reporting<O, P> action, ProgressSink<? super P> progress) {
                return local().run(action, progress);
            }

            private LocalActionRunner local() {
                var registry = Objects.requireNonNull(REGISTRY.get(), "The pet shop's actions have not started");
                return new LocalActionRunner(registry.invoker(), session, throughCodecs, clientAddress, locale,
                        clock);
            }
        };
    }
}
