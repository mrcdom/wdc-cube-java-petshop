package br.com.wdc.petshop.presentation.presenter.restricted.customers.detail;

import java.util.List;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.presentation.presenter.restricted.structs.PetCard;

/** The record's Pets tab: the customer's pets as cards, by name; each opens its record, inside the customer's. */
public class CustomerPetsTabScope extends Scope {

    public static final String CLASS_ID = "2d8f6b1a9e53";

    public final Prop<List<PetCard>> pets = prop("pets", List.of());

    public final Prop<Boolean> loading = prop("loading", false);

    public final ErrorProp<Message> error = errorProp("error");

    /** The profile registers pets. */
    public final Prop<Boolean> canCreate = prop("canCreate", false);

    public final Event onRetry = event(1);

    /** Registers a pet for the customer. */
    public final Event onNew = event(2);

    /** Opens a pet's record. */
    public final EventOf<Long> onOpen = eventOf(3, FormParam.asLong("p.petId"));
}
