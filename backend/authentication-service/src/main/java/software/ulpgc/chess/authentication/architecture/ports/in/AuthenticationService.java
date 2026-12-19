package software.ulpgc.chess.authentication.architecture.ports.in;

import software.ulpgc.chess.authentication.architecture.model.Player;
import software.ulpgc.chess.authentication.architecture.model.Session;

public interface AuthenticationService {
    Session register(String username, String password);

    Session login(String username, String password);

    Player authenticate(String token);
}
