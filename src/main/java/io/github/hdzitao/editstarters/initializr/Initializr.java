package io.github.hdzitao.editstarters.initializr;

import org.jetbrains.annotations.Nullable;

/**
 * Initializr
 *
 * @version 5.0.0
 */
public interface Initializr {
    @Nullable
    InitializrResult initialize(InitializrRequest request) throws InitializrException;
}
