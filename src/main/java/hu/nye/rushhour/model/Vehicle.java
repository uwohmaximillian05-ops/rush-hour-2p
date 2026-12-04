package hu.nye.rushhour.model;

import java.util.Objects;

/**
 * Represents a sliding vehicle on the Rush Hour grid.
 */
public class Vehicle {

    /**
     * Identifies whether a vehicle is a neutral obstacle or a player's Hero Car.
     */
    public enum Role {
        NONE,
        HERO_A, // Human player's target car
        HERO_B  // Machine opponent's target car
    }

    private final char id;
    private final int length;
    private final Orientation orientation;
    private final Role role;
    private int row; // 0-based top/left anchor row
    private int col; // 0-based top/left anchor column

    /**
     * Constructs a new vehicle with validated properties.
     *
     * @param id          unique single-character identifier (e.g., 'A', 'B', 'X')
     * @param row         0-based starting row of the vehicle's anchor cell
     * @param col         0-based starting column of the vehicle's anchor cell
     * @param length      number of contiguous cells occupied (typically 2 or 3)
     * @param orientation fixed sliding axis (HORIZONTAL or VERTICAL)
     * @param role        player ownership role (NONE, HERO_A, or HERO_B)
     */
    public Vehicle(char id, int row, int col, int length, Orientation orientation, Role role) {
        if (length < 1) {
            throw new IllegalArgumentException("Vehicle length must be at least 1.");
        }
        this.id = Character.toUpperCase(id);
        this.row = row;
        this.col = col;
        this.length = length;
        this.orientation = Objects.requireNonNull(orientation, "Orientation cannot be null");
        this.role = Objects.requireNonNull(role, "Role cannot be null");
    }

    /**
     * Creates a deep copy of this vehicle so board states can be simulated safely.
     *
     * @return a new {@link Vehicle} instance with identical state
     */
    public Vehicle copy() {
        return new Vehicle(this.id, this.row, this.col, this.length, this.orientation, this.role);
    }

    /**
     * Moves the vehicle along its fixed orientation by a signed offset.
     *
     * @param delta positive for right/down, negative for left/up
     */
    public void slide(int delta) {
        if (orientation == Orientation.HORIZONTAL) {
            this.col += delta;
        } else {
            this.row += delta;
        }
    }

    public char getId() {
        return id;
    }

    public int getLength() {
        return length;
    }

    public Orientation getOrientation() {
        return orientation;
    }

    public Role getRole() {
        return role;
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    public void setPosition(int row, int col) {
        this.row = row;
        this.col = col;
    }

    @Override
    public String toString() {
        return String.format("Vehicle[%c, role=%s, pos=(%d,%d), len=%d, %s]",
                id, role, row, col, length, orientation);
    }
}