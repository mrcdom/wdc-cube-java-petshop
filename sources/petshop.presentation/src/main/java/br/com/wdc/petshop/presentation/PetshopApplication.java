package br.com.wdc.petshop.presentation;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.session.SessionStructs.SessionUser;
import br.com.wdc.framework.commons.lang.Spaces;
import br.com.wdc.framework.commons.log.Log;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.framework.cube.Dialogs;
import br.com.wdc.framework.cube.session.SessionApplication;
import br.com.wdc.petshop.api.pet.SpeciesQuery;
import br.com.wdc.petshop.api.pet.SpeciesQuery.SpeciesRow;
import br.com.wdc.petshop.api.profile.ProfileQuery;
import br.com.wdc.petshop.api.profile.ProfileQuery.Profile;
import br.com.wdc.petshop.api.user.UserStructs;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.i18n.PetshopMessages;
import br.com.wdc.petshop.presentation.component.picture.Pictures;
import br.com.wdc.petshop.presentation.presenter.RootKeys;
import br.com.wdc.petshop.presentation.presenter.RootPresenter;
import br.com.wdc.petshop.presentation.presenter.RootScope;
import br.com.wdc.petshop.presentation.presenter.account.AccountKeys;
import br.com.wdc.petshop.presentation.presenter.account.forgot.ForgotPasswordKeys;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.breeds.BreedsKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.CampaignsKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.editor.CampaignEditorKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.CashKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.closing.CashClosingKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.withdrawal.CashWithdrawalKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.CustomersKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.delete.CustomerDeleteKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.pet.CustomerPetKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.list.CustomerListKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.list.newcustomer.CustomerNewKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.dashboard.DashboardKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.PetsKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.detail.PetDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.list.PetListKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.PosKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.payment.PosPaymentKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.receipt.PosReceiptKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.products.ProductsKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.products.categories.ProductCategoriesKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.products.detail.ProductDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.ProductListKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.importing.ProductImportKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.ReportsKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.sales.SalesKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.sales.detail.SaleDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.ScheduleKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.newvisit.ScheduleNewKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.visit.ScheduleVisitKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.services.ServicesKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.services.newservice.ServiceNewKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.settings.SettingsKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.settings.user.SettingsUserKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.count.StockCountKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.movement.StockMovementKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.SuppliersKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.detail.SupplierDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.detail.order.SupplierOrderKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.list.SupplierListKeys;

/**
 * The pet shop's application, wherever its presenters run: the places, the page's scope, the confirmations and alerts,
 * and the session's life (framework ADR 0105). Who is signed in, as the pet shop knows them (the profile, the avatar,
 * the units), comes from {@link ProfileQuery} when the session starts.
 */
public abstract class PetshopApplication extends SessionApplication {

    private static final Log LOG = Log.getLogger(PetshopApplication.class);

    /**
     * Every place of the application, declared by its keys class: what an address can name ({@code PlaceKeysTest}
     * checks no keys class is missing).
     */
    public static final List<CubePlace> PLACES = List.of(
            RootKeys.PLACE,
            AccountKeys.PLACE,
            SignInKeys.PLACE,
            ForgotPasswordKeys.PLACE,
            RestrictedKeys.PLACE,
            DashboardKeys.PLACE,
            ScheduleKeys.PLACE,
            CustomersKeys.PLACE,
            CustomerListKeys.PLACE,
            CustomerNewKeys.PLACE,
            CustomerDetailKeys.PLACE,
            CustomerDeleteKeys.PLACE,
            CustomerPetKeys.PLACE,
            PetsKeys.PLACE,
            PetListKeys.PLACE,
            PetDetailKeys.PLACE,
            PosKeys.PLACE,
            PosPaymentKeys.PLACE,
            PosReceiptKeys.PLACE,
            SalesKeys.PLACE,
            SaleDetailKeys.PLACE,
            CashKeys.PLACE,
            CashWithdrawalKeys.PLACE,
            CashClosingKeys.PLACE,
            ServicesKeys.PLACE,
            ServiceNewKeys.PLACE,
            ProductsKeys.PLACE,
            ProductListKeys.PLACE,
            ProductImportKeys.PLACE,
            ProductDetailKeys.PLACE,
            ProductCategoriesKeys.PLACE,
            ScheduleNewKeys.PLACE,
            ScheduleVisitKeys.PLACE,
            StockKeys.PLACE,
            StockMovementKeys.PLACE,
            StockCountKeys.PLACE,
            SuppliersKeys.PLACE,
            SupplierListKeys.PLACE,
            SupplierDetailKeys.PLACE,
            SupplierOrderKeys.PLACE,
            CampaignsKeys.PLACE,
            CampaignEditorKeys.PLACE,
            ReportsKeys.PLACE,
            BreedsKeys.PLACE,
            SettingsKeys.PLACE,
            SettingsUserKeys.PLACE);

    /**
     * What the page draws. The root presenter presents it; the application keeps it, so the alerts and the dialogs
     * reach the screen even while no navigation has been accepted, and a view can bind it before the first one.
     */
    private final RootScope rootScope = new RootScope();

