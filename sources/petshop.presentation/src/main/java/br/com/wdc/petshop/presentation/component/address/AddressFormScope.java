package br.com.wdc.petshop.presentation.component.address;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/**
 * What the address form draws ({@link AddressFormPresenter}): the CEP and the parts of the address, the city and state
 * the CEP gives, and what is wrong with them. What the user types comes back as it is typed, field by field (silent
 * events): the owner reads the address when it saves.
 */
public class AddressFormScope extends Scope {

    public static final String CLASS_ID = "2f8d16a4e0b9";

    /** The longest complement: the view counts its letters against it. */
    public static final int COMPLEMENT_MAX = 80;

    /** The CEP, digits only. */
    public final Prop<String> cep = prop("");

    public final Prop<String> street = prop("");

    public final Prop<String> number = prop("");

    public final Prop<String> complement = prop("");

    public final Prop<String> district = prop("");

    /** The city and the state the CEP gives (read only). */
    public final Prop<String> city = prop("");

    public final Prop<String> state = prop("");

    /** The CEP is being looked up. */
    public final Prop<Boolean> looking = prop(false);

    public final Prop<Integer> complementMax = prop(COMPLEMENT_MAX);

    /** Shown, with no way to change it. */
    public final Prop<Boolean> readOnly = prop(false);

    /** What is wrong with the CEP; {@code null}: nothing. */
    public final Prop<Message> cepError = prop();

    /** What is wrong with the street (missing, with a CEP), once the owner tried to save. */
    public final Prop<Message> streetError = prop();

    /** What is wrong with the number (missing, with a street), once the owner tried to save. */
    public final Prop<Message> numberError = prop();

    /** What the user types in each field, as they type it. A complete CEP looks the address up. */
    public final EventOf<String> onSyncCep = silentEventOf(1, FormParam.asString("p.cep"));

    public final EventOf<String> onSyncStreet = silentEventOf(2, FormParam.asString("p.street"));

    public final EventOf<String> onSyncNumber = silentEventOf(3, FormParam.asString("p.number"));

    public final EventOf<String> onSyncComplement = silentEventOf(4, FormParam.asString("p.complement"));

    public final EventOf<String> onSyncDistrict = silentEventOf(5, FormParam.asString("p.district"));

    /** Looks the CEP's address up again (the user asked). */
    public final Event onLookup = event(6);
}
