package br.com.wdc.petshop.presentation;

/** The names the application keeps in the client's storages. */
public final class StorageKeys {

    /** The token that remembers a sign-in, in the secure persistent storage: the next start resumes the session. */
    public static final String AUTH_TOKEN = "petshop.authToken";

    /**
     * The sections' menu collapsed ({@code "collapsed"}) or not (absent), in the persistent storage: the user's
     * preference, not the screen's identity, so it stays out of the address.
     */
    public static final String MENU = "petshop.menu";

    /** The category editor's graph view ({@code branch} or {@code all}), in the persistent storage. */
    public static final String CATEGORY_GRAPH = "petshop.categories.graph";

    /** The concepts' places in the whole catalog's graph ({@code c1:10,20;c2:30,40}), in the persistent storage. */
    public static final String CATEGORY_PLACES = "petshop.categories.places";

    /**
     * The reader's appearance ({@code theme=dark;density=compact;size=14;family=arial;language=it-IT}), in the persistent
     * storage; absent: the default. The page reads its language before it connects ({@code Appearances}).
     */
    public static final String APPEARANCE = "petshop.appearance";

    private StorageKeys() {
    }
}
