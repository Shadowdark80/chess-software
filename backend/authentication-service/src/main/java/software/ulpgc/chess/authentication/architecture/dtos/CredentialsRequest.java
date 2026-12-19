package software.ulpgc.chess.authentication.architecture.dtos;

import java.util.Objects;

public record CredentialsRequest(String username, String password) {

    public String requiredUsername() {
        return Objects.requireNonNull(username, "username is required.");
    }

    public String requiredPassword() {
        return Objects.requireNonNull(password, "password is required.");
    }

    @Override
    public String toString() {
        return "CredentialsRequest[username=" + username + ", password=****]";
    }
}
