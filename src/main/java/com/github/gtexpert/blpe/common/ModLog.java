package com.github.gtexpert.blpe.common;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Centralized loggers for Better Link Party Essentials.
 */
public final class ModLog {

    public static final Logger ROOT = LogManager.getLogger("blpe");
    public static final Logger COMMAND = LogManager.getLogger("blpe/Command");
    public static final Logger TELEPORT = LogManager.getLogger("blpe/Teleport");
    public static final Logger DATA = LogManager.getLogger("blpe/Data");

    private ModLog() {}
}
