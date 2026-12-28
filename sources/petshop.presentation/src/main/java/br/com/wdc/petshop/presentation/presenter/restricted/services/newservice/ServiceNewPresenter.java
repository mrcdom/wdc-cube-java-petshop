package br.com.wdc.petshop.presentation.presenter.restricted.services.newservice;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.service.ServiceCategoryQuery;
import br.com.wdc.petshop.api.service.ServiceCreate;
import br.com.wdc.petshop.api.service.ServiceStructs.CategoryRow;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceCategory;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceFields;
import br.com.wdc.petshop.api.service.ServiceStructs.SizePrice;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.MoneyText;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.services.ServicesKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.services.ServicesPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.services.newservice.ServiceNewScope.CategoryChoice;

/**
 * A new service, in a dialog over the price table: the categories the table read (or read here, when an address opens
 * the dialog first), the fields checked as typed (the duration at once, the rest once a save is tried). Saved, it
 * tells the table and closes in place of itself; closed, it tells nobody.
 */
public class ServiceNewPresenter extends AbstractCubePresenter<PetshopApplication, ServiceNewScope> {

    /** The longest name. */
    public static final int MAX_NAME = 60;

    /** The modal layer, from the level above on each trip: the release takes the dialog away. */
    private ScopeSlot modalSlot;

    private ServicesPresenter owner;

    private final Delivery<List<CategoryRow>> categories = this.<List<CategoryRow>>delivery(this::categoriesLoaded,
            this::categoriesFailed);

    public ServiceNewPresenter(PetshopApplication app) {
        super(app, new ServiceNewScope());
        var s = this.scope;
        s.onSyncName.bind(this::onSyncName);
        s.onCategory.bind(this::onCategory);
        s.onSyncMinutes.bind(this::onSyncMinutes);
        s.onSyncPrice.bind(this::onSyncPrice);
        s.onSave.bind(this::onSave);
        s.onClose.bind(this::onClose);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new ServiceNewKeys(this.app, intent);
        this.owner = new ServicesKeys(this.app, intent).owner();
        if (initialization) {
            var known = this.owner == null ? List.<CategoryRow>of() : this.owner.categories();
            if (known.isEmpty()) {
                this.categories.start(() -> this.app.actions()
                        .run(new ServiceCategoryQuery())
                        .categories());
            } else {
                categoriesLoaded(known);
            }
        }
        this.modalSlot = keys.modalSlot();
        this.modalSlot.setScope(this.scope);
        return true;
    }

    /** Only while the layer still shows this dialog: from one dialog to another, the next one holds it already. */
    @Override
    public void release() {
        if (this.modalSlot != null && this.app.getRootScope().modal.get() == this.scope) {
            this.modalSlot.setScope(null);
        }
        super.release();
    }

    private void onSyncName(String typed) {
        var text = typed == null ? "" : typed;
        if (text.length() > MAX_NAME) {
            this.scope.name.set(text.substring(0, MAX_NAME));
        } else {
            this.scope.name.setSilently(text);
        }
        check();
    }

    private void onCategory(ServiceCategory category) {
        var chosen = this.scope.categories.get()
                .stream()
                .filter(choice -> choice.id == category)
                .findFirst();
        this.scope.category.set(chosen.map(choice -> choice.id)
                .orElse(null));
        check();
    }

    private void onSyncMinutes(String typed) {
        this.scope.minutes.setSilently(typed == null ? "" : typed);
        check();
    }

    private void onSyncPrice(AnimalSize size, String typed) {
        var index = ServicesPresenter.SIZES.indexOf(size);
        if (index < 0) {
            return;
        }
        var prices = new ArrayList<>(this.scope.prices.get());
        prices.set(index, typed == null ? "" : typed);
        this.scope.prices.setSilently(List.copyOf(prices));
        check();
    }

    /** Saved: the table is told, and the dialog closes in place of itself. */
    private void onSave() {
        var s = this.scope;
        s.submitted.set(true);
        if (!check()) {
            return;
        }
        s.failure.set(null);
        var prices = new ArrayList<SizePrice>();
        for (var i = 0; i < ServicesPresenter.SIZES.size(); i++) {
            prices.add(new SizePrice(ServicesPresenter.SIZES.get(i), MoneyText.centsOf(s.prices.get()
                    .get(i))));
        }
        try {
            this.app.actions()
                    .run(new ServiceCreate().withFields(new ServiceFields(s.category.get(), s.name.get()
                            .trim(), minutesOf(s.minutes.get()), List.copyOf(prices), null)));
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            s.failure.set(ApiErrorMessages.of(refused));
            return;
        }
        if (this.owner != null) {
            this.owner.refresh();
        }
        new ServicesKeys(this.app).flipReplacing();
    }

    /** Back to the table, as it is: nothing changed, nobody told. */
    private void onClose() {
        new ServicesKeys(this.app).flipReplacing();
    }

    private void categoriesLoaded(List<CategoryRow> rows) {
        this.scope.categories.set(rows.stream()
                .map(row -> new CategoryChoice(row.id(), row.color()))
                .toList());
    }

    private void categoriesFailed(Exception caught) {
        this.scope.failure.set(caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                : Messages.servicesFormCategoriesFailed());
    }

    /** What is wrong, shown (the duration at once, the rest once a save was tried); whether nothing is. */
    private boolean check() {
        var s = this.scope;
        var submitted = Boolean.TRUE.equals(s.submitted.get());
        var nameMissing = s.name.get()
                .isBlank();
        var categoryMissing = s.category.get() == null;
        var minutes = minutesOf(s.minutes.get());
        var minutesWrong = minutes == null || minutes < ServicesPresenter.MIN_MINUTES
                || minutes > ServicesPresenter.MAX_MINUTES;
        var wrongPrices = new ArrayList<AnimalSize>();
        for (var i = 0; i < ServicesPresenter.SIZES.size(); i++) {
            var cents = MoneyText.centsOf(s.prices.get()
                    .get(i));
            if (cents == null || cents < 0) {
                wrongPrices.add(ServicesPresenter.SIZES.get(i));
            }
        }
        s.nameError.set(submitted && nameMissing ? Messages.servicesFormNameRequired() : null);
        s.categoryError.set(submitted && categoryMissing ? Messages.servicesFormCategoryRequired() : null);
        s.minutesError.set(minutesWrong ? Messages.servicesFormMinutesError() : null);
        s.priceErrors.set(submitted ? List.copyOf(wrongPrices) : List.of());
        return !nameMissing && !categoryMissing && !minutesWrong && wrongPrices.isEmpty();
    }

    /** The whole minutes typed; {@code null} when not a number. */
    static Integer minutesOf(String typed) {
        try {
            return new BigDecimal(typed == null ? "" : typed.trim()).setScale(0, RoundingMode.UNNECESSARY)
                    .intValueExact();
        } catch (ArithmeticException | NumberFormatException wrong) {
            return null;
        }
    }
}
