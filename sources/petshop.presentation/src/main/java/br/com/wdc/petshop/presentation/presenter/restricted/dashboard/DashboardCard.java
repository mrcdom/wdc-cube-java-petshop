package br.com.wdc.petshop.presentation.presenter.restricted.dashboard;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.report.DashboardGet.Dashboard;
import br.com.wdc.petshop.api.report.DashboardGet.TopProduct;
import br.com.wdc.petshop.presentation.IsoTimes;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.component.periodpicker.Period;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.editor.CampaignEditorKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.dashboard.CampaignsCardScope.BannerItem;
import br.com.wdc.petshop.presentation.presenter.restricted.dashboard.ProductsCardScope.ProductItem;
import br.com.wdc.petshop.presentation.presenter.restricted.dashboard.SalesCardScope.Day;
import br.com.wdc.petshop.presentation.presenter.restricted.dashboard.ScheduleCardScope.NextVisit;
import br.com.wdc.petshop.presentation.presenter.restricted.products.detail.ProductDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.sales.SalesKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.ScheduleKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.visit.ScheduleVisitKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockKeys;

/**
 * A card of the dashboard: a child of {@link DashboardPresenter}, one per kind. The owner makes, arranges and releases
 * them; the figures come in one request of the owner, which hands them to each card ({@link #show}). A card has no
 * parameters of its own: which cards and their order are the owner's.
 *
 * @param <S> its scope
 */
abstract class DashboardCard<S extends Scope> extends ChildPresenter<PetshopApplication, DashboardPresenter, S> {

    /** The frame every card's scope has. */
    record Frame(Prop<Boolean> first, Prop<Boolean> last, Prop<Boolean> loading, Event onMoveUp, Event onMoveDown,
            Event onRemove) {
    }

    final DashboardCardKind id;

    final Frame frame;

    protected DashboardCard(DashboardPresenter owner, DashboardCardKind id, S scope, Frame frame) {
        super(owner, scope);
        this.id = id;
        this.frame = frame;
        frame.onMoveUp()
                .bind(this::onMoveUp);
        frame.onMoveDown()
                .bind(this::onMoveDown);
        frame.onRemove()
                .bind(this::onRemove);
    }

    private void onMoveUp() {
        this.owner.move(this.id, -1);
    }

    private void onMoveDown() {
        this.owner.move(this.id, 1);
    }

    private void onRemove() {
        this.owner.remove(this.id);
    }

    /** Shows the figures. */
    void show(Dashboard data, Period period) {
        this.frame.loading()
                .set(false);
        fill(data, period);
    }

    protected abstract void fill(Dashboard data, Period period);

    /** The card of a kind. */
    // each kind is a card over a scope of its own: no one type serves them all
    @SuppressWarnings("java:S1452")
    static DashboardCard<?> of(DashboardCardKind id, DashboardPresenter owner) {
        return switch (id) {
        case SCHEDULE -> new Schedule(owner);
        case SALES -> new Sales(owner);
        case GOALS -> new Goal(owner);
        case CAMPAIGNS -> new Campaigns(owner);
        case PRODUCTS -> new Products(owner);
        case ALERTS -> new Alerts(owner);
        };
    }

    /** Today's visits. */
    static final class Schedule extends DashboardCard<ScheduleCardScope> {

        Schedule(DashboardPresenter owner) {
            this(owner, new ScheduleCardScope());
        }

        private Schedule(DashboardPresenter owner, ScheduleCardScope s) {
            super(owner, DashboardCardKind.SCHEDULE, s,
                    new Frame(s.first, s.last, s.loading, s.onMoveUp, s.onMoveDown, s.onRemove));
            s.onOpenSchedule.bind(this::onOpenSchedule);
            s.onOpenVisit.bind(this::onOpenVisit);
        }

        private void onOpenSchedule() {
            new ScheduleKeys(this.app).flip();
        }

        private void onOpenVisit(Long visitId) {
            if (visitId != null) {
                new ScheduleVisitKeys(this.app).withVisit(visitId)
                        .flip();
            }

        }

        @Override
        protected void fill(Dashboard data, Period period) {
            var s = this.scope;
            s.today.set(IsoTimes.day(data.date()));
            s.total.set(data.visits()
                    .total());
            s.done.set(data.visits()
                    .done());
            s.inProgress.set(data.visits()
                    .inProgress());
            s.upcoming.set(data.visits()
                    .upcoming());
            s.cancelled.set(data.visits()
                    .cancelled());
            s.occupancy.set(data.occupancy());
            s.next.set(data.next()
                    .stream()
                    .map(visit -> new NextVisit(visit.id(), visit.start(), visit.petName(), visit.customerName(), visit
                            .serviceNames(), visit.professionalName(), visit.color()))
                    .toList());
        }
    }

    /** The revenue. */
    static final class Sales extends DashboardCard<SalesCardScope> {

        Sales(DashboardPresenter owner) {
            this(owner, new SalesCardScope());
        }

