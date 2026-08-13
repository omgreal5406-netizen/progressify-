package com.progressify.api;

import com.progressify.ProgressifyPlugin;

public class ProgressifyProvider {
    private static ProgressifyAPI api;

    public static ProgressifyAPI getAPI() {
        if (api == null) {
            throw new IllegalStateException("ProgressifyAPI is not initialized yet.");
        }
        return api;
    }

    public static void setAPI(ProgressifyAPI api) {
        ProgressifyProvider.api = api;
    }
}
