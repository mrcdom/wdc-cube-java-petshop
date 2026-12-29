package br.com.wdc.petshop.api;

import java.util.List;
import java.util.stream.Stream;

import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.session.SessionApi;

import br.com.wdc.petshop.api.account.PasswordRecover;
import br.com.wdc.petshop.api.campaign.CampaignAudienceCount;
import br.com.wdc.petshop.api.campaign.CampaignCreate;
import br.com.wdc.petshop.api.campaign.CampaignDelete;
import br.com.wdc.petshop.api.campaign.CampaignGet;
import br.com.wdc.petshop.api.campaign.CampaignBannerGet;
import br.com.wdc.petshop.api.campaign.CampaignQuery;
import br.com.wdc.petshop.api.campaign.CampaignUpdate;
import br.com.wdc.petshop.api.cash.CashMovementCreate;
import br.com.wdc.petshop.api.cash.CashRegisterClose;
import br.com.wdc.petshop.api.cash.CashRegisterCreate;
import br.com.wdc.petshop.api.cash.CashRegisterGet;
import br.com.wdc.petshop.api.cash.CashRegisterQuery;
import br.com.wdc.petshop.api.catalog.CategoryQuery;
import br.com.wdc.petshop.api.catalog.CategoryUpdate;
import br.com.wdc.petshop.api.catalog.ProductCreate;
import br.com.wdc.petshop.api.catalog.ProductDelete;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet;
import br.com.wdc.petshop.api.catalog.ProductGet;
import br.com.wdc.petshop.api.catalog.ProductImport;
import br.com.wdc.petshop.api.catalog.ProductQuery;
import br.com.wdc.petshop.api.catalog.ProductSuggest;
import br.com.wdc.petshop.api.catalog.ProductUpdate;
import br.com.wdc.petshop.api.catalog.TagQuery;
import br.com.wdc.petshop.api.customer.CepGet;
import br.com.wdc.petshop.api.customer.CustomerCreate;
import br.com.wdc.petshop.api.customer.CustomerDelete;
import br.com.wdc.petshop.api.customer.CustomerFacetsGet;
import br.com.wdc.petshop.api.customer.CustomerGet;
import br.com.wdc.petshop.api.customer.CustomerHistoryGet;
import br.com.wdc.petshop.api.customer.CustomerQuery;
import br.com.wdc.petshop.api.customer.CustomerUpdate;
import br.com.wdc.petshop.api.file.FileCreate;
import br.com.wdc.petshop.api.file.FileGet;
import br.com.wdc.petshop.api.pet.BreedQuery;
import br.com.wdc.petshop.api.pet.MedicalNoteCreate;
import br.com.wdc.petshop.api.pet.MedicalNoteQuery;
import br.com.wdc.petshop.api.pet.PedigreeGet;
import br.com.wdc.petshop.api.pet.PetCreate;
import br.com.wdc.petshop.api.pet.PetDelete;
import br.com.wdc.petshop.api.pet.PetFacetsGet;
import br.com.wdc.petshop.api.pet.PetGet;
import br.com.wdc.petshop.api.pet.PetImageGet;
import br.com.wdc.petshop.api.pet.PetPhotoCreate;
import br.com.wdc.petshop.api.pet.PetQuery;
import br.com.wdc.petshop.api.pet.PetUpdate;
import br.com.wdc.petshop.api.pet.SpeciesQuery;
import br.com.wdc.petshop.api.pet.VaccineQuery;
import br.com.wdc.petshop.api.pet.VaccineReplace;
import br.com.wdc.petshop.api.profile.ProfileQuery;
import br.com.wdc.petshop.api.report.BasketGet;
import br.com.wdc.petshop.api.report.DashboardGet;
import br.com.wdc.petshop.api.report.ReferralsGet;
import br.com.wdc.petshop.api.report.SalesReportGet;
import br.com.wdc.petshop.api.report.StateReportGet;
import br.com.wdc.petshop.api.report.TreeReportGet;
import br.com.wdc.petshop.api.report.VisitWeeksGet;
import br.com.wdc.petshop.api.sale.PaymentAuthorize;
import br.com.wdc.petshop.api.sale.SaleCreate;
import br.com.wdc.petshop.api.sale.SaleExport;
import br.com.wdc.petshop.api.sale.SaleGet;
import br.com.wdc.petshop.api.sale.SaleQuery;
import br.com.wdc.petshop.api.sale.SaleReceiptGet;
import br.com.wdc.petshop.api.sale.SaleUpdate;
import br.com.wdc.petshop.api.service.ServiceCategoryQuery;
import br.com.wdc.petshop.api.service.ServiceCreate;
import br.com.wdc.petshop.api.service.ServicePriceUpdate;
import br.com.wdc.petshop.api.service.ServiceQuery;
import br.com.wdc.petshop.api.service.ServiceUpdate;
import br.com.wdc.petshop.api.stock.InventoryCreate;
import br.com.wdc.petshop.api.stock.StockLevelUpdate;
import br.com.wdc.petshop.api.stock.StockMovementCreate;
import br.com.wdc.petshop.api.stock.StockMovementQuery;
import br.com.wdc.petshop.api.stock.StockQuery;
import br.com.wdc.petshop.api.supplier.PurchaseOrderCreate;
import br.com.wdc.petshop.api.supplier.PurchaseOrderQuery;
import br.com.wdc.petshop.api.supplier.PurchaseOrderUpdate;
import br.com.wdc.petshop.api.supplier.SupplierCreate;
import br.com.wdc.petshop.api.supplier.SupplierDelete;
import br.com.wdc.petshop.api.supplier.SupplierGet;
import br.com.wdc.petshop.api.supplier.SupplierQuery;
import br.com.wdc.petshop.api.supplier.SupplierUpdate;
import br.com.wdc.petshop.api.unit.UnitGet;
import br.com.wdc.petshop.api.unit.UnitUpdate;
import br.com.wdc.petshop.api.user.UserCreate;
import br.com.wdc.petshop.api.user.UserDelete;
import br.com.wdc.petshop.api.user.UserGet;
import br.com.wdc.petshop.api.user.UserQuery;
import br.com.wdc.petshop.api.user.UserUpdate;
import br.com.wdc.petshop.api.visit.FreeSlotQuery;
import br.com.wdc.petshop.api.visit.OpeningHoursQuery;
import br.com.wdc.petshop.api.visit.VisitCreate;
import br.com.wdc.petshop.api.visit.VisitEventCreate;
import br.com.wdc.petshop.api.visit.VisitGet;
import br.com.wdc.petshop.api.visit.VisitQuery;
import br.com.wdc.petshop.api.visit.VisitUpdate;

