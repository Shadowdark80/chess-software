package software.ulpgc.chess.authentication.architecture.domain;

import software.ulpgc.chess.authentication.architecture.model.Credential;
import software.ulpgc.chess.authentication.architecture.model.Password;
import software.ulpgc.chess.authentication.architecture.model.Player;
import software.ulpgc.chess.authentication.architecture.model.Session;
import software.ulpgc.chess.authentication.architecture.ports.in.AuthenticationService;
import software.ulpgc.chess.authentication.architecture.ports.out.CredentialRepositoryPort;
import software.ulpgc.chess.authentication.architecture.ports.out.PasswordHasher;
import software.ulpgc.chess.authentication.architecture.ports.out.PlayerDirectoryPort;
import software.ulpgc.chess.authentication.architecture.ports.out.TokenIssuer;

import java.time.Clock;
import java.util.Objects;

public class AuthenticationUseCase implements AuthenticationService {
    static final String INVALID_LOGIN = "Invalid username or password.";
    static final String INVALID_TOKEN = "Invalid or expired token.";

    private final CredentialRepositoryPort credentials;
    private final PlayerDirectoryPort players;
    private final PasswordHasher hasher;
    private final TokenIssuer tokens;
    private final Clock clock;

    public AuthenticationUseCase(CredentialRepositoryPort credentials, PlayerDirectoryPort players,
                                 PasswordHasher hasher, TokenIssuer tokens, Clock clock) {
        this.credentials = credentials;
        this.players = players;
        this.hasher = hasher;
        this.tokens = tokens;
        this.clock = clock;
    }

    @Override
    public Session register(String username, String password) {
        Password secret = new Password(password).requireStrongEnough();
        requireFree(Credential.requireValidUsername(username));
        Player player = players.create(username);
        credentials.save(new Credential(player.id(), player.username(), hasher.hash(secret), clock.instant()));
        return sessionOf(player);
    }

    @Override
    public Session login(String username, String password) {
        Password secret = new Password(password);
        return credentials.findByUsername(Objects.requireNonNull(username, "username is required."))
                .filter(credential -> hasher.matches(secret, credential.passwordHash()))
                .map(credential -> sessionOf(credential.player()))
                .orElseThrow(() -> new SecurityException(INVALID_LOGIN));
    }

    @Override
    public Player authenticate(String token) {
        return tokens.verify(Objects.requireNonNull(token, "token is required."))
                .orElseThrow(() -> new SecurityException(INVALID_TOKEN));
    }

    private void requireFree(String username) {
        credentials.findByUsername(username).ifPresent(taken -> {
            throw new IllegalStateException("Username '" + taken.username() + "' is already taken.");
        });
    }

    private Session sessionOf(Player player) {
        return new Session(tokens.issue(player), player);
    }
}
