package hu.nye.rushhour.io;

import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Orientation;
import hu.nye.rushhour.model.Vehicle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC repository persisting custom Rush Hour boards and their vehicles into a local SQLite database.
 */
public class BoardRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(BoardRepository.class);
    private final String jdbcUrl;

    /**
     * Creates a repository backed by the given SQLite JDBC URL and initializes schema tables.
     *
     * @param jdbcUrl JDBC connection URL (e.g., "jdbc:sqlite:rushhour.db")
     */
    public BoardRepository(String jdbcUrl) {
        this.jdbcUrl = jdbcUrl;
        initializeSchema();
    }

    /**
     * Creates the relational tables for boards and vehicles if they do not yet exist.
     */
    private void initializeSchema() {
        String createBoardsSql = """
                CREATE TABLE IF NOT EXISTS boards (
                    name TEXT PRIMARY KEY,
                    rows INTEGER NOT NULL,
                    cols INTEGER NOT NULL,
                    exit_a_row INTEGER NOT NULL,
                    exit_a_col INTEGER NOT NULL,
                    exit_b_row INTEGER NOT NULL,
                    exit_b_col INTEGER NOT NULL
                );
                """;

        String createVehiclesSql = """
                CREATE TABLE IF NOT EXISTS board_vehicles (
                    board_name TEXT NOT NULL,
                    vehicle_id TEXT NOT NULL,
                    row_idx INTEGER NOT NULL,
                    col_idx INTEGER NOT NULL,
                    length INTEGER NOT NULL,
                    orientation TEXT NOT NULL,
                    role TEXT NOT NULL,
                    PRIMARY KEY (board_name, vehicle_id),
                    FOREIGN KEY (board_name) REFERENCES boards(name) ON DELETE CASCADE
                );
                """;

        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
            stmt.execute(createBoardsSql);
            stmt.execute(createVehiclesSql);
            LOGGER.debug("SQLite database schema verified at {}", jdbcUrl);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialize SQLite database schema", e);
        }
    }

    /**
     * Saves or overwrites a named board and all its vehicles inside a single database transaction.
     *
     * @param boardName unique name for the saved board
     * @param board     the board to persist
     */
    public void saveBoard(String boardName, Board board) {
        String upsertBoard = """
                INSERT OR REPLACE INTO boards (name, rows, cols, exit_a_row, exit_a_col, exit_b_row, exit_b_col)
                VALUES (?, ?, ?, ?, ?, ?, ?);
                """;
        String deleteOldVehicles = "DELETE FROM board_vehicles WHERE board_name = ?;";
        String insertVehicle = """
                INSERT INTO board_vehicles (board_name, vehicle_id, row_idx, col_idx, length, orientation, role)
                VALUES (?, ?, ?, ?, ?, ?, ?);
                """;

        try (Connection conn = DriverManager.getConnection(jdbcUrl)) {
            conn.setAutoCommit(false);
            try (PreparedStatement psBoard = conn.prepareStatement(upsertBoard);
                 PreparedStatement psDel = conn.prepareStatement(deleteOldVehicles);
                 PreparedStatement psVeh = conn.prepareStatement(insertVehicle)) {

                psBoard.setString(1, boardName);
                psBoard.setInt(2, board.getRows());
                psBoard.setInt(3, board.getCols());
                psBoard.setInt(4, board.getExitARow());
                psBoard.setInt(5, board.getExitACol());
                psBoard.setInt(6, board.getExitBRow());
                psBoard.setInt(7, board.getExitBCol());
                psBoard.executeUpdate();

                psDel.setString(1, boardName);
                psDel.executeUpdate();

                for (Vehicle v : board.getVehicles()) {
                    psVeh.setString(1, boardName);
                    psVeh.setString(2, String.valueOf(v.getId()));
                    psVeh.setInt(3, v.getRow());
                    psVeh.setInt(4, v.getCol());
                    psVeh.setInt(5, v.getLength());
                    psVeh.setString(6, v.getOrientation().name());
                    psVeh.setString(7, v.getRole().name());
                    psVeh.addBatch();
                }
                psVeh.executeBatch();
                conn.commit();
                LOGGER.info("Saved board '{}' ({} vehicles) to database.", boardName, board.getVehicles().size());
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save board '" + boardName + "' to database", e);
        }
    }

    /**
     * Loads a saved board by name from the SQLite database.
     *
     * @param boardName name of the saved board
     * @return Optional containing the reconstructed {@link Board}, or empty if not found
     */
    public Optional<Board> loadBoard(String boardName) {
        String selectBoard = "SELECT * FROM boards WHERE name = ?;";
        String selectVehicles = "SELECT * FROM board_vehicles WHERE board_name = ?;";

        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             PreparedStatement psBoard = conn.prepareStatement(selectBoard);
             PreparedStatement psVeh = conn.prepareStatement(selectVehicles)) {

            psBoard.setString(1, boardName);
            try (ResultSet rsBoard = psBoard.executeQuery()) {
                if (!rsBoard.next()) {
                    return Optional.empty();
                }

                Board board = new Board(
                        rsBoard.getInt("rows"),
                        rsBoard.getInt("cols"),
                        rsBoard.getInt("exit_a_row"),
                        rsBoard.getInt("exit_a_col"),
                        rsBoard.getInt("exit_b_row"),
                        rsBoard.getInt("exit_b_col")
                );

                psVeh.setString(1, boardName);
                try (ResultSet rsVeh = psVeh.executeQuery()) {
                    while (rsVeh.next()) {
                        char id = rsVeh.getString("vehicle_id").charAt(0);
                        int r = rsVeh.getInt("row_idx");
                        int c = rsVeh.getInt("col_idx");
                        int len = rsVeh.getInt("length");
                        Orientation orientation = Orientation.valueOf(rsVeh.getString("orientation"));
                        Vehicle.Role role = Vehicle.Role.valueOf(rsVeh.getString("role"));
                        board.addVehicle(new Vehicle(id, r, c, len, orientation, role));
                    }
                }
                LOGGER.info("Loaded board '{}' from database.", boardName);
                return Optional.of(board);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load board '" + boardName + "' from database", e);
        }
    }

    /**
     * Lists the names of all boards currently saved in the database.
     *
     * @return list of saved board names
     */
    public List<String> listSavedBoards() {
        List<String> names = new ArrayList<>();
        String sql = "SELECT name FROM boards ORDER BY name;";
        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                names.add(rs.getString("name"));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to list saved boards", e);
        }
        return names;
    }
}