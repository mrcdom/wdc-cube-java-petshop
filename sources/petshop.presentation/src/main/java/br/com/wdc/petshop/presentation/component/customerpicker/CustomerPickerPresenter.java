package br.com.wdc.petshop.presentation.component.customerpicker;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

import br.com.wdc.framework.commons.function.ThrowingConsumer;
import br.com.wdc.framework.commons.function.ThrowingRunnable;
import br.com.wdc.framework.cube.AbstractPresenter;
import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.customer.CustomerQuery;
import br.com.wdc.petshop.api.customer.CustomerQuery.CustomerPage;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.component.customerpicker.CustomerPickerScope.CustomerOption;

/**
 * The customer picker. The customer chosen is its owner's state: the owner shows it here ({@link #show}) and is told
 * when the user picks one or clears the choice, inside the picker's event. The search is the picker's: an event with
 * the text typed, answered off the turn ({@link Delivery}), the last one asked winning.
 */
public class CustomerPickerPresenter
        extends ChildPresenter<PetshopApplication, AbstractPresenter<PetshopApplication, ?>, CustomerPickerScope> {

    /** How many customers a search brings. */
    public static final int PAGE_SIZE = 25;

    /** The fewest letters a search takes. */
    public static final int MIN_LETTERS = 2;

    /**
     * What the picker tells its owner. Both the pick and the clearing are required: an owner that missed the clearing
     * would keep, in its state, a customer the field no longer shows.
     *
     * @param onChange told the customer picked
     * @param onClear  told the choice was cleared: the owner takes the customer out of its state
     * @param exclude  a customer not to offer (the customer themselves, when referring); {@code null} answers none
     */
    public record Handlers(ThrowingConsumer<Long> onChange, ThrowingRunnable onClear, Supplier<Long> exclude) {

        public Handlers {
            Objects.requireNonNull(onChange, "onChange");
            Objects.requireNonNull(onClear, "onClear");
            exclude = exclude != null ? exclude : () -> null;
        }
    }

    /** A search's answer, with the text it was for. */
    private record Found(String text, CustomerPage page) {
    }

    private final Handlers handlers;

    /** The customers offered so far, by key: a pick takes its option from here. */
    private final Prop<Map<Long, CustomerOption>> offered = state("offered", Map.of());

    private final Delivery<Found> search = this.<Found>delivery(this::found, this::searchFailed)
            .complementary();

    public CustomerPickerPresenter(AbstractPresenter<PetshopApplication, ?> owner, Handlers handlers) {
        super(owner, new CustomerPickerScope());
        this.handlers = handlers;
        this.scope.onSearch.bind(this::onSearch);
        this.scope.onPick.bind(this::onPick);
        this.scope.onClear.bind(this::onClear);
    }

    /** Shows the customer chosen; {@code null}: none. */
    public void show(CustomerOption selected) {
        this.scope.selected.set(selected);
        if (selected != null && selected.id != null) {
            offer(List.of(selected));
        }
    }

    /** The key of the customer chosen; {@code null}: none. */
    public Long selectedId() {
        var selected = this.scope.selected.get();
        return selected == null ? null : selected.id;
    }

    /** Shown, with no way to change it. */
    public void setReadOnly(boolean readOnly) {
        this.scope.readOnly.set(readOnly);
    }

    /** What is wrong with the choice, under the field; {@code null}: nothing. */
    public void setError(Message message) {
        this.scope.errorMessage.set(message);
    }

    /** {@code options} can be picked from now on, beside those offered before. */
    private void offer(List<CustomerOption> options) {
        var all = new HashMap<>(this.offered.get());
        options.forEach(option -> all.put(option.id, option));
        this.offered.set(all);
    }

    private void onSearch(String typed) {
        var text = typed == null ? "" : typed.trim();
        if (text.length() < MIN_LETTERS) {
            this.search.cancel();
            this.scope.loading.set(false);
            this.scope.searched.set(text);
            this.scope.options.set(List.of());
            return;
        }
        this.scope.loading.set(true);
        this.search.start(() -> new Found(text, this.app.actions()
                .run(new CustomerQuery()
                        .withSearch(text)
                        .withSize(PAGE_SIZE))
                .page()));
    }

    private void found(Found found) {
        var exclude = this.handlers.exclude()
                .get();
        var options = found.page()
                .items()
                .stream()
                .filter(row -> !Objects.equals(row.id(), exclude))
                .map(row -> new CustomerOption(row.id(), row.name(), row.cpf() == null ? "" : row.cpf(), row
                        .phones()
                        .isEmpty() ? ""
                                : row.phones()
                                        .getFirst()))
                .toList();
        offer(options);
        this.scope.options.set(options);
        this.scope.searched.set(found.text());
        this.scope.loading.set(false);
    }

    private void searchFailed(Exception caught) {
        this.scope.loading.set(false);
        // unexpected: alerted as an action's failure is
        onActionFailure(caught);
    }

    private void onPick(Long customerId) throws Exception {
        var option = customerId == null ? null : this.offered.get()
                .get(customerId);
        if (option == null || Objects.equals(option.id, selectedId())) {
            return;
        }
        this.scope.selected.set(option);
        this.scope.errorMessage.set(null);
        this.handlers.onChange()
                .acceptThrows(customerId);
    }

    private void onClear() throws Exception {
        if (this.scope.selected.get() == null) {
            return;
        }
        this.scope.selected.set(null);
        this.handlers.onClear()
                .runThrows();
    }
}
