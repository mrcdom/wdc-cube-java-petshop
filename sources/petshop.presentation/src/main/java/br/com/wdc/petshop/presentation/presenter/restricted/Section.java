package br.com.wdc.petshop.presentation.presenter.restricted;

import static br.com.wdc.petshop.presentation.presenter.restricted.Section.Who.CASHIER;
import static br.com.wdc.petshop.presentation.presenter.restricted.Section.Who.GROOMER;
import static br.com.wdc.petshop.presentation.presenter.restricted.Section.Who.MANAGER;
import static br.com.wdc.petshop.presentation.presenter.restricted.Section.Who.RECEPTIONIST;
import static br.com.wdc.petshop.presentation.presenter.restricted.Section.Who.VETERINARIAN;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.presenter.restricted.breeds.BreedsKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.CampaignsKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.CashKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.CustomersKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.dashboard.DashboardKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.PetsKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.PosKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.products.ProductsKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.ReportsKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.sales.SalesKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.ScheduleKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.services.ServicesKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.settings.SettingsKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.SuppliersKeys;

/**
 * The store's sections, in the menu's order: who enters each one (the shell's menu shows only the profile's, and each
 * screen asks the shell before it opens, {@link RestrictedPresenter#allowEntry}) and the place it opens at. The id is
 * also the icon's name, which the view draws.
 */
public enum Section {

    DASHBOARD("dashboard", () -> DashboardKeys.PLACE, Messages::sectionsDashboard, MANAGER),
    SCHEDULE("schedule", () -> ScheduleKeys.PLACE, Messages::sectionsSchedule, MANAGER, RECEPTIONIST, VETERINARIAN, GROOMER),
    CUSTOMERS("customers", () -> CustomersKeys.PLACE, Messages::sectionsCustomers, MANAGER, RECEPTIONIST, VETERINARIAN),
    PETS("pets", () -> PetsKeys.PLACE, Messages::sectionsPets, MANAGER, RECEPTIONIST, VETERINARIAN, GROOMER),
    POS("pos", () -> PosKeys.PLACE, Messages::sectionsPos, MANAGER, RECEPTIONIST, CASHIER),
    SALES("sales", () -> SalesKeys.PLACE, Messages::sectionsSales, MANAGER, RECEPTIONIST, CASHIER),
    CASH("cash", () -> CashKeys.PLACE, Messages::sectionsCash, MANAGER, CASHIER),
    SERVICES("services", () -> ServicesKeys.PLACE, Messages::sectionsServices, MANAGER),
    PRODUCTS("products", () -> ProductsKeys.PLACE, Messages::sectionsProducts, MANAGER),
    STOCK("stock", () -> StockKeys.PLACE, Messages::sectionsStock, MANAGER),
    SUPPLIERS("suppliers", () -> SuppliersKeys.PLACE, Messages::sectionsSuppliers, MANAGER),
    CAMPAIGNS("campaigns", () -> CampaignsKeys.PLACE, Messages::sectionsCampaigns, MANAGER),
    REPORTS("reports", () -> ReportsKeys.PLACE, Messages::sectionsReports, MANAGER),
    BREEDS("breeds", () -> BreedsKeys.PLACE, Messages::sectionsBreeds, MANAGER),
    SETTINGS("settings", () -> SettingsKeys.PLACE, Messages::sectionsSettings, MANAGER);

    /** The profiles, by the codes the session carries (the presentation does not see the domain's enum). */
    static final class Who {
        static final String MANAGER = "MANAGER";
        static final String RECEPTIONIST = "RECEPTIONIST";
        static final String VETERINARIAN = "VETERINARIAN";
        static final String GROOMER = "GROOMER";
        static final String CASHIER = "CASHIER";

        private Who() {
        }
    }

    private final String id;

    private final Supplier<CubePlace> place;

    private final Supplier<Message> label;

    private final Set<String> profiles;

    Section(String id, Supplier<CubePlace> place, Supplier<Message> label, String... profiles) {
        this.id = id;
        this.place = place;
        this.label = label;
        this.profiles = Set.of(profiles);
    }

    /** The id: the icon's name, and the place's. */
    public String id() {
        return this.id;
    }

    /** The place the section opens at; the screens inside it are under it. */
    public CubePlace place() {
        return this.place.get();
    }

    /** Its name in the menu. */
    public Message label() {
        return this.label.get();
    }

    /** Whether {@code profile} (a code such as {@code MANAGER}) enters it. */
    public boolean admits(String profile) {
        return this.profiles.contains(profile);
    }

    /** The sections {@code profile} enters, in the menu's order. */
    public static List<Section> of(String profile) {
        return Arrays.stream(values())
                .filter(section -> section.admits(profile))
                .toList();
    }
}
