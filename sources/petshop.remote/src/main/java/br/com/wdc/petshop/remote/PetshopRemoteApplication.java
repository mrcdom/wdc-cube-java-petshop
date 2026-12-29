package br.com.wdc.petshop.remote;

import br.com.wdc.framework.cube.remote.RemoteAppSecurity;
import br.com.wdc.framework.cube.remote.RemoteApplication;
import br.com.wdc.framework.cube.remote.RemoteApplicationSupport;
import br.com.wdc.framework.cube.remote.RemoteHosting;
import br.com.wdc.petshop.api.impl.PetshopApiImpls;
import br.com.wdc.petshop.presentation.PetshopApplication;

/**
 * The pet shop's application for a view in the browser: its presenters run here, and the view reaches them over the
 * WebSocket (framework ADR 0106). It runs the pet shop's actions in this process.
 */
public class PetshopRemoteApplication extends PetshopApplication implements RemoteApplication {

    // made once at the start and never changed: volatile publishes it to every connection's thread
    @SuppressWarnings("java:S3077")
    private static volatile RemoteHosting<PetshopRemoteApplication> hosting;

    /** Makes the hosting of the remote views, signed and ciphered with {@code security}. Once, at the start. */
    public static RemoteHosting<PetshopRemoteApplication> initialize(RemoteAppSecurity security) {
        hosting = new RemoteHosting<>(security, PetshopRemoteApplication::new);
        return hosting;
    }

    /** The hosting, once {@link #initialize} ran; {@code null} before. */
    public static RemoteHosting<PetshopRemoteApplication> hosting() {
        return hosting;
    }

    private final RemoteApplicationSupport support;

    PetshopRemoteApplication(String id) {
        super(PetshopApiImpls::actions);
        this.support = hosting.attach(this, id);
        this.useHost(this.support.clientHost());
    }

    @Override
    public RemoteApplicationSupport getRemote() {
        return this.support;
    }

    /** A signed-in user's session waits for its client to reconnect, until it expires. */
    @Override
    public boolean keepsSessionWithoutConnection() {
        return this.user() != null;
    }

    /** Once, whatever comes to it first: the presenters, the session with them, then the registry. */
    @Override
    public void release() {
        hosting.release(this, super::release);
    }

    /**
     * The sessions of {@code userId} were ended: if that is the user here and they changed, they are signed out. As an
     * action of this application, after the one in progress.
     */
    public void signOutUser(long userId) {
        this.support.runAsAction(() -> {
            var user = this.user();
            if (user != null && user.id() != null && user.id() == userId) {
                this.getRootPresenter()
                        .signOutIfChanged();
            }
        });
    }

    /** Notices may have been missed: the user here is checked against what they signed in as. */
    public void signOutUserIfChanged() {
        this.support.runAsAction(() -> {
            if (this.user() != null) {
                this.getRootPresenter()
                        .signOutIfChanged();
            }
        });
    }
}
