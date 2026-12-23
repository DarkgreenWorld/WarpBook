/**
 * @author DarkgreenWorld, Claude Opus 5.5
 * Created at: 2026.10.07
 * Copyright (c) 2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.platform;

import com.panicnot42.warp_book.platform.services.IPlatformHelper;

import java.util.ServiceLoader;

// Loads the loader-specific implementation of each common service through the Java ServiceLoader
public class Services {

    // Tells the common code which loader runs the mod and which other mods are loaded
    public static final IPlatformHelper PLATFORM = load(IPlatformHelper.class);

    // Each loader names its implementation in a META-INF/services file named after the service
    public static <T> T load(Class<T> clazz) {

        return ServiceLoader.load(clazz)
                .findFirst()
                .orElseThrow(() -> new NullPointerException("Failed to load service for " + clazz.getName()));
    }
}