    /** The application's confirmations and alerts, drawn over the content: one per application. */
    private final Pictures pictures = new Pictures(this);

    private final Dialogs<Message> dialogs = new Dialogs<>(this, this.rootScope.dialog::set);

    /** Who is signed in, as the pet shop knows them; {@code null} without a session. */
    private Profile profile;

    /** The species, read with the profile: no action changes them, and a new language reloads the page. */
    private List<SpeciesRow> species = List.of();

    /**
     * @param actionsOf what makes the runner of the application's actions: in the server's process (a remote view), or
     *                  over REST (an application outside the server)
     */
    protected PetshopApplication(ActionsOf actionsOf) {
        super(PLACES, StorageKeys.AUTH_TOKEN, actionsOf);
    }

    public RootPresenter getRootPresenter() {
        return (RootPresenter) this.presenterMap.get(RootKeys.PLACE.getId());
    }

    /** The scope of the page, which the root presenter presents. */
    public RootScope getRootScope() {
        return this.rootScope;
    }

    /** The application's confirmations and alerts, drawn over the content. */
    public Dialogs<Message> getDialogs() {
        return this.dialogs;
    }

    /** The pictures the page shows: pets' photos and portraits, attachments. */
    public Pictures pictures() {
        return this.pictures;
    }

    /** Who is signed in: their profile, avatar and units; {@code null} without a session. */
    public Profile getProfile() {
        return this.profile;
    }

    /** The page's language, one of the catalog's: the client's, else the catalog's default. */
    public String language() {
        return PetshopMessages.language(clientLocale().language());
    }

    /** Today, by the application's clock: the client's time zone, or the one a test fixed. */
    public LocalDate today() {
        return LocalDate.now(clock());
    }

    /** The species the pet shop has, in the page's language; none without a session (pet shop D62). */
    public List<SpeciesRow> species() {
        return this.species;
    }

    /** The species {@code id}; {@code null} for one the pet shop does not have. */
    public SpeciesRow species(String id) {
        return this.species.stream()
                .filter(each -> each.id()
                        .equals(id))
                .findFirst()
                .orElse(null);
    }

    /**
     * Reads again who is signed in: after a save of what the profile shows (their name, a unit's name, their units).
     */
    public void refreshProfile() {
        if (this.profile != null) {
            this.profile = this.actions()
                    .run(new ProfileQuery())
                    .profile();
        }
    }

    /**
     * Shows an unexpected error: an action's failure by the text of its code ({@link ApiErrorMessages}), any other by
     * its cause ({@code error.unexpectedWithCause}); {@code message}, the code's own description of what failed, goes
     * to the log only. An action refused because the session ended signs out.
     */
    @Override
    public void alertUnexpectedError(Log logger, String message, Throwable caught) {
        var log = logger != null ? logger : LOG;
        if (this.endedTheSession(caught)) {
            log.info("{}: the session ended", message);
            return;
        }
        this.rootScope.errorMessage.set(unexpectedError(caught));
        // the same message again is still a new error: the count tells the view to show it again
        this.rootScope.errorSeq.set(this.rootScope.errorSeq.get() + 1);
        log.error(message, caught);
    }

    /** The user signed in, or a session was resumed: the pet shop says who they are. */
    @Override
    protected void sessionStarted(SessionUser user) {
        this.profile = this.actions()
                .run(new ProfileQuery())
                .profile();
        this.species = this.actions()
                .run(new SpeciesQuery())
                .species();
    }

    /**
     * A renewal answered the user: their profile, when it is them, takes the role they hold now, so a screen offers
     * what they may do now (the server checks again).
     */
    @Override
    protected void userRenewed(SessionUser user) {
        var current = this.profile;
        if (current != null && Objects.equals(current.id(), user.id()) && !user.roles()
                .isEmpty()) {
            this.profile = new Profile(current.id(), current.login(), current.name(), UserStructs.Profile.valueOf(user
                    .roles()
                    .getFirst()), current.initials(), current.hue(), current.units());
        }
    }

    /** The session ended: nothing of who was signed in stays. Lost: the user goes to the sign-in, which says why. */
    @Override
    protected void sessionEnded(SessionEnd how) {
        this.profile = null;
        this.species = List.of();
        if (how == SessionEnd.LOST) {
            new SignInKeys(this).withSessionExpired(true)
                    .flip();
        }
    }

    /**
     * What the user sees for an unexpected error, in their language: an action's failure by the text of its code
     * ({@link ApiErrorMessages}), any other by its cause's message ({@code error.unexpectedWithCause}).
     */
    public static Message unexpectedError(Throwable caught) {
        for (var cause = caught; cause != null; cause = cause.getCause()) {
            if (cause instanceof ApiException failure) {
                return ApiErrorMessages.of(failure);
            }
        }
        return Spaces.isBlank(caught.getMessage()) ? Messages.errorUnexpected()
                : Messages.errorUnexpectedWithCause(caught.getMessage());
    }
}
