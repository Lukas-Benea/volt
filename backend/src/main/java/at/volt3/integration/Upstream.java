package at.volt3.integration;

import at.volt3.common.error.ApiException;

public final class Upstream {

    private Upstream() {}

    public static ApiException notConfigured(String service) {
        return new ApiException(503, "INTEGRATION_NOT_CONFIGURED",
                service + " is not configured on this server. Add its API key to .env.");
    }

    public static ApiException unavailable(String service) {
        return new ApiException(502, "UPSTREAM_UNAVAILABLE", service + " did not answer. Try again in a moment.");
    }
}
