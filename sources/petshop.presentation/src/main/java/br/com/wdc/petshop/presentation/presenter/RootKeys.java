package br.com.wdc.petshop.presentation.presenter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubeKeys;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.presentation.PetshopApplication;

/**
 * The names a place reads from and writes to the intent, typed (framework {@code CubeKeys}). Each place has one keys
 * class, which declares the place and alone knows its names; a name starts with the class's two-letter prefix, unique
 * in the application. Navigating starts from the state ({@code new XxxKeys(app).flip()}); redirecting inside
 * {@code applyParameters} uses the intent in transit ({@code new XxxKeys(app, intent).flip()}).
 *
 * <p>
 * The root's names are the composition slots, the only ones reused on purpose: each level shows its scope in the slot
 * it got ({@link #showInParent}) and offers its own, under the same name, to the level below ({@link #withParentSlot});
 * a dialog place shows its scope over the screen ({@link #modalSlot}).
 * </p>
 */
public class RootKeys extends CubeKeys<PetshopApplication> {

    public static final String PREFIX = "rt";

    public static final CubePlace PLACE = CubePlace.root("root", RootPresenter::new);

    private static final class A {
        /** Where the level below shows its scope; each level republishes it for the next. */
        static final String PARENT_SLOT = PREFIX + "-parent-slot";
        /** Where a dialog place shows its scope: the root's modal layer, over the screen. */
        static final String MODAL_SLOT = PREFIX + "-modal-slot";
    }

    public RootKeys(PetshopApplication app) {
        this(app, null);
    }

    public RootKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    protected RootKeys(PetshopApplication app, CubeIntent intent, CubePlace place) {
        super(app, intent, place);
    }

    /** Shows {@code scope} in the slot the level above offered; fails, naming the place, when none did. */
    public void showInParent(Scope scope) {
        intent().showScope(A.PARENT_SLOT, scope, place());
    }

    /** Offers the level below where to show its scope. */
    public RootKeys withParentSlot(ScopeSlot slot) {
        intent().setScopeSlot(A.PARENT_SLOT, slot);
        return this;
    }

    /** The modal layer: where a dialog place shows its scope, and takes it away when it leaves. */
    public ScopeSlot modalSlot() {
        return intent().getScopeSlot(A.MODAL_SLOT);
    }

    /** Offers the modal layer to every level below. */
    public RootKeys withModalSlot(ScopeSlot slot) {
        intent().setScopeSlot(A.MODAL_SLOT, slot);
        return this;
    }

    /**
     * The terms of an order a screen was handed, as the address reads them ({@code CubeIntent.getParameterAsSort}): a
     * field once, at most {@code max}.
     */
    public static <F extends Enum<F>> List<SortTerm<F>> sortOf(List<SortTerm<F>> terms, int max) {
        var kept = new ArrayList<SortTerm<F>>();
        var seen = new HashSet<F>();
        for (var term : terms == null ? List.<SortTerm<F>>of() : terms) {
            if (kept.size() < max && seen.add(term.field())) {
                kept.add(term);
            }
        }
        return List.copyOf(kept);
    }
}
