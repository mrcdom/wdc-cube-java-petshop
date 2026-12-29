package br.com.wdc.petshop.api.impl;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.breed.BreedRepository;
import br.com.wdc.petshop.domain.campaign.CampaignRepository;
import br.com.wdc.petshop.domain.cashregister.CashRegisterRepository;
import br.com.wdc.petshop.domain.category.CategoryRepository;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.filerecord.FileRecordRepository;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteRepository;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderRepository;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.service.ServiceRepository;
import br.com.wdc.petshop.domain.species.SpeciesRepository;
import br.com.wdc.petshop.domain.stocklevel.StockLevelRepository;
import br.com.wdc.petshop.domain.stockmovement.StockMovementRepository;
import br.com.wdc.petshop.domain.supplier.SupplierRepository;
import br.com.wdc.petshop.domain.unit.UnitRepository;
import br.com.wdc.petshop.domain.user.UserRepository;
import br.com.wdc.petshop.domain.vaccine.VaccineRepository;
import br.com.wdc.petshop.domain.visit.VisitRepository;

/**
 * The repositories as an action's request reads and writes them: each bound to the request's ambient (its language,
 * its day; pet shop D25, D76) when it depends on one. One per request, made where the action starts
 * ({@link #of(ApiContext)}) and handed to what helps it, in place of the ambient. A repository asked for is a copy
 * bound to the ambient, light to make: it is not kept.
 */
public final class Repos {

    private final PetshopAmbient ambient;

    private Repos(PetshopAmbient ambient) {
        this.ambient = ambient;
    }

    /** The request's: in its language, on its day, over every unit's stock. */
    public static Repos of(ApiContext context) {
        return new Repos(PetshopAmbients.of(context));
    }

    /** In {@code ambient}. */
    public static Repos of(PetshopAmbient ambient) {
        return new Repos(ambient);
    }

    /** The ambient they answer in. */
    public PetshopAmbient ambient() {
        return this.ambient;
    }

    /** The same, the stock being the unit's ({@code null}: every unit's). */
    public Repos withStockUnit(Long unitId) {
        return new Repos(this.ambient.withStockUnit(unitId));
    }

    /** The breeds, in the ambient. */
    public BreedRepository breeds() {
        return BreedRepository.BEAN.get()
                .with(this.ambient);
    }

    /** The campaigns, in the ambient. */
    public CampaignRepository campaigns() {
        return CampaignRepository.BEAN.get()
                .with(this.ambient);
    }

    /** The cash registers, in the ambient. */
    public CashRegisterRepository cashRegisters() {
        return CashRegisterRepository.BEAN.get()
                .with(this.ambient);
    }

    /** The categories, in the ambient. */
    public CategoryRepository categories() {
        return CategoryRepository.BEAN.get()
                .with(this.ambient);
    }

    /** The customers, in the ambient. */
    public CustomerRepository customers() {
        return CustomerRepository.BEAN.get()
                .with(this.ambient);
    }

    /** The files' records: they depend on no ambient. */
    public FileRecordRepository files() {
        return FileRecordRepository.BEAN.get();
    }

    /** The medical notes, in the ambient. */
    public MedicalNoteRepository medicalNotes() {
        return MedicalNoteRepository.BEAN.get()
                .with(this.ambient);
    }

    /** The pets, in the ambient. */
    public PetRepository pets() {
        return PetRepository.BEAN.get()
                .with(this.ambient);
    }

    /** The products, in the ambient. */
    public ProductRepository products() {
        return ProductRepository.BEAN.get()
                .with(this.ambient);
    }

    /** The purchase orders, in the ambient. */
    public PurchaseOrderRepository purchaseOrders() {
        return PurchaseOrderRepository.BEAN.get()
                .with(this.ambient);
    }

    /** The sales, in the ambient. */
    public SaleRepository sales() {
        return SaleRepository.BEAN.get()
                .with(this.ambient);
    }

    /** The services, in the ambient. */
    public ServiceRepository services() {
        return ServiceRepository.BEAN.get()
                .with(this.ambient);
    }

    /** The species, in the ambient. */
    public SpeciesRepository species() {
        return SpeciesRepository.BEAN.get()
                .with(this.ambient);
    }

    /** The stock levels, in the ambient. */
    public StockLevelRepository stockLevels() {
        return StockLevelRepository.BEAN.get()
                .with(this.ambient);
    }

    /** The stock movements, in the ambient. */
    public StockMovementRepository stockMovements() {
        return StockMovementRepository.BEAN.get()
                .with(this.ambient);
    }

    /** The suppliers, in the ambient. */
    public SupplierRepository suppliers() {
        return SupplierRepository.BEAN.get()
                .with(this.ambient);
    }

    /** The units: they depend on no ambient. */
    public UnitRepository units() {
        return UnitRepository.BEAN.get();
    }

    /** The users: they depend on no ambient. */
    public UserRepository users() {
        return UserRepository.BEAN.get();
    }

    /** The vaccines, in the ambient. */
    public VaccineRepository vaccines() {
        return VaccineRepository.BEAN.get()
                .with(this.ambient);
    }

    /** The visits, in the ambient. */
    public VisitRepository visits() {
        return VisitRepository.BEAN.get()
                .with(this.ambient);
    }
}
