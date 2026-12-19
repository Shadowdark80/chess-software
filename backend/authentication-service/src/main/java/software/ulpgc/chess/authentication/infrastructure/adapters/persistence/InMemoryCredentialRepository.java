package software.ulpgc.chess.authentication.infrastructure.adapters.persistence;

import software.ulpgc.chess.authentication.architecture.model.Credential;
import software.ulpgc.chess.authentication.architecture.ports.out.CredentialRepositoryPort;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryCredentialRepository implements CredentialRepositoryPort {
    private final Map<String, Credential> credentials = new ConcurrentHashMap<>();

    @Override
    public void save(Credential credential) {
        credentials.put(Credential.normalize(credential.username()), credential);
    }

    @Override
    public Optional<Credential> findByUsername(String username) {
        return Optional.ofNullable(credentials.get(Credential.normalize(username)));
    }
}
