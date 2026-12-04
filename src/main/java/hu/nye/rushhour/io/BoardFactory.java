package hu.nye.rushhour.io;

import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Orientation;
import hu.nye.rushhour.model.Vehicle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Factory class responsible for constructing {@link Board} instances from external text files
 * or providing a hardcoded default two-player 6x12 board when no valid file is supplied.
 */
public class BoardFactory {

    private static final Logger LOGGER = LoggerFactory.getLogger(BoardFactory.class);

    /**
     * Loads a board from the specified file path if present and valid; otherwise returns the default board.
     * <p>
     * Expected text file format:
     * Line 1: {@code rows cols exitARow exitACol exitBRow exitBCol}
     * Subsequent lines: {@code id row col length HORIZONTAL|VERTICAL HERO_A|HERO_B|NONE}
     * Lines starting with '#' or blank lines are ignored.
     *
     * @param filePath optional path to level file (may be null or empty)
     * @return initialized {@link Board}
     */
    public Board createBoardFromFileOrDefault(String filePath) {
        if (filePath != null && !filePath.isBlank()) {
            Path path = Path.of(filePath);
            if (Files.exists(path)) {
                try {
                    Board loaded = parseBoardFile(path);
                    LOGGER.info("Loaded board configuration from file: {}", path.toAbsolutePath());
                    return loaded;
                } catch (Exception e) {
                    LOGGER.warn("Failed to parse board file '{}': {}. Falling back to default board.",
                            filePath, e.getMessage());
                }
            } else {
                LOGGER.warn("Board file '{}' not found. Falling back to default board.", filePath);
            }
        }
        LOGGER.info("Initializing hardcoded default 6x12 Two-Player Rush Hour board.");
        return createDefaultBoard();
    }

    /**
     * Parses a board layout from a plain-text configuration file.
     *
     * @param path path to the level file
     * @return parsed {@link Board}
     * @throws IOException if file reading fails
     */
    public Board parseBoardFile(Path path) throws IOException {
        List<String> lines = Files.readAllLines(path).stream()
                .map(String::trim)
                .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                .toList();

        if (lines.isEmpty()) {
            throw new IllegalArgumentException("Board configuration file is empty.");
        }

        String[] header = lines.get(0).split("\\s+");
        if (header.length != 6) {
            throw new IllegalArgumentException("Header must contain 6 integers: rows cols exitARow exitACol exitBRow exitBCol");
        }

        int rows = Integer.parseInt(header[0]);
        int cols = Integer.parseInt(header[1]);
        int exitARow = Integer.parseInt(header[2]);
        int exitACol = Integer.parseInt(header[3]);
        int exitBRow = Integer.parseInt(header[4]);
        int exitBCol = Integer.parseInt(header[5]);

        Board board = new Board(rows, cols, exitARow, exitACol, exitBRow, exitBCol);

        for (int i = 1; i < lines.size(); i++) {
            String[] parts = lines.get(i).split("\\s+");
            if (parts.length != 6) {
                throw new IllegalArgumentException("Invalid vehicle definition on line " + (i + 1));
            }
            char id = parts[0].charAt(0);
            int r = Integer.parseInt(parts[1]);
            int c = Integer.parseInt(parts[2]);
            int len = Integer.parseInt(parts[3]);
            Orientation orientation = Orientation.valueOf(parts[4].toUpperCase());
            Vehicle.Role role = Vehicle.Role.valueOf(parts[5].toUpperCase());

            board.addVehicle(new Vehicle(id, r, c, len, orientation, role));
        }
        return board;
    }

    /**
     * Builds the standard hardcoded 6x12 Two-Player Rush Hour layout.
     * Hero Car A starts on row 2 aiming for the right margin (row 2, col 11).
     * Hero Car B starts on row 3 aiming for the left margin (row 3, col 0).
     *
     * @return default {@link Board}
     */
    public Board createDefaultBoard() {
        Board board = new Board(6, 12, 2, 11, 3, 0);

        // Hero Car A (Human -> right edge col 11)
        board.addVehicle(new Vehicle('A', 2, 1, 2, Orientation.HORIZONTAL, Vehicle.Role.HERO_A));

        // Hero Car B (Machine -> left edge col 0)
        board.addVehicle(new Vehicle('B', 3, 9, 2, Orientation.HORIZONTAL, Vehicle.Role.HERO_B));

        // Neutral obstacle vehicles blocking the paths
        board.addVehicle(new Vehicle('C', 0, 4, 3, Orientation.VERTICAL, Vehicle.Role.NONE));
        board.addVehicle(new Vehicle('D', 1, 7, 3, Orientation.VERTICAL, Vehicle.Role.NONE));
        board.addVehicle(new Vehicle('E', 0, 0, 2, Orientation.VERTICAL, Vehicle.Role.NONE));
        board.addVehicle(new Vehicle('F', 4, 2, 2, Orientation.HORIZONTAL, Vehicle.Role.NONE));
        board.addVehicle(new Vehicle('G', 3, 5, 3, Orientation.VERTICAL, Vehicle.Role.NONE));
        board.addVehicle(new Vehicle('H', 1, 9, 2, Orientation.HORIZONTAL, Vehicle.Role.NONE));
        board.addVehicle(new Vehicle('I', 4, 8, 2, Orientation.VERTICAL, Vehicle.Role.NONE));

        return board;
    }
}