package br.com.wdc.petshop.presentation.component.periodpicker;

import java.util.Arrays;
import java.util.List;

import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/**
 * What the period picker draws ({@link PeriodPickerPresenter}): the period shown, the ones its owner accepts, and a
 * caption. The view words each period by its code ({@code components.period.<name>}).
 */
public class PeriodPickerScope extends Scope {

    public static final String CLASS_ID = "c4e19a7b3d52";

    /** The code of the period shown ({@link Period#code}); empty before the owner shows one. */
    public final Prop<String> period = prop("");

    /** The title above the box; {@code null}: none. */
    public final Prop<Message> caption = prop();

    /** The codes of the periods the owner accepts, in the picker's order. */
    public final Prop<List<String>> options = prop(Arrays.stream(Period.values())
            .map(Period::code)
            .toList());

    /** The user picked a period, by its code. */
    public final EventOf<String> onPick = eventOf(1, FormParam.asString("p.period"));
}
