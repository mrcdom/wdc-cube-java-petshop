package br.com.wdc.petshop.presentation.presenter.restricted;

import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.petshop.presentation.PetshopApplication;

/**
 * The screen of a section that is not ported yet: it asks the shell to enter, as every section's screen does, and shows
 * the section's name and the unit. Each section's own presenter takes its place, phase by phase.
 */
public class SectionPresenter extends AbstractCubePresenter<PetshopApplication, SectionScope> {

    private final Section section;

    public SectionPresenter(PetshopApplication app, Section section) {
        super(app, new SectionScope());
        this.section = section;
        this.scope.section.set(section.id());
        this.scope.title.set(section.label());
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new RestrictedKeys(this.app, intent);
        var shell = keys.shell();
        if (!shell.allowEntry(this.section, intent)) {
            return false;
        }
        this.scope.unitId.set(shell.unitId());
        keys.showInParent(this.scope);
        return true;
    }
}
