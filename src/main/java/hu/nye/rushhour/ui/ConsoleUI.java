package hu.nye.rushhour.ui;

import hu.nye.rushhour.engine.BoardObservable;
import hu.nye.rushhour.engine.PlayerStrategy;
import hu.nye.rushhour.engine.RandomBotStrategy;
import hu.nye.rushhour.engine.RushHourEngine;
import hu.nye.rushhour.io.BoardFactory;
import hu.nye.rushhour.io.BoardRepository;
import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Move;
import hu.nye.rushhour.model.Orientation;
import hu.nye.rushhour.model.Vehicle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Scanner;

/**
 * Command-line interface providing game play, board editing, and SQLite persistence workflows.
 */
public class ConsoleUI {

    private static final Logger LOGGER = LoggerFactory.getLogger(ConsoleUI.class);

    private final Scanner scanner;
    private final RushHourEngine engine;
    private final BoardFactory boardFactory;
    private final BoardRepository repository;
    private final BoardRenderer renderer;
    private Board activeBoard;

    /**
     * Constructs the Console UI controller.
     *
     * @param initialBoard starting board state
     * @param engine       core game engine
     * @param boardFactory board loader/factory
     * @param repository   SQLite JDBC repository
     */
    public ConsoleUI(Board initialBoard, RushHourEngine engine, BoardFactory boardFactory, BoardRepository repository) {
        this.scanner = new Scanner(System.in);
        this.activeBoard = initialBoard;
        this.engine = engine;
        this.boardFactory = boardFactory;
        this.repository = repository;
        this.renderer = new BoardRenderer();
    }

