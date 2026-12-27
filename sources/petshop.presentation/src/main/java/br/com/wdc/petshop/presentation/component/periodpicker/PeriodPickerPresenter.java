package br.com.wdc.petshop.presentation.component.periodpicker;

import java.util.Arrays;
import java.util.List;

import br.com.wdc.framework.commons.function.ThrowingConsumer;
import br.com.wdc.framework.cube.AbstractPresenter;
import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.presentation.PetshopApplication;

/**
 * The period picker. The period is its owner's state: the owner reads it from the address, shows it here
 * ({@link #show}), and is told the user's choice ({@code onChange}), inside the picker's event; it changes its own
 * state, shows it again and publishes the address.
 */
public class PeriodPickerPresenter
        extends ChildPresenter<PetshopApplication, AbstractPresenter<PetshopApplication, ?>, PeriodPickerScope> {

    private final ThrowingConsumer<Period> onChange;

    private final List<Period> allowed;

    /** Every period accepted. */
    public PeriodPickerPresenter(AbstractPresenter<PetshopApplication, ?> owner, ThrowingConsumer<Period> onChange) {
        this(owner, onChange, Arrays.asList(Period.values()));
    }

    /**
     * @param onChange told the user's choice: a period accepted, other than the one shown
     * @param allowed  the periods the owner accepts, in the picker's order
     */
    public PeriodPickerPresenter(AbstractPresenter<PetshopApplication, ?> owner, ThrowingConsumer<Period> onChange,
            List<Period> allowed) {
        super(owner, new PeriodPickerScope());
        this.onChange = onChange;
        this.allowed = List.copyOf(allowed);
        this.scope.options.set(this.allowed.stream()
                .map(Period::code)
                .toList());
        this.scope.onPick.bind(this::onPick);
    }

    /** Shows {@code period}; {@code null}: none. */
    public void show(Period period) {
        this.scope.period.set(period == null ? "" : period.code());
    }

    /** The period shown; {@code null} before the owner shows one. */
    public Period period() {
        return Period.of(this.scope.period.get());
    }

    /** The title above the box; {@code null}: none. */
    public void setCaption(Message caption) {
        this.scope.caption.set(caption);
    }

    private void onPick(String code) throws Exception {
        var period = Period.of(code);
        if (period != null && this.allowed.contains(period) && period != period()) {
            this.onChange.acceptThrows(period);
        }
    }
}
