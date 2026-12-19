package software.ulpgc.chess.authentication.architecture.ports.out;

import software.ulpgc.chess.authentication.architecture.model.Credential;

import java.util.Optional;

public interface CredentialRepositoryPort {
    void save(Credential credential);

    Optional<Credential> findByUsername(String username);
}
