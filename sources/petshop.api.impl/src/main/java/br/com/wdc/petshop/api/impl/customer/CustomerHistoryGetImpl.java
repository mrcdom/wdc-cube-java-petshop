package br.com.wdc.petshop.api.impl.customer;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.customer.CustomerHistoryGet;
import br.com.wdc.petshop.api.customer.CustomerHistoryGet.CustomerHistory;
import br.com.wdc.petshop.api.customer.CustomerHistoryGet.HistorySale;
import br.com.wdc.petshop.api.customer.CustomerHistoryGet.HistoryVisit;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.api.visit.VisitStructs;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetCriteria;
import br.com.wdc.petshop.domain.sale.PaymentMethod;
import br.com.wdc.petshop.domain.sale.Sale;
import br.com.wdc.petshop.domain.sale.SaleCriteria;
import br.com.wdc.petshop.domain.sale.SalePayment;
import br.com.wdc.petshop.domain.sale.SaleStatus;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServicePrice;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.visit.Visit;
import br.com.wdc.petshop.domain.visit.VisitCriteria;
import br.com.wdc.petshop.domain.visit.VisitService;
import br.com.wdc.petshop.domain.visit.VisitStatus;

/**
 * A customer's history: the visits of their pets (the most recent first; the same start in the pets' order, then by
 * key) and their purchases (the most recent first), up to {@link #LIMIT} of each.
 */
public final class CustomerHistoryGetImpl implements ApiCall<CustomerHistoryGet, CustomerHistory> {

    /** The most visits, and the most purchases, the history brings. */
    public static final int LIMIT = 100;

    /** The most visits a customer's pets are read with. */
    private static final int MOST_VISITS = 1000;

    private final ApiContext context;

    private final Repos repos;

    CustomerHistoryGetImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public CustomerHistory run(CustomerHistoryGet action) {
        this.context.requireUser();
        var customerId = action.customerId();
        if (customerId == null) {
            throw new ApiException(CustomerStructs.Error.CUSTOMER_NOT_FOUND);
        }
        var pets = this.repos.pets()
                .fetch(new PetCriteria()
                        .withCustomerId(customerId)
                        .withProjection(new Pet().withId(PV.i64)), 0, MOST_VISITS)
                .stream()
                .map(Pet::id)
                .toList();
        // a pet says its owner is there; only a customer with none is looked for
        if (pets.isEmpty() && this.repos.customers()
                .count(new CustomerCriteria().withCustomerId(customerId)) == 0) {
            throw new ApiException(CustomerStructs.Error.CUSTOMER_NOT_FOUND);
        }
        return new CustomerHistory(visitsOf(pets), salesOf(customerId));
    }

    private List<HistoryVisit> visitsOf(List<Long> pets) {
        if (pets.isEmpty()) {
            return List.of();
        }
        var visits = this.repos.visits()
                .fetch(new VisitCriteria()
                        .withPetId(petId -> petId.in(pets))
                        .withProjection(visitProjection()), 0, MOST_VISITS);
        var petOrder = new HashMap<Long, Integer>();
        for (var i = 0; i < pets.size(); i++) {
            petOrder.put(pets.get(i), i);
        }
        return visits.stream()
                .sorted(Comparator.comparing(Visit::start)
                        .reversed()
                        .thenComparing(visit -> petOrder.get(visit.pet()
                                .id()))
                        .thenComparing(Visit::id))
                .limit(LIMIT)
                .map(visit -> {
                    var services = visit.services() == null ? List.<VisitService>of() : visit.services();
                    var price = services.stream()
                            .filter(line -> line.service() != null)
                            .mapToInt(line -> priceOf(line.service(), visit.pet()
                                    .size()))
                            .sum();
                    return new HistoryVisit(visit.id(), AuxCustomerRows.MINUTE.format(visit.start()), visit.pet()
                            .name(),
                            services.stream()
                                    .filter(line -> line.service() != null)
                                    .map(line -> line.service()
                                            .name())
                                    .toList(),
                            visit.professional() == null ? ""
                                    : Objects.requireNonNullElse(visit.professional()
                                            .name(), ""),
                            Codes.as(VisitStructs.VisitStatus.class, visit.status()),
                            price);
                })
                .toList();
    }

    /** A visit of the history: when, how it stands, the pet, the professional, and each service's name and prices. */
    private static Visit visitProjection() {
        return new Visit()
                .withId(PV.i64)
                .withStart(LocalDateTime.MIN)
                .withStatus(VisitStatus.SCHEDULED)
                .withPet(new Pet()
                        .withId(PV.i64)
                        .withName(PV.str)
                        .withSize(AnimalSize.M))
                .withProfessional(new User()
                        .withId(PV.i64)
                        .withName(PV.str))
                // each service's name and prices, in the same query
                .withServices(PV.singletonList(new VisitService().withService(new Service()
                        .withId(PV.i64)
                        .withName(PV.str)
                        .withPrices(PV.singletonList(new ServicePrice()
                                .withSize(AnimalSize.M)
                                .withCents(PV.i32), null))),
                        null));
    }

    /** A service's price for the pet's size; 0 when it has none. */
    private static int priceOf(Service service, AnimalSize size) {
        if (service.prices() == null) {
            return 0;
        }
        return service.prices()
                .stream()
                .filter(price -> price.size() == size && price.cents() != null)
                .mapToInt(ServicePrice::cents)
                .findFirst()
                .orElse(0);
    }

    private List<HistorySale> salesOf(long customerId) {
        return this.repos.sales()
                .fetch(new SaleCriteria()
                        .withCustomerId(customerId)
                        .withOrderBy(SaleCriteria.OrderBy.MOST_RECENT_FIRST)
                        .withProjection(saleProjection()),
                        0, LIMIT)
                .stream()
                .map(sale -> new HistorySale(sale.id(), AuxCustomerRows.MINUTE.format(sale.at()), Codes.as(
                        SaleStructs.SaleStatus.class, sale.status()), sale.total(), sale.itemCount(),
                        sale.payments()
                                .stream()
                                .map(payment -> Codes.as(SaleStructs.PaymentMethod.class, payment.method()))
                                .distinct()
                                .toList()))
                .toList();
    }

    /** A sale of the history: when, how it stands, its total, how many items and how it was paid. */
    private static Sale saleProjection() {
        return new Sale()
                .withId(PV.i64)
                .withAt(LocalDateTime.MIN)
                .withStatus(SaleStatus.DRAFT)
                .withTotal(PV.i32)
                .withItemCount(PV.i32)
                .withPayments(PV.singletonList(new SalePayment().withMethod(PaymentMethod.CASH), null));
    }
}
