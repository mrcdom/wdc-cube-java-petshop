package br.com.wdc.petshop.presentation.presenter.restricted.products.list.importing;

import java.nio.charset.StandardCharsets;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.commons.function.ThrowingSupplier;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.ChosenFile;
import br.com.wdc.framework.cube.ClientFileException;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Download;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.catalog.ProductImport;
import br.com.wdc.petshop.api.catalog.ProductImport.ImportFile;
import br.com.wdc.petshop.api.catalog.ProductImport.ImportProgress;
import br.com.wdc.petshop.api.catalog.ProductImport.ImportResult;
import br.com.wdc.petshop.api.file.FileStructs;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.ProductListKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.ProductListPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.importing.ProductImportScope.ErrorRow;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.importing.ProductImportScope.ImportPhase;

/**
 * The import of a spreadsheet, in a dialog over the list: the file read from the client and imported off the turn,
 * the action's reports of its lines coming to the scope as they go (framework ADR 0116); done, what it did, and the
 * list told when it changed the catalog. Stopping it, or closing the dialog while it goes, leaves nothing it wrote.
 */
public class ProductImportPresenter extends AbstractCubePresenter<PetshopApplication, ProductImportScope> {

    /** The most lines' errors the dialog shows. */
    public static final int MAX_ERRORS = 200;

    /** The template: the header, a product to register and one to change. */
    public static final String TEMPLATE = String.join("\r\n", "sku;name;category;price;cost;supplier;ean;tags",
            ";Ração Exemplo Adultos Frango 3 kg;5;89,90;54,00;1;;caes|adulto", "PC-00001;;;45,90;;;;");

    /** The modal layer, from the level above on each trip: the release takes the dialog away. */
    private ScopeSlot modalSlot;

    private ProductListPresenter list;

    private final Delivery.Reporting<ImportResult, ImportProgress> importing = this
            .<ImportResult>delivery(this::imported, this::importFailed)
            .reporting(this::progressed);

    public ProductImportPresenter(PetshopApplication app) {
        super(app, new ProductImportScope());
        var s = this.scope;
        s.onFile.bind(this::onFile);
        s.onTemplate.bind(this::onTemplate);
        s.onStop.bind(this::onStop);
        s.onRestart.bind(this::onRestart);
        s.onClose.bind(this::onClose);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new ProductImportKeys(this.app, intent);
        this.list = new ProductListKeys(this.app, intent).list();
        this.modalSlot = keys.modalSlot();
        this.modalSlot.setScope(this.scope);
        return true;
    }

    /** Only while the layer still shows this dialog: from one dialog to another, the next one holds it already. */
    @Override
    public void release() {
        if (this.modalSlot != null && this.app.getRootScope().modal.get() == this.scope) {
            this.modalSlot.setScope(null);
        }
        super.release();
    }

    private boolean busy() {
        return this.scope.phase.get() == ImportPhase.IMPORTING;
    }

    /** The file asked of the client on the turn, read and imported off it. */
    private void onFile(ChosenFile file) {
        if (file == null || busy()) {
            return;
        }
        var s = this.scope;
        s.phase.set(ImportPhase.IMPORTING);
        s.fileName.set(file.name());
        s.progress.set(0);
        s.rows.set(0);
        s.total.set(0);
        s.failure.set(null);
        s.errors.set(java.util.List.of());
        ThrowingSupplier<byte[]> content = this.app.clientFile(file, FileStructs.MAX_BYTES);
        var actions = this.app.actions();
        this.importing.start(progress -> {
            byte[] bytes;
            try {
                bytes = content.getThrows();
            } catch (ClientFileException failed) {
                throw new ApiException(failed.reason() == ClientFileException.Reason.TOO_LARGE
                        ? FileStructs.Error.TOO_LARGE
                        : FileStructs.Error.NO_FILE, java.util.Map.of("name", file.name()));
            }
            return actions.run(new ProductImport().withFile(new ImportFile(new String(bytes, StandardCharsets.UTF_8))),
                    progress)
                    .result();
        });
    }

    private void onTemplate() {
        var bytes = ("\uFEFF" + TEMPLATE).getBytes(StandardCharsets.UTF_8);
        this.scope.template.set(Download.of(Messages.productsImportTemplateFile()
                .in(br.com.wdc.petshop.i18n.PetshopMessages.language(this.app.clientLocale()
                        .language())),
                "text/csv;charset=utf-8", bytes));
    }

    /** Stopped: the action sees it, and nothing it wrote stays. */
    private void onStop() {
        if (!busy()) {
            return;
        }
        this.importing.cancel();
        this.scope.phase.set(ImportPhase.FAILED);
        this.scope.failure.set(Messages.productsImportCancelled());
    }

    private void onRestart() {
        if (busy()) {
            return;
        }
        var s = this.scope;
        s.phase.set(ImportPhase.CHOOSING);
        s.fileName.set("");
        s.failure.set(null);
        s.errors.set(java.util.List.of());
    }

    /** Back to the list, as it is; an import on its way stops (its release cancels the delivery). */
    private void onClose() {
        new ProductListKeys(this.app).flipReplacing();
    }

    private void progressed(ImportProgress progress) {
        var s = this.scope;
        s.rows.set(progress.rows());
        s.total.set(progress.total());
        s.progress.set(progress.total() == null || progress.total() == 0 ? 0 : 100 * progress.rows() / progress
                .total());
    }

    private void imported(ImportResult result) {
        var s = this.scope;
        s.created.set(result.created());
        s.updated.set(result.updated());
        s.errors.set(result.errors()
                .stream()
                .limit(MAX_ERRORS)
                .map(error -> new ErrorRow(error.line(), error.message()))
                .toList());
        // the lines done, from the answer: a report made just before it is not applied after it
        var lines = result.created() + result.updated() + result.errors()
                .size();
        s.rows.set(lines);
        s.total.set(lines);
        s.progress.set(100);
        s.phase.set(ImportPhase.DONE);
        // whoever changed the catalog tells the list
        if (result.created() + result.updated() > 0 && this.list != null) {
            this.list.refresh();
        }
    }

    private void importFailed(Exception caught) throws Exception {
        var s = this.scope;
        s.phase.set(ImportPhase.FAILED);
        if (caught instanceof ApiException refused && ApiErrorMessages.isTheRequests(refused)) {
            s.failure.set(ApiErrorMessages.of(refused));
            return;
        }
        s.failure.set(Messages.productsImportSendFailed());
        throw caught;
    }
}