/** Every action of the pet shop, then the session's (framework ADR 0105): what the server serves, exactly. */
public final class PetshopApi {

    public static final List<ActionContract<?, ?, ?>> ALL = Stream.concat(Stream.of(
            PasswordRecover.CONTRACT,
            ProfileQuery.CONTRACT,
            CepGet.CONTRACT,
            CustomerQuery.CONTRACT,
            CustomerFacetsGet.CONTRACT,
            CustomerGet.CONTRACT,
            CustomerCreate.CONTRACT,
            CustomerUpdate.CONTRACT,
            CustomerDelete.CONTRACT,
            CustomerHistoryGet.CONTRACT,
            ProductQuery.CONTRACT,
            PetQuery.CONTRACT,
            PetFacetsGet.CONTRACT,
            PetGet.CONTRACT,
            PetCreate.CONTRACT,
            PetUpdate.CONTRACT,
            PetDelete.CONTRACT,
            PetPhotoCreate.CONTRACT,
            PetImageGet.CONTRACT,
            SpeciesQuery.CONTRACT,
            BreedQuery.CONTRACT,
            VaccineQuery.CONTRACT,
            VaccineReplace.CONTRACT,
            MedicalNoteQuery.CONTRACT,
            MedicalNoteCreate.CONTRACT,
            PedigreeGet.CONTRACT,
            FileCreate.CONTRACT,
            FileGet.CONTRACT,
            SupplierQuery.CONTRACT,
            SupplierGet.CONTRACT,
            SupplierCreate.CONTRACT,
            SupplierUpdate.CONTRACT,
            SupplierDelete.CONTRACT,
            PurchaseOrderQuery.CONTRACT,
            PurchaseOrderCreate.CONTRACT,
            PurchaseOrderUpdate.CONTRACT,
            SaleQuery.CONTRACT,
            SaleExport.CONTRACT,
            SaleGet.CONTRACT,
            SaleUpdate.CONTRACT,
            SaleReceiptGet.CONTRACT,
            UserQuery.CONTRACT,
            SaleCreate.CONTRACT,
            PaymentAuthorize.CONTRACT,
            ServiceQuery.CONTRACT,
            CashRegisterQuery.CONTRACT,
            CashRegisterGet.CONTRACT,
            CashRegisterCreate.CONTRACT,
            CashMovementCreate.CONTRACT,
            CashRegisterClose.CONTRACT,
            ServiceCategoryQuery.CONTRACT,
            ServiceCreate.CONTRACT,
            ServiceUpdate.CONTRACT,
            ServicePriceUpdate.CONTRACT,
            StockQuery.CONTRACT,
            StockMovementQuery.CONTRACT,
            StockMovementCreate.CONTRACT,
            InventoryCreate.CONTRACT,
            StockLevelUpdate.CONTRACT,
            CategoryQuery.CONTRACT,
            ProductGet.CONTRACT,
            ProductFacetsGet.CONTRACT,
            ProductSuggest.CONTRACT,
            TagQuery.CONTRACT,
            ProductCreate.CONTRACT,
            ProductUpdate.CONTRACT,
            ProductDelete.CONTRACT,
            ProductImport.CONTRACT,
            CategoryUpdate.CONTRACT,
            VisitQuery.CONTRACT,
            VisitGet.CONTRACT,
            VisitCreate.CONTRACT,
            VisitUpdate.CONTRACT,
            VisitEventCreate.CONTRACT,
            FreeSlotQuery.CONTRACT,
            OpeningHoursQuery.CONTRACT,
            SalesReportGet.CONTRACT,
            StateReportGet.CONTRACT,
            TreeReportGet.CONTRACT,
            VisitWeeksGet.CONTRACT,
            ReferralsGet.CONTRACT,
            BasketGet.CONTRACT,
            DashboardGet.CONTRACT,
            CampaignQuery.CONTRACT,
            CampaignBannerGet.CONTRACT,
            CampaignGet.CONTRACT,
            CampaignCreate.CONTRACT,
            CampaignUpdate.CONTRACT,
            CampaignDelete.CONTRACT,
            CampaignAudienceCount.CONTRACT,
            UnitGet.CONTRACT,
            UnitUpdate.CONTRACT,
            UserGet.CONTRACT,
            UserCreate.CONTRACT,
            UserUpdate.CONTRACT,
            UserDelete.CONTRACT), SessionApi.ALL.stream())
            .<ActionContract<?, ?, ?>>map(contract -> contract)
            .toList();

    private PetshopApi() {
    }
}
