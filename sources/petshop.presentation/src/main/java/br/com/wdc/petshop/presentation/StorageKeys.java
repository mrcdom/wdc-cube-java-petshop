package br.com.wdc.petshop.presentation;

/** The names the application keeps in the client's storages. */
public interface StorageKeys {

    /** The token that remembers a sign-in, in the secure persistent storage: the next start resumes the session. */
    String AUTH_TOKEN = "petshop.authToken";

    /**
     * The sections' menu collapsed ({@code "collapsed"}) or not (absent), in the persistent storage: the user's
     * preference, not the screen's identity, so it stays out of the address.
     */
    String MENU = "petshop.menu";

    /** The category editor's graph view ({@code branch} or {@code all}), in the persistent storage. */
    String CATEGORY_GRAPH = "petshop.categories.graph";

    /** The concepts' places in the whole catalog's graph ({@code c1:10,20;c2:30,40}), in the persistent storage. */
    String CATEGORY_PLACES = "petshop.categories.places";
}
