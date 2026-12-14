package at.volt3.user;

import at.volt3.auth.TokenService;
import at.volt3.common.security.CurrentUser;
import at.volt3.user.UserDtos.ChangePasswordRequest;
import at.volt3.user.UserDtos.DeleteAccountRequest;
import at.volt3.user.UserDtos.SettingsDto;
import at.volt3.user.UserDtos.UpdateProfileRequest;
import at.volt3.user.UserDtos.UserDto;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.resteasy.reactive.ResponseStatus;

@Path("/me")
@RolesAllowed(TokenService.ROLE_USER)
@Tag(name = "Account")
public class MeResource {

    @Inject
    UserService users;

    @Inject
    CurrentUser current;

    @GET
    public UserDto me() {
        return users.me(current.id());
    }

    @PATCH
    public UserDto update(@Valid @NotNull UpdateProfileRequest request) {
        return users.updateProfile(current.id(), request);
    }

    @PUT
    @Path("/password")
    @ResponseStatus(204)
    public void changePassword(@Valid @NotNull ChangePasswordRequest request) {
        users.changePassword(current.id(), request);
    }

    @GET
    @Path("/settings")
    public SettingsDto settings() {
        return users.settings(current.id());
    }

    @PUT
    @Path("/settings")
    public SettingsDto updateSettings(@Valid @NotNull SettingsDto request) {
        return users.updateSettings(current.id(), request);
    }

    @DELETE
    @ResponseStatus(204)
    public void delete(@Valid @NotNull DeleteAccountRequest request) {
        users.delete(current.id(), request.currentPassword());
    }
}
