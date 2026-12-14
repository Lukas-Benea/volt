package at.volt3.planning;

import at.volt3.auth.TokenService;
import at.volt3.common.security.CurrentUser;
import at.volt3.planning.PlanDtos.PlanRequest;
import at.volt3.planning.PlanDtos.PlanResponse;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/plans")
@RolesAllowed(TokenService.ROLE_USER)
@Tag(name = "Planning")
public class PlanResource {

    @Inject
    PlanService service;

    @Inject
    CurrentUser current;

    /** Stateless: nothing is stored. Save the result with POST /trips. */
    @POST
    @Operation(summary = "Plan a route with charging stops for both strategies")
    public PlanResponse plan(@Valid @NotNull PlanRequest request) {
        return service.plan(current.id(), request);
    }
}
