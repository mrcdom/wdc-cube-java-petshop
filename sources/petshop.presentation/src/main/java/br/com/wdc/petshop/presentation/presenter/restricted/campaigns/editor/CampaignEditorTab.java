package br.com.wdc.petshop.presentation.presenter.restricted.campaigns.editor;

import br.com.wdc.petshop.presentation.Coded;

/** A campaign editor's tabs; the first, the default, stays out of the address. */
public enum CampaignEditorTab implements Coded {

    /** What it says. */
    CONTENT("content"),

    /** Whom it goes to. */
    AUDIENCE("audience"),

    /** How it reads. */
    PREVIEW("preview");

    private final String code;

    CampaignEditorTab(String code) {
        this.code = code;
    }

    @Override
    public String code() {
        return this.code;
    }
}
