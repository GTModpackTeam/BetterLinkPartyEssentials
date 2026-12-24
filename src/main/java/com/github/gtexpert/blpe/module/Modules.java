package com.github.gtexpert.blpe.module;

import com.github.gtexpert.blpc.api.modules.IModuleContainer;
import com.github.gtexpert.blpc.api.modules.ModuleContainer;

import com.github.gtexpert.blpe.Tags;

/**
 * BLPE module container and canonical registry of module IDs.
 */
@ModuleContainer
public class Modules implements IModuleContainer {

    public static final String MODULE_CORE = "core";

    @Override
    public String getID() {
        return Tags.MODID;
    }
}