    /**
     * Runs the main application menu loop.
     */
    public void start() {
        System.out.println("=== TWO-PLAYER RUSH HOUR (BPI1116) ===");
        while (true) {
            System.out.println("\nMain Menu:");
            System.out.println("  1. Play Two-Player Game (Human vs. Machine)");
            System.out.println("  2. Board Editor (Edit current board or create custom N x M board)");
            System.out.println("  3. Save Current Board to SQLite Database");
            System.out.println("  4. Load Board from SQLite Database");
            System.out.println("  5. Load Board from File (or reset to default)");
            System.out.println("  0. Exit");
            System.out.print("Select an option: ");

            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1" -> playGame(activeBoard.copy());
                case "2" -> runBoardEditor();
                case "3" -> saveCurrentBoard();
                case "4" -> loadSavedBoard();
                case "5" -> loadFromFileOrReset();
                case "0" -> {
                    System.out.println("Goodbye!");
                    return;
                }
                default -> System.out.println("Unknown option. Please enter 0-5.");
            }
        }
    }

    /**
     * Executes a full turn-based match between Human (first move) and Random AI.
     *
     * @param gameBoard cloned board instance for the match
     */
    private void playGame(Board gameBoard) {
        if (gameBoard.getHeroVehicle(Vehicle.Role.HERO_A).isEmpty()
                || gameBoard.getHeroVehicle(Vehicle.Role.HERO_B).isEmpty()) {
            System.out.println("Cannot start game: Board must contain both HERO_A and HERO_B vehicles!");
            return;
        }

        PlayerStrategy human = new HumanPlayerStrategy(scanner, engine);
        PlayerStrategy bot = new RandomBotStrategy(engine, new Random());
        BoardObservable observable = new BoardObservable();
        observable.addListener((player, move, board) ->
                LOGGER.info("[Game Event] {} played {}", player, move));

        PlayerStrategy currentPlayer = human; // Human makes the first move
        int turn = 1;

        LOGGER.info("Starting new Two-Player Rush Hour match ({}x{}).", gameBoard.getRows(), gameBoard.getCols());

        while (true) {
            System.out.println("\n--- Turn " + turn + " | " + currentPlayer.getName() + " ---");
            System.out.print(renderer.render(gameBoard));

            Optional<Vehicle.Role> winner = engine.checkWinner(gameBoard);
            if (winner.isPresent()) {
                announceWinner(winner.get());
                return;
            }

            List<Move> allMoves = engine.getAllValidMoves(gameBoard);
            if (allMoves.isEmpty()) {
                System.out.println("Stalemate! No valid moves remaining on the board.");
                LOGGER.info("Game ended in stalemate on turn {}.", turn);
                return;
            }

            Move chosenMove = currentPlayer.chooseMove(gameBoard);
            Vehicle movedVehicle = gameBoard.getVehicle(chosenMove.vehicleId()).orElseThrow();
            engine.applyMove(gameBoard, chosenMove);
            observable.notifyMove(currentPlayer.getName(), chosenMove, gameBoard);

            System.out.println(currentPlayer.getName() + " moved: " + chosenMove.describe(movedVehicle.getOrientation()));

            winner = engine.checkWinner(gameBoard);
            if (winner.isPresent()) {
                System.out.print(renderer.render(gameBoard));
                announceWinner(winner.get());
                return;
            }

            currentPlayer = (currentPlayer == human) ? bot : human;
            turn++;
        }
    }

    private void announceWinner(Vehicle.Role winner) {
        String msg = (winner == Vehicle.Role.HERO_A)
                ? "CONGRATULATIONS! Human (Hero Car A) reached the exit and WON!"
                : "MACHINE WINS! Hero Car B reached its exit first.";
        System.out.println("\n==========================================");
        System.out.println(msg);
        System.out.println("==========================================");
        LOGGER.info("Game finished. Winner: {}", winner);
    }

    /**
     * Interactive board editor allowing users to resize, add, or remove vehicles.
     */
    private void runBoardEditor() {
        while (true) {
            System.out.println("\n--- BOARD EDITOR ---");
            System.out.print(renderer.render(activeBoard));
            System.out.println("Editor Options:");
            System.out.println("  1. Create new empty N x M board");
            System.out.println("  2. Add vehicle");
            System.out.println("  3. Remove vehicle");
            System.out.println("  4. Save edited board to SQLite DB");
            System.out.println("  0. Back to Main Menu");
            System.out.print("Editor choice: ");

            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1" -> createEmptyCustomBoard();
                case "2" -> addVehicleViaEditor();
                case "3" -> removeVehicleViaEditor();
                case "4" -> saveCurrentBoard();
                case "0" -> {
                    return;
                }
                default -> System.out.println("Invalid editor option.");
            }
        }
    }

    private void createEmptyCustomBoard() {
        try {
            System.out.print("Enter rows (N, e.g., 6): ");
            int rows = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("Enter cols (M, e.g., 12): ");
            int cols = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("Enter Exit A row (1.." + rows + "): ");
            int exitARow = Integer.parseInt(scanner.nextLine().trim()) - 1;
            System.out.print("Enter Exit A col letter (a.." + (char) ('a' + cols - 1) + "): ");
            int exitACol = Character.toLowerCase(scanner.nextLine().trim().charAt(0)) - 'a';
            System.out.print("Enter Exit B row (1.." + rows + "): ");
            int exitBRow = Integer.parseInt(scanner.nextLine().trim()) - 1;
            System.out.print("Enter Exit B col letter (a.." + (char) ('a' + cols - 1) + "): ");
            int exitBCol = Character.toLowerCase(scanner.nextLine().trim().charAt(0)) - 'a';

            activeBoard = new Board(rows, cols, exitARow, exitACol, exitBRow, exitBCol);
            LOGGER.info("Created new empty {}x{} custom board in editor.", rows, cols);
        } catch (Exception e) {
            System.out.println("Error creating board: " + e.getMessage());
        }
    }

    private void addVehicleViaEditor() {
        try {
            System.out.print("Vehicle ID (single letter, e.g., A, B, X): ");
            char id = Character.toUpperCase(scanner.nextLine().trim().charAt(0));
            System.out.print("Start row (1.." + activeBoard.getRows() + "): ");
            int row = Integer.parseInt(scanner.nextLine().trim()) - 1;
            System.out.print("Start col letter (a.." + (char) ('a' + activeBoard.getCols() - 1) + "): ");
            int col = Character.toLowerCase(scanner.nextLine().trim().charAt(0)) - 'a';
            System.out.print("Length (2 or 3): ");
            int len = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("Orientation (H for Horizontal, V for Vertical): ");
            Orientation orientation = scanner.nextLine().trim().equalsIgnoreCase("H")
                    ? Orientation.HORIZONTAL : Orientation.VERTICAL;
            System.out.print("Role (A = Hero A, B = Hero B, N = Neutral obstacle): ");
            String roleInput = scanner.nextLine().trim().toUpperCase();
            Vehicle.Role role = switch (roleInput) {
                case "A" -> Vehicle.Role.HERO_A;
                case "B" -> Vehicle.Role.HERO_B;
                default -> Vehicle.Role.NONE;
            };

            activeBoard.addVehicle(new Vehicle(id, row, col, len, orientation, role));
            System.out.println("Vehicle " + id + " added!");
        } catch (Exception e) {
            System.out.println("Could not add vehicle: " + e.getMessage());
        }
    }

    private void removeVehicleViaEditor() {
        System.out.print("Enter Vehicle ID to remove: ");
        String input = scanner.nextLine().trim();
        if (!input.isEmpty() && activeBoard.removeVehicle(input.charAt(0))) {
            System.out.println("Removed vehicle " + Character.toUpperCase(input.charAt(0)));
        } else {
            System.out.println("Vehicle not found.");
        }
    }

    private void saveCurrentBoard() {
        System.out.print("Enter a name to save this board in SQLite DB: ");
        String name = scanner.nextLine().trim();
        if (name.isEmpty()) {
            System.out.println("Board name cannot be empty.");
            return;
        }
        repository.saveBoard(name, activeBoard);
        System.out.println("Board '" + name + "' saved to SQLite database!");
    }

    private void loadSavedBoard() {
        List<String> saved = repository.listSavedBoards();
        if (saved.isEmpty()) {
            System.out.println("No saved boards found in database.");
            return;
        }
        System.out.println("Saved boards: " + String.join(", ", saved));
        System.out.print("Enter board name to load: ");
        String name = scanner.nextLine().trim();
        repository.loadBoard(name).ifPresentOrElse(
                loaded -> {
                    activeBoard = loaded;
                    System.out.println("Loaded board '" + name + "'!");
                },
                () -> System.out.println("Board '" + name + "' not found.")
        );
    }

    private void loadFromFileOrReset() {
        System.out.print("Enter path to level file (or press Enter for default 6x12 board): ");
        String path = scanner.nextLine().trim();
        activeBoard = boardFactory.createBoardFromFileOrDefault(path);
        System.out.println("Board loaded.");
    }
}