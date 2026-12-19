package software.ulpgc.chess.authentication.architecture.dtos;

import software.ulpgc.chess.authentication.architecture.model.Session;

public record SessionResponse(String token, PlayerDto player) {

    public static SessionResponse from(Session session) {
        return new SessionResponse(session.token(), PlayerDto.from(session.player()));
    }
}
