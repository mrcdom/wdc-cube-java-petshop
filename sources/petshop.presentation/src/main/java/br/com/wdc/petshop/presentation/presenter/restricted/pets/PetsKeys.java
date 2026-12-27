package br.com.wdc.petshop.presentation.presenter.restricted.pets;

import java.util.List;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/**
 * The section {@code pets}: the owner of the list's state (the search, the species, the size, the page and the view),
 * which the list and the record, its children, read and hand back to it ({@link PetsPresenter}).
 */
public class PetsKeys extends RestrictedKeys {

    public static final String PREFIX = "pe";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("pets", PetsPresenter::new);

    /** The species the filter offers. */
    public static final List<String> SPECIES = List.of("dog", "cat", "bird", "rodent", "reptile", "fish");

    /** The list's views: the first is the default, and stays out of the address. */
    public static final List<String> VIEWS = List.of("cards", "grid");

    /** The longest search. */
    public static final int MAX_SEARCH = 80;

    private static final class P {
        static final String SEARCH = PREFIX + "-q";
        static final String SPECIES = PREFIX + "-species";
        static final String SIZE = PREFIX + "-size";
        static final String PAGE = PREFIX + "-page";
        static final String VIEW = PREFIX + "-view";
    }

    private static final class A {
        /** The section, which the list and the record find here. */
        static final String CONCEPT = PREFIX + "-concept";
    }

    public PetsKeys(PetshopApplication app) {
        this(app, null);
    }

    public PetsKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    protected PetsKeys(PetshopApplication app, CubeIntent intent, CubePlace place) {
        super(app, intent, place);
    }

    /** The search, trimmed, up to {@link #MAX_SEARCH} letters; {@code null} for none. */
    public String search() {
        var text = intent().getParameterAsString(P.SEARCH, null);
        if (text == null || text.isBlank()) {
            return null;
        }
        var trimmed = text.trim();
        return trimmed.length() > MAX_SEARCH ? trimmed.substring(0, MAX_SEARCH) : trimmed;
    }

    public PetsKeys withSearch(String search) {
        intent().setParameter(P.SEARCH, search == null || search.isBlank() ? null : search);
        return this;
    }

    /** One of {@link #SPECIES}; {@code null} for every one. */
    public String species() {
        var species = intent().getParameterAsString(P.SPECIES, null);
        return species != null && SPECIES.contains(species) ? species : null;
    }

    public PetsKeys withSpecies(String species) {
        intent().setParameter(P.SPECIES, species);
        return this;
    }

    /** One of the sizes (S, M, L, XL); {@code null} for every one. */
    public String size() {
        var size = intent().getParameterAsString(P.SIZE, null);
        return size != null && PetStructs.SIZES.contains(size) ? size : null;
    }

    public PetsKeys withSize(String size) {
        intent().setParameter(P.SIZE, size);
        return this;
    }

    /** The page, from 1; the first stays out of the address. */
    public int page() {
        var page = intent().getParameterAsInteger(P.PAGE, null);
        return page != null && page > 1 && page <= 100_000 ? page : 1;
    }

    public PetsKeys withPage(int page) {
        intent().setParameter(P.PAGE, page > 1 ? Integer.valueOf(page) : null);
        return this;
    }

    /** One of {@link #VIEWS}. */
    public String view() {
        var view = intent().getParameterAsString(P.VIEW, null);
        return view != null && VIEWS.contains(view) ? view : VIEWS.get(0);
    }

    public PetsKeys withView(String view) {
        intent().setParameter(P.VIEW, view == null || view.equals(VIEWS.get(0)) ? null : view);
        return this;
    }

    /** The section, which its screens read and hand their state back to. */
    public PetsPresenter concept() {
        return (PetsPresenter) intent().getAttribute(A.CONCEPT);
    }

    public PetsKeys withConcept(PetsPresenter concept) {
        intent().setAttribute(A.CONCEPT, concept);
        return this;
    }
}
