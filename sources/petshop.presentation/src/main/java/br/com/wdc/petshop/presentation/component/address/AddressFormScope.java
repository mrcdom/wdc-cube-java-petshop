package br.com.wdc.petshop.presentation.component.address;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.FieldProp;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.MarkedField;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/**
 * What the address form draws ({@link AddressFormPresenter}): the CEP and the parts of the address, the city and state
 * the CEP gives, and what is wrong with them. Each part is a form field (framework ADR 0126) that comes back as it is
 * typed, the presenter keeping it within its length; the owner reads the address when it saves.
 */
public class AddressFormScope extends Scope {

    public static final String CLASS_ID = "2f8d16a4e0b9";

    /** The longest complement: the view counts its letters against it. */
    public static final int COMPLEMENT_MAX = 80;

    /** The CEP, digits only. */
    public final MarkedField<String, Message> cep = markedLiveField(1, FormParam.asString("cep"), "");

    public final MarkedField<String, Message> street = markedLiveField(2, FormParam.asString("street"), "");

    public final MarkedField<String, Message> number = markedLiveField(3, FormParam.asString("number"), "");

    public final FieldProp<String> complement = liveField(4, FormParam.asString("complement"), "");

    public final FieldProp<String> district = liveField(5, FormParam.asString("district"), "");

    /** The city and the state the CEP gives (read only). */
    public final Prop<String> city = prop("city", "");

    public final Prop<String> state = prop("state", "");

    /** The CEP is being looked up. */
    public final Prop<Boolean> looking = prop("looking", false);

    public final Prop<Integer> complementMax = prop("complementMax", COMPLEMENT_MAX);

    /** Shown, with no way to change it. */
    public final Prop<Boolean> readOnly = prop("readOnly", false);

    /** Looks the CEP's address up again (the user asked). */
    public final Event onLookup = event(6);
}
