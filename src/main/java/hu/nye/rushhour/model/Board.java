package hu.nye.rushhour.model;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Represents an N x M rectangular Rush Hour game board with two player exits.
 */
public class Board {

    private final int rows; // N
    private final int cols; // M
    private final int exitARow;
    private final int exitACol;
    private final int exitBRow;
    private final int exitBCol;
    private final Map<Character, Vehicle> vehicles;

    /**
     * Creates a new empty N x M board with designated exit coordinates on the grid margin.
     *
     * @param rows     number of rows (N)
     * @param cols     number of columns (M)
     * @param exitARow target exit row for Hero Car A (Human)
     * @param exitACol target exit column for Hero Car A (Human)
     * @param exitBRow target exit row for Hero Car B (Machine)
     * @param exitBCol target exit column for Hero Car B (Machine)
     */
    public Board(int rows, int cols, int exitARow, int exitACol, int exitBRow, int exitBCol) {
        if (rows < 2 || cols < 2) {
            throw new IllegalArgumentException("Board dimensions must be at least 2x2.");
        }
        this.rows = rows;
        this.cols = cols;
        this.exitARow = exitARow;
        this.exitACol = exitACol;
        this.exitBRow = exitBRow;
        this.exitBCol = exitBCol;
        this.vehicles = new LinkedHashMap<>();
    }

    /**
     * Creates a deep copy of the board and all vehicles currently placed on it.
     *
     * @return cloned {@link Board} instance
     */
    public Board copy() {
        Board clone = new Board(rows, cols, exitARow, exitACol, exitBRow, exitBCol);
        for (Vehicle v : vehicles.values()) {
            clone.vehicles.put(v.getId(), v.copy());
        }
        return clone;
    }

    /**
     * Places a vehicle on the board after verifying boundaries and non-overlapping cells.
     *
     * @param vehicle the vehicle to add
     * @throws IllegalArgumentException if the vehicle ID already exists, goes out of bounds, or overlaps
     */
    public void addVehicle(Vehicle vehicle) {
        if (vehicles.containsKey(vehicle.getId())) {
            throw new IllegalArgumentException("Duplicate vehicle ID: " + vehicle.getId());
        }
        if (!fitsWithinBounds(vehicle.getRow(), vehicle.getCol(), vehicle.getLength(), vehicle.getOrientation())) {
            throw new IllegalArgumentException("Vehicle " + vehicle.getId() + " exceeds board boundaries.");
        }
        if (overlapsAny(vehicle.getId(), vehicle.getRow(), vehicle.getCol(), vehicle.getLength(), vehicle.getOrientation())) {
            throw new IllegalArgumentException("Vehicle " + vehicle.getId() + " overlaps an existing vehicle.");
        }
        vehicles.put(vehicle.getId(), vehicle);
    }

    /**
     * Removes a vehicle by its ID (used in the board editor).
     *
     * @param id vehicle identifier
     * @return true if the vehicle existed and was removed
     */
    public boolean removeVehicle(char id) {
        return vehicles.remove(Character.toUpperCase(id)) != null;
    }

    /**
     * Checks whether a vehicle placement lies completely inside the N x M grid.
     *
     * @param row         starting row
     * @param col         starting column
     * @param length      vehicle length
     * @param orientation vehicle orientation
     * @return true if all occupied cells are inside [0..rows-1, 0..cols-1]
     */
    public boolean fitsWithinBounds(int row, int col, int length, Orientation orientation) {
        if (row < 0 || col < 0) {
            return false;
        }
        if (orientation == Orientation.HORIZONTAL) {
            return row < rows && (col + length) <= cols;
        } else {
            return col < cols && (row + length) <= rows;
        }
    }

    /**
     * Checks whether placing a vehicle at the given coordinates collides with any other vehicle.
     *
     * @param ignoreId    ID of the vehicle being moved/checked (so it doesn't collide with itself)
     * @param row         candidate starting row
     * @param col         candidate starting column
     * @param length      vehicle length
     * @param orientation vehicle orientation
     * @return true if any occupied cell intersects another vehicle
     */
    public boolean overlapsAny(char ignoreId, int row, int col, int length, Orientation orientation) {
        char[][] grid = buildOccupancyGrid(ignoreId);
        for (int i = 0; i < length; i++) {
            int r = (orientation == Orientation.HORIZONTAL) ? row : row + i;
            int c = (orientation == Orientation.HORIZONTAL) ? col + i : col;
            if (grid[r][c] != '.') {
                return true;
            }
        }
        return false;
    }

    /**
     * Builds a 2D character matrix representing the current board occupancy.
     *
     * @param ignoreId optional vehicle ID to omit from the matrix (pass '\0' to include all)
     * @return N x M char array where '.' denotes an empty cell
     */
    public char[][] buildOccupancyGrid(char ignoreId) {
        char[][] grid = new char[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                grid[r][c] = '.';
            }
        }
        for (Vehicle v : vehicles.values()) {
            if (v.getId() == Character.toUpperCase(ignoreId)) {
                continue;
            }
            for (int i = 0; i < v.getLength(); i++) {
                int r = (v.getOrientation() == Orientation.HORIZONTAL) ? v.getRow() : v.getRow() + i;
                int c = (v.getOrientation() == Orientation.HORIZONTAL) ? v.getCol() + i : v.getCol();
                grid[r][c] = v.getId();
            }
        }
        return grid;
    }

    /**
     * Retrieves a vehicle by its ID.
     *
     * @param id vehicle identifier
     * @return Optional containing the vehicle if present
     */
    public Optional<Vehicle> getVehicle(char id) {
        return Optional.ofNullable(vehicles.get(Character.toUpperCase(id)));
    }

    /**
     * Finds the Hero Car matching the specified role.
     *
     * @param role HERO_A or HERO_B
     * @return Optional containing the matching Hero Car
     */
    public Optional<Vehicle> getHeroVehicle(Vehicle.Role role) {
        return vehicles.values().stream()
                .filter(v -> v.getRole() == role)
                .findFirst();
    }

    public Collection<Vehicle> getVehicles() {
        return vehicles.values();
    }

    public int getRows() {
        return rows;
    }

    public int getCols() {
        return cols;
    }

    public int getExitARow() {
        return exitARow;
    }

    public int getExitACol() {
        return exitACol;
    }

    public int getExitBRow() {
        return exitBRow;
    }

    public int getExitBCol() {
        return exitBCol;
    }
}