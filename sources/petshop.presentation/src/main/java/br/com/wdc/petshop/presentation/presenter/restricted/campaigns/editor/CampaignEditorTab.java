package br.com.wdc.petshop.presentation.presenter.restricted.campaigns.editor;

/**
 * A campaign editor's tabs; the first, the default, stays out of the address, which writes each by its name in lower
 * camel case.
 */
public enum CampaignEditorTab {

    /** What it says. */
    CONTENT,

    /** Whom it goes to. */
    AUDIENCE,

    /** How it reads. */
    PREVIEW;
}
