package hu.nye.rushhour;

import hu.nye.rushhour.engine.RandomBotStrategy;
import hu.nye.rushhour.engine.RushHourEngine;
import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Move;
import hu.nye.rushhour.model.Orientation;
import hu.nye.rushhour.model.Vehicle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Exhaustive unit test suite verifying Rush Hour game rules, collision detection,
 * win conditions, and AI state generation.
 */
class RushHourEngineTest {

    private RushHourEngine engine;
    private Board board;

    @BeforeEach
    void setUp() {
        engine = new RushHourEngine();
        // 6x12 board: Exit A at (2, 11), Exit B at (3, 0)
        board = new Board(6, 12, 2, 11, 3, 0);
        board.addVehicle(new Vehicle('A', 2, 1, 2, Orientation.HORIZONTAL, Vehicle.Role.HERO_A));
        board.addVehicle(new Vehicle('B', 3, 9, 2, Orientation.HORIZONTAL, Vehicle.Role.HERO_B));
        board.addVehicle(new Vehicle('C', 1, 5, 3, Orientation.VERTICAL, Vehicle.Role.NONE));
    }

    @Test
    void testValidLongSlideAlongAxis() {
        // Vehicle A starts at col 1 (occupies cols 1 and 2). Vehicle C is at col 5.
        // A can slide right by 2 cells to occupy cols 3 and 4.
        Move validSlide = new Move('A', 2);
        assertTrue(engine.isValidMove(board, validSlide));

        engine.applyMove(board, validSlide);
        Vehicle heroA = board.getVehicle('A').orElseThrow();
        assertEquals(3, heroA.getCol());
        assertEquals(2, heroA.getRow());
    }

    @Test
    void testVehicleCannotJumpOverObstacle() {
        // Vehicle C blocks col 5 on row 2. Sliding A right by 4 (to col 5) or 5 (to col 6) must fail.
        assertFalse(engine.isValidMove(board, new Move('A', 3)));
        assertFalse(engine.isValidMove(board, new Move('A', 5)));
        assertThrows(IllegalArgumentException.class, () -> engine.applyMove(board, new Move('A', 5)));
    }

    @Test
    void testVehicleCannotMoveOutsideGridBoundaries() {
        // Vehicle A starts at col 1; sliding left by -2 goes to col -1 (out of bounds)
        assertFalse(engine.isValidMove(board, new Move('A', -2)));
        // Vehicle B starts at col 9 (occupies 9 and 10); sliding right by +2 goes to col 11..12 (out of bounds)
        assertFalse(engine.isValidMove(board, new Move('B', 2)));
    }

    @Test
    void testZeroDeltaOrNonExistentVehicleIsInvalid() {
        assertFalse(engine.isValidMove(board, new Move('A', 0)));
        assertFalse(engine.isValidMove(board, new Move('Z', 1)));
        assertFalse(engine.isValidMove(board, null));
    }

    @Test
    void testNeutralObstacleCanBeMovedByEitherPlayer() {
        // Vertical vehicle C starts at row 1, length 3 (rows 1, 2, 3). Sliding down +2 moves it to rows 3, 4, 5.
        Move moveObstacle = new Move('C', 2);
        assertTrue(engine.isValidMove(board, moveObstacle));
        engine.applyMove(board, moveObstacle);
        assertEquals(3, board.getVehicle('C').orElseThrow().getRow());
    }

    @Test
    void testWinConditionForHeroA() {
        Board clearBoard = new Board(6, 12, 2, 11, 3, 0);
        clearBoard.addVehicle(new Vehicle('A', 2, 8, 2, Orientation.HORIZONTAL, Vehicle.Role.HERO_A));
        clearBoard.addVehicle(new Vehicle('B', 3, 8, 2, Orientation.HORIZONTAL, Vehicle.Role.HERO_B));

        assertTrue(engine.checkWinner(clearBoard).isEmpty());

        // Slide A right by 2 -> occupies cols 10 and 11 (Exit A is at 2, 11)
        engine.applyMove(clearBoard, new Move('A', 2));
        assertEquals(Optional.of(Vehicle.Role.HERO_A), engine.checkWinner(clearBoard));
    }

    @Test
    void testWinConditionForHeroB() {
        Board clearBoard = new Board(6, 12, 2, 11, 3, 0);
        clearBoard.addVehicle(new Vehicle('A', 2, 1, 2, Orientation.HORIZONTAL, Vehicle.Role.HERO_A));
        clearBoard.addVehicle(new Vehicle('B', 3, 3, 2, Orientation.HORIZONTAL, Vehicle.Role.HERO_B));

        // Slide B left by -3 -> occupies cols 0 and 1 (Exit B is at 3, 0)
        engine.applyMove(clearBoard, new Move('B', -3));
        assertEquals(Optional.of(Vehicle.Role.HERO_B), engine.checkWinner(clearBoard));
    }

    @Test
    void testAllValidMovesGenerationAndRandomBotSelection() {
        List<Move> allMoves = engine.getAllValidMoves(board);
        assertFalse(allMoves.isEmpty());
        for (Move m : allMoves) {
            assertTrue(engine.isValidMove(board, m), "Generated move must be valid: " + m);
        }

        RandomBotStrategy bot = new RandomBotStrategy(engine, new Random(42));
        Move botMove = bot.chooseMove(board);
        assertTrue(allMoves.contains(botMove));
    }

    @Test
    void testBoardDeepCopyIndependence() {
        Board copy = board.copy();
        engine.applyMove(copy, new Move('A', 1));

        // Original board must remain untouched
        assertEquals(1, board.getVehicle('A').orElseThrow().getCol());
        assertEquals(2, copy.getVehicle('A').orElseThrow().getCol());
    }
}