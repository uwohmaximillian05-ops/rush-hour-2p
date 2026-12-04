package hu.nye.rushhour.ui;

import hu.nye.rushhour.engine.PlayerStrategy;
import hu.nye.rushhour.engine.RushHourEngine;
import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Move;
import hu.nye.rushhour.model.Orientation;
import hu.nye.rushhour.model.Vehicle;

import java.util.Optional;
import java.util.Scanner;

/**
 * Console-based {@link PlayerStrategy} prompting the human user for valid vehicle moves.
 */
public class HumanPlayerStrategy implements PlayerStrategy {

    private final Scanner scanner;
    private final RushHourEngine engine;

    /**
     * Constructs a human console player.
     *
     * @param scanner input scanner
     * @param engine  game engine for move validation
     */
    public HumanPlayerStrategy(Scanner scanner, RushHourEngine engine) {
        this.scanner = scanner;
        this.engine = engine;
    }

    @Override
    public Move chooseMove(Board board) {
        while (true) {
            System.out.print("Your turn! Enter move (e.g., 'A 2' for right/down 2, 'C -1' for left/up 1): ");
            String line = scanner.nextLine().trim();
            String[] parts = line.split("\\s+");

            if (parts.length != 2 || parts[0].length() != 1) {
                System.out.println("Invalid format. Type <VehicleID> <Steps>, e.g., A 3 or D -2.");
                continue;
            }

            char id = Character.toUpperCase(parts[0].charAt(0));
            Optional<Vehicle> vehicleOpt = board.getVehicle(id);
            if (vehicleOpt.isEmpty()) {
                System.out.println("No vehicle with ID '" + id + "' exists on the board.");
                continue;
            }

            int delta;
            try {
                delta = Integer.parseInt(parts[1]);
            } catch (NumberFormatException e) {
                System.out.println("Steps must be a non-zero integer (positive = right/down, negative = left/up).");
                continue;
            }

            Move candidate = new Move(id, delta);
            if (!engine.isValidMove(board, candidate)) {
                Orientation o = vehicleOpt.get().getOrientation();
                System.out.println("Illegal move! Vehicle " + id + " (" + o + ") cannot slide " + delta + " steps (blocked or out of bounds).");
                continue;
            }
            return candidate;
        }
    }

    @Override
    public String getName() {
        return "Human (Hero A)";
    }
}