package br.com.wdc.petshop.api.impl.customer;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.customer.CustomerHistoryGet;
import br.com.wdc.petshop.api.customer.CustomerHistoryGet.CustomerHistory;
import br.com.wdc.petshop.api.customer.CustomerHistoryGet.HistorySale;
import br.com.wdc.petshop.api.customer.CustomerHistoryGet.HistoryVisit;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.api.visit.VisitStructs;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetCriteria;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.sale.PaymentMethod;
import br.com.wdc.petshop.domain.sale.Sale;
import br.com.wdc.petshop.domain.sale.SaleCriteria;
import br.com.wdc.petshop.domain.sale.SalePayment;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.sale.SaleStatus;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceCriteria;
import br.com.wdc.petshop.domain.service.ServicePrice;
import br.com.wdc.petshop.domain.service.ServiceRepository;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.visit.Visit;
import br.com.wdc.petshop.domain.visit.VisitCriteria;
import br.com.wdc.petshop.domain.visit.VisitRepository;
import br.com.wdc.petshop.domain.visit.VisitService;
import br.com.wdc.petshop.domain.visit.VisitStatus;

/**
 * A customer's history: the visits of their pets (the most recent first; the same start in the pets' order, then by
 * key) and their purchases (the most recent first), up to {@link #LIMIT} of each.
 */
public final class CustomerHistoryGetImpl implements ApiImpl<CustomerHistoryGet, CustomerHistory> {

    /** The most visits, and the most purchases, the history brings. */
    public static final int LIMIT = 100;

    /** The most visits a customer's pets are read with. */
    private static final int MOST_VISITS = 1000;

    @Override
    public CustomerHistory run(CustomerHistoryGet action, ApiContext context) {
        context.requireUser();
        var ambient = PetshopAmbients.of(context);
        var customerId = action.customerId();
        if (customerId == null || CustomerRepository.BEAN.get()
                .with(ambient)
                .count(new CustomerCriteria().withCustomerId(customerId)) == 0) {
            throw new ApiException(CustomerStructs.Error.CUSTOMER_NOT_FOUND);
        }
        var pv = ProjectionValues.INSTANCE;
        var pets = PetRepository.BEAN.get()
                .with(ambient)
                .fetch(new PetCriteria().withCustomerId(customerId)
                        .withProjection(new Pet().withId(pv.i64)), 0, MOST_VISITS)
                .stream()
                .map(Pet::id)
                .toList();
        return new CustomerHistory(visitsOf(pets, ambient), salesOf(customerId, ambient));
    }

    private static List<HistoryVisit> visitsOf(List<Long> pets, PetshopAmbient ambient) {
        if (pets.isEmpty()) {
            return List.of();
        }
        var pv = ProjectionValues.INSTANCE;
        var visits = VisitRepository.BEAN.get()
                .with(ambient)
                .fetch(new VisitCriteria().petId()
                        .in(pets)
                        .withProjection(new Visit()
                                .withId(pv.i64)
                                .withStart(LocalDateTime.MIN)
                                .withStatus(VisitStatus.SCHEDULED)
                                .withPet(new Pet().withId(pv.i64)
                                        .withName(pv.str)
                                        .withSize(AnimalSize.M))
                                .withProfessional(new User().withId(pv.i64)
                                        .withName(pv.str))
                                .withServices(pv.singletonList(new VisitService().withService(new Service().withId(
                                        pv.i64)
                                        .withName(pv.str)), null))),
                        0, MOST_VISITS);
        var prices = pricesOf(ambient);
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
                            .mapToInt(line -> prices.getOrDefault(line.service()
                                    .id(), Map.of())
                                    .getOrDefault(visit.pet()
                                            .size(), 0))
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

    /** Each service's price for each size. */
    private static Map<Long, Map<AnimalSize, Integer>> pricesOf(PetshopAmbient ambient) {
        var pv = ProjectionValues.INSTANCE;
        var prices = new HashMap<Long, Map<AnimalSize, Integer>>();
        for (var service : ServiceRepository.BEAN.get()
                .with(ambient)
                .fetch(new ServiceCriteria().withProjection(new Service().withId(pv.i64)
                        .withPrices(pv.singletonList(new ServicePrice().withSize(AnimalSize.M)
                                .withCents(pv.i32), null))),
                        0, 1000)) {
            var bySize = new EnumMap<AnimalSize, Integer>(AnimalSize.class);
            service.prices()
                    .forEach(price -> bySize.put(price.size(), price.cents()));
            prices.put(service.id(), bySize);
        }
        return prices;
    }

    private static List<HistorySale> salesOf(long customerId, PetshopAmbient ambient) {
        var pv = ProjectionValues.INSTANCE;
        return SaleRepository.BEAN.get()
                .with(ambient)
                .fetch(new SaleCriteria().withCustomerId(customerId)
                        .withOrderBy(SaleCriteria.OrderBy.MOST_RECENT_FIRST)
                        .withProjection(new Sale()
                                .withId(pv.i64)
                                .withAt(LocalDateTime.MIN)
                                .withStatus(SaleStatus.DRAFT)
                                .withTotal(pv.i32)
                                .withItemCount(pv.i32)
                                .withPayments(pv.singletonList(new SalePayment().withMethod(
                                        PaymentMethod.CASH), null))),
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
}
