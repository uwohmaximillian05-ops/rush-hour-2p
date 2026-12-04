package hu.nye.rushhour;

import hu.nye.rushhour.io.BoardFactory;
import hu.nye.rushhour.io.BoardRepository;
import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Orientation;
import hu.nye.rushhour.model.Vehicle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests file parsing, default board fallback, and SQLite JDBC persistence.
 */
class BoardPersistenceTest {

    @TempDir
    Path tempDir;

    @Test
    void testSaveAndLoadBoardInSqliteDatabase() {
        Path dbFile = tempDir.resolve("test_rushhour.db");
        BoardRepository repo = new BoardRepository("jdbc:sqlite:" + dbFile.toAbsolutePath());

        Board custom = new Board(5, 8, 1, 7, 3, 0);
        custom.addVehicle(new Vehicle('A', 1, 0, 2, Orientation.HORIZONTAL, Vehicle.Role.HERO_A));
        custom.addVehicle(new Vehicle('B', 3, 6, 2, Orientation.HORIZONTAL, Vehicle.Role.HERO_B));
        custom.addVehicle(new Vehicle('X', 0, 4, 3, Orientation.VERTICAL, Vehicle.Role.NONE));

        repo.saveBoard("custom_level_1", custom);

        List<String> savedNames = repo.listSavedBoards();
        assertEquals(List.of("custom_level_1"), savedNames);

        Optional<Board> loadedOpt = repo.loadBoard("custom_level_1");
        assertTrue(loadedOpt.isPresent());
        Board loaded = loadedOpt.get();

        assertEquals(5, loaded.getRows());
        assertEquals(8, loaded.getCols());
        assertEquals(3, loaded.getVehicles().size());
        assertEquals(Vehicle.Role.HERO_A, loaded.getVehicle('A').orElseThrow().getRole());
        assertEquals(Orientation.VERTICAL, loaded.getVehicle('X').orElseThrow().getOrientation());
    }

    @Test
    void testLoadFromFileAndFallbackToDefault() throws IOException {
        BoardFactory factory = new BoardFactory();

        // Missing file falls back cleanly to default 6x12 board
        Board fallback = factory.createBoardFromFileOrDefault("non_existent_file.txt");
        assertEquals(6, fallback.getRows());
        assertEquals(12, fallback.getCols());

        // Valid custom file loads accurately
        Path levelFile = tempDir.resolve("level.txt");
        Files.writeString(levelFile, """
                4 6 1 5 2 0
                A 1 0 2 HORIZONTAL HERO_A
                B 2 4 2 HORIZONTAL HERO_B
                """);

        Board fromFile = factory.createBoardFromFileOrDefault(levelFile.toString());
        assertEquals(4, fromFile.getRows());
        assertEquals(6, fromFile.getCols());
        assertEquals(2, fromFile.getVehicles().size());
    }
}