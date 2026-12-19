package software.ulpgc.chess.authentication.infrastructure.adapters.persistence;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Objects;

public class SchemaMigration {
    private static final String SCRIPT = "/db/V1__create_credentials.sql";

    private SchemaMigration() {
    }

    public static void apply(Database database) {
        String script = read();
        database.inTransaction(connection -> {
            try (Statement statement = connection.createStatement()) {
                for (String sql : statementsOf(script)) statement.execute(sql);
            }
            return null;
        });
    }

    private static String[] statementsOf(String script) {
        return Arrays.stream(script.split(";")).map(String::trim).filter(sql -> !sql.isEmpty()).toArray(String[]::new);
    }

    private static String read() {
        try (InputStream input = Objects.requireNonNull(SchemaMigration.class.getResourceAsStream(SCRIPT))) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