        private Sales(DashboardPresenter owner, SalesCardScope s) {
            super(owner, DashboardCardKind.SALES, s,
                    new Frame(s.first, s.last, s.loading, s.onMoveUp, s.onMoveDown, s.onRemove));
            s.onOpenSales.bind(this::onOpenSales);
        }

        private void onOpenSales() {
            new SalesKeys(this.app).flip();
        }

        @Override
        protected void fill(Dashboard data, Period period) {
            var s = this.scope;
            s.revenue.set(data.sales()
                    .revenue());
            s.ticket.set(data.sales()
                    .ticket());
            s.count.set(data.sales()
                    .count());
            s.period.set(period);
            s.daily.set(data.daily()
                    .stream()
                    .map(day -> new Day(day.date(), day.revenue(), day.count()))
                    .toList());
        }
    }

    /** The month's goal. */
    static final class Goal extends DashboardCard<GoalCardScope> {

        Goal(DashboardPresenter owner) {
            this(owner, new GoalCardScope());
        }

        private Goal(DashboardPresenter owner, GoalCardScope s) {
            super(owner, DashboardCardKind.GOALS, s,
                    new Frame(s.first, s.last, s.loading, s.onMoveUp, s.onMoveDown, s.onRemove));
        }

        @Override
        protected void fill(Dashboard data, Period period) {
            this.scope.monthly.set(data.goal()
                    .monthly());
            this.scope.achieved.set(data.goal()
                    .achieved());
        }
    }

    /** The campaigns on air. */
    static final class Campaigns extends DashboardCard<CampaignsCardScope> {

        Campaigns(DashboardPresenter owner) {
            this(owner, new CampaignsCardScope());
        }

        private Campaigns(DashboardPresenter owner, CampaignsCardScope s) {
            super(owner, DashboardCardKind.CAMPAIGNS, s,
                    new Frame(s.first, s.last, s.loading, s.onMoveUp, s.onMoveDown, s.onRemove));
            s.onOpenCampaign.bind(this::onOpenCampaign);
        }

        private void onOpenCampaign(Long campaignId) {
            new CampaignEditorKeys(this.app).withCampaign(campaignId)
                    .flip();
        }

        @Override
        protected void fill(Dashboard data, Period period) {
            var pictures = this.app.pictures();
            this.scope.banners.set(data.campaigns()
                    .stream()
                    // a banner of the newest on air: its file, or drawn when its key names none
                    .map(banner -> new BannerItem(banner.id(), banner.title(), pictures.campaignBanner(banner.id(),
                            banner.banner())))
                    .toList());
        }
    }

    /** The best sellers, as a cloud: the more sold, the larger. */
    static final class Products extends DashboardCard<ProductsCardScope> {

        /** The products the cloud shows. */
        static final int CLOUD = 12;

        Products(DashboardPresenter owner) {
            this(owner, new ProductsCardScope());
        }

        private Products(DashboardPresenter owner, ProductsCardScope s) {
            super(owner, DashboardCardKind.PRODUCTS, s,
                    new Frame(s.first, s.last, s.loading, s.onMoveUp, s.onMoveDown, s.onRemove));
            s.onOpenProduct.bind(this::onOpenProduct);
        }

        private void onOpenProduct(Long productId) {
            if (productId != null) {
                new ProductDetailKeys(this.app).withProduct(productId)
                        .flip();
            }

        }

        @Override
        protected void fill(Dashboard data, Period period) {
            var top = data.topProducts()
                    .stream()
                    .limit(CLOUD)
                    .toList();
            var max = Math.max(1, top.stream()
                    .mapToLong(TopProduct::quantity)
                    .max()
                    .orElse(1));
            var min = Math.min(max, top.stream()
                    .mapToLong(TopProduct::quantity)
                    .min()
                    .orElse(max));
            // two products of one line (variants): the line does not tell them apart, the name does
            Map<String, Integer> lines = new HashMap<>();
            top.forEach(product -> lines.merge(product.shortName(), 1, Integer::sum));
            List<ProductItem> items = top.stream()
                    .map(product -> new ProductItem(product.id(), product.name(), lines.get(product.shortName()) == 1
                            ? product.shortName()
                            : product.name(), product.quantity(), product.revenue(),
                            max == min ? 3
                                    : 1 + (int) Math.round((product.quantity() - min) * 4.0 / (max - min))))
                    .toList();
            this.scope.products.set(items);
        }
    }

    /** The stock's alerts. */
    static final class Alerts extends DashboardCard<AlertsCardScope> {

        Alerts(DashboardPresenter owner) {
            this(owner, new AlertsCardScope());
        }

        private Alerts(DashboardPresenter owner, AlertsCardScope s) {
            super(owner, DashboardCardKind.ALERTS, s,
                    new Frame(s.first, s.last, s.loading, s.onMoveUp, s.onMoveDown, s.onRemove));
            s.onOpenStock.bind(this::onOpenStock);
        }

        private void onOpenStock() {
            new StockKeys(this.app).withAlerts(true)
                    .flip();
        }

        @Override
        protected void fill(Dashboard data, Period period) {
            this.scope.lowStock.set(data.alerts()
                    .lowStock());
            this.scope.expiring.set(data.alerts()
                    .expiring());
        }
    }
}
