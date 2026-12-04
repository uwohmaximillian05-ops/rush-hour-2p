package hu.nye.rushhour.engine;

import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Move;
import hu.nye.rushhour.model.Orientation;
import hu.nye.rushhour.model.Vehicle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Core game engine handling move validation, state transitions, move generation, and win detection.
 */
public class RushHourEngine {

    private static final Logger LOGGER = LoggerFactory.getLogger(RushHourEngine.class);

    /**
     * Checks whether a proposed move is legal on the given board.
     * A vehicle can slide any non-zero number of contiguous empty cells along its fixed axis,
     * provided it stays inside the N x M grid without jumping or overlapping.
     *
     * @param board current board state
     * @param move  proposed sliding move
     * @return true if the move is strictly legal
     */
    public boolean isValidMove(Board board, Move move) {
        if (move == null || move.delta() == 0) {
            return false;
        }
        Optional<Vehicle> optVehicle = board.getVehicle(move.vehicleId());
        if (optVehicle.isEmpty()) {
            return false;
        }

        Vehicle v = optVehicle.get();
        int step = Integer.signum(move.delta()); // +1 or -1
        int steps = Math.abs(move.delta());

        for (int s = 1; s <= steps; s++) {
            int testRow = (v.getOrientation() == Orientation.VERTICAL) ? v.getRow() + (s * step) : v.getRow();
            int testCol = (v.getOrientation() == Orientation.HORIZONTAL) ? v.getCol() + (s * step) : v.getCol();

            if (!board.fitsWithinBounds(testRow, testCol, v.getLength(), v.getOrientation())) {
                return false;
            }
            if (board.overlapsAny(v.getId(), testRow, testCol, v.getLength(), v.getOrientation())) {
                return false;
            }
        }
        return true;
    }

    /**
     * Applies a validated move to the board in place.
     *
     * @param board target board
     * @param move  move to execute
     * @throws IllegalArgumentException if the move is invalid
     */
    public void applyMove(Board board, Move move) {
        if (!isValidMove(board, move)) {
            throw new IllegalArgumentException("Invalid move attempted: " + move);
        }
        Vehicle v = board.getVehicle(move.vehicleId()).orElseThrow();
        v.slide(move.delta());
        LOGGER.info("Executed move: {}", move.describe(v.getOrientation()));
    }

    /**
     * Generates all legal 1-turn moves across every vehicle on the board.
     * Used by the random machine opponent to build the reachable 1-ply state space.
     *
     * @param board current board state
     * @return list of all valid {@link Move} objects
     */
    public List<Move> getAllValidMoves(Board board) {
        List<Move> validMoves = new ArrayList<>();
        int maxSpan = Math.max(board.getRows(), board.getCols());

        for (Vehicle v : board.getVehicles()) {
            for (int d = -1; d >= -maxSpan; d--) {
                Move candidate = new Move(v.getId(), d);
                if (isValidMove(board, candidate)) {
                    validMoves.add(candidate);
                } else {
                    break;
                }
            }
            for (int d = 1; d <= maxSpan; d++) {
                Move candidate = new Move(v.getId(), d);
                if (isValidMove(board, candidate)) {
                    validMoves.add(candidate);
                } else {
                    break;
                }
            }
        }
        return validMoves;
    }

    /**
     * Checks if either player's Hero Car has reached its designated margin exit cell.
     *
     * @param board current board state
     * @return Optional containing the winning {@link Vehicle.Role} (HERO_A or HERO_B), or empty if ongoing
     */
    public Optional<Vehicle.Role> checkWinner(Board board) {
        Optional<Vehicle> heroA = board.getHeroVehicle(Vehicle.Role.HERO_A);
        if (heroA.isPresent() && occupiesCell(heroA.get(), board.getExitARow(), board.getExitACol())) {
            return Optional.of(Vehicle.Role.HERO_A);
        }

        Optional<Vehicle> heroB = board.getHeroVehicle(Vehicle.Role.HERO_B);
        if (heroB.isPresent() && occupiesCell(heroB.get(), board.getExitBRow(), board.getExitBCol())) {
            return Optional.of(Vehicle.Role.HERO_B);
        }

        return Optional.empty();
    }

    private boolean occupiesCell(Vehicle v, int targetRow, int targetCol) {
        for (int i = 0; i < v.getLength(); i++) {
            int r = (v.getOrientation() == Orientation.HORIZONTAL) ? v.getRow() : v.getRow() + i;
            int c = (v.getOrientation() == Orientation.HORIZONTAL) ? v.getCol() + i : v.getCol();
            if (r == targetRow && c == targetCol) {
                return true;
            }
        }
        return false;
    }
}