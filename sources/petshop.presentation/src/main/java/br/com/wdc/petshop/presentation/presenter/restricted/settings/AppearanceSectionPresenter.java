package br.com.wdc.petshop.presentation.presenter.restricted.settings;

import br.com.wdc.framework.commons.function.ThrowingSupplier;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.i18n.PetshopMessages;
import br.com.wdc.petshop.presentation.Appearances;
import br.com.wdc.petshop.presentation.presenter.RootScope.Appearance;

/**
 * The reader's appearance: no action, the choice is kept in their browser and the page applies it ({@link
 * Appearances}). The form shows the one applied; a choice waits for "Apply".
 */
final class AppearanceSectionPresenter extends SettingsSectionPresenter<AppearanceSectionScope, Appearance> {

    AppearanceSectionPresenter(SettingsPresenter owner) {
        this(owner, new AppearanceSectionScope());
    }

    private AppearanceSectionPresenter(SettingsPresenter owner, AppearanceSectionScope s) {
        super(owner, s, new SectionState(s.loading, s.ready, s.error, s.onRetry, s.message, s.messageIsError,
                s.saving));
        s.onTheme.bind(value -> s.theme.set(Appearances.THEMES.contains(value) ? value : s.theme.get()));
        s.onDensity.bind(value -> s.density.set(Appearances.DENSITIES.contains(value) ? value : s.density.get()));
        s.onFontSize.bind(value -> s.fontSize.set(Appearances.FONT_SIZES.contains(value) ? value : s.fontSize.get()));
        s.onFontFamily.bind(value -> s.fontFamily.set(Appearances.FONT_FAMILIES.contains(value) ? value
                : s.fontFamily.get()));
        s.onLanguage.bind(value -> s.language.set(Appearances.LANGUAGES.contains(value) ? value : s.language.get()));
        s.onApply.bind(() -> apply(chosen()));
        s.onReset.bind(() -> {
            fill(Appearances.DEFAULT);
            apply(Appearances.DEFAULT);
        });
    }

    /** Nothing to ask: the one applied, at once. */
    @Override
    void activate() {
        fill(applied());
    }

    @Override
    protected ThrowingSupplier<Appearance> fetch() {
        return this::applied;
    }

    @Override
    protected void fill(Appearance appearance) {
        var s = this.scope;
        s.theme.set(appearance.theme);
        s.density.set(appearance.density);
        s.fontSize.set(appearance.fontSize);
        s.fontFamily.set(appearance.fontFamily);
        // who never chose sees the page's language
        s.language.set(appearance.language != null ? appearance.language
                : PetshopMessages.language(this.app.clientLocale()
                        .language()));
    }

    private Appearance applied() {
        var root = this.app.getRootScope().appearance.get();
        return root != null ? root : Appearances.DEFAULT;
    }

    /** The form's choices; the language only when it is not the page's already, by choice or by the browser. */
    private Appearance chosen() {
        var s = this.scope;
        var current = applied();
        var pageLanguage = PetshopMessages.language(this.app.clientLocale()
                .language());
        var language = current.language == null && s.language.get()
                .equals(pageLanguage) ? null : s.language.get();
        return new Appearance(s.theme.get(), s.density.get(), s.fontSize.get(), s.fontFamily.get(), language);
    }

    private void apply(Appearance appearance) {
        Appearances.write(this.app.clientPersistentStore(), appearance);
        this.app.getRootScope().appearance.set(appearance);
        say(Messages.settingsAppearanceApplied(), false);
    }
}
