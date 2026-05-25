package com.mickdev.magicalchalk.client.builder;

import com.mickdev.magicalchalk.builder.BuilderHubHandler;

public record StudioCommand(String label, String action, int color) {

    public static final StudioCommand[] ALL = {
            new StudioCommand("Layer +", BuilderHubHandler.ACTION_LAYER_UP, BuilderStudioTheme.BTN_BROWN),
            new StudioCommand("Layer -", BuilderHubHandler.ACTION_LAYER_DOWN, BuilderStudioTheme.BTN_BROWN),
            new StudioCommand("Undo", BuilderHubHandler.ACTION_UNDO, BuilderStudioTheme.BTN_GRAY),
            new StudioCommand("Redo", BuilderHubHandler.ACTION_REDO, BuilderStudioTheme.BTN_GRAY),
            new StudioCommand("Coller", BuilderHubHandler.ACTION_PASTE, BuilderStudioTheme.BTN_BLUE),
            new StudioCommand("Selection Chalk", BuilderHubHandler.ACTION_CHALK, BuilderStudioTheme.BTN_BLUE),
            new StudioCommand("Annuler select.", BuilderHubHandler.ACTION_CANCEL, BuilderStudioTheme.BTN_BLUE),
            new StudioCommand("Masquer menu", BuilderHubHandler.ACTION_HIDE, BuilderStudioTheme.BTN_GRAY),
            new StudioCommand("Quitter Builder", BuilderHubHandler.ACTION_EXIT, BuilderStudioTheme.BTN_RED),
    };
}
