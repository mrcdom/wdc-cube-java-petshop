package br.com.wdc.petshop.presentation.presenter.restricted.customers.detail;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.petshop.api.customer.CustomerHistoryGet;
import br.com.wdc.petshop.api.customer.CustomerHistoryGet.CustomerHistory;
import br.com.wdc.petshop.api.customer.CustomerHistoryGet.HistorySale;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleStatus;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitStatus;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.IsoTimes;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerHistoryTabScope.HistoryEvent;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerHistoryTabScope.HistoryKind;

/**
 * The record's History tab: the visits and the purchases, joined, the most recent first; the paid purchases' sum, and
 * the visits that already took place (the schedule holds those of the weeks to come too).
 */
public class CustomerHistoryTabPresenter
        extends ChildPresenter<PetshopApplication, CustomerDetailPresenter, CustomerHistoryTabScope>
        implements CustomerTab {

    private final Delivery<CustomerHistory> load = this.<CustomerHistory>delivery(this::loaded, this::loadFailed)
            .complementary();

    public CustomerHistoryTabPresenter(CustomerDetailPresenter owner) {
        super(owner, new CustomerHistoryTabScope());
        this.scope.onRetry.bind(this::onRetry);
    }

    @Override
    public void enter(boolean created) {
        if (created) {
            reload();
        }
    }

    @Override
    public void showCustomer(CustomerRow row) {
        // the history comes in a load of its own
    }

    private void onRetry() {
        reload();
    }

    private void reload() {
        var customerId = this.owner.customerId();
        if (customerId == null) {
            return;
        }
        this.scope.loading.set(true);
        this.load.start(() -> this.app.actions()
                .run(new CustomerHistoryGet().withCustomerId(customerId))
                .history());
    }

    private void loaded(CustomerHistory history) {
        var s = this.scope;
        s.loading.set(false);
        s.error.clear();
        s.events.set(eventsOf(history));
        s.spent.set(history.sales()
                .stream()
                .filter(sale -> sale.status() == SaleStatus.PAID)
                .mapToInt(HistorySale::total)
                .sum());
        var now = LocalDateTime.now(this.app.clock());
        var done = history.visits()
                .stream()
                .filter(visit -> visit.status() != VisitStatus.CANCELLED && !IsoTimes.moment(visit.start())
                        .isAfter(now))
                .toList();
        s.visitCount.set(done.size());
        s.lastVisit.set(done.isEmpty() ? null
                : done.get(0)
                        .start());
    }

    private void loadFailed(Exception caught) {
        this.scope.loading.set(false);
        this.scope.error.set(1, Messages.customersHistoryLoadFailed(ApiErrorMessages.reasonOf(caught)));
    }

    /**
     * The visits and the purchases in one list, the most recent first (a visit before a purchase of the same minute).
     */
    static List<HistoryEvent> eventsOf(CustomerHistory history) {
        var events = new ArrayList<HistoryEvent>();
        for (var visit : history.visits()) {
            events.add(new HistoryEvent("a" + visit.id(), visit.start(), HistoryKind.VISIT, visit.petName(), visit
                    .serviceNames(), visit.professionalName(), 0, List.of(), visit.status(), null, visit.price()));
        }
        for (var sale : history.sales()) {
            events.add(new HistoryEvent("v" + sale.id(), sale.at(), HistoryKind.SALE, "", List.of(), "",
                    sale.itemCount(), sale
                            .methods(),
                    null, sale.status(), sale.total()));
        }
        // stable: each list comes in its own order already
        events.sort(Comparator.comparing((HistoryEvent event) -> IsoTimes.moment(event.at))
                .reversed());
        return List.copyOf(events);
    }
}
