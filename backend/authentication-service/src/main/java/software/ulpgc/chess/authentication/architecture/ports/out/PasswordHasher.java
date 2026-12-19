package software.ulpgc.chess.authentication.architecture.ports.out;

import software.ulpgc.chess.authentication.architecture.model.Password;

public interface PasswordHasher {
    String hash(Password password);

    boolean matches(Password password, String storedHash);
}
