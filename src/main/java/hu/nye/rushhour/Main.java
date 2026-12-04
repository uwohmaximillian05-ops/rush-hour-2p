package hu.nye.rushhour;

import hu.nye.rushhour.engine.RushHourEngine;
import hu.nye.rushhour.io.BoardFactory;
import hu.nye.rushhour.io.BoardRepository;
import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.ui.ConsoleUI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Application entry point wiring together the game engine, board factory, SQLite repository, and CLI.
 */
public class Main {

    private static final Logger LOGGER = LoggerFactory.getLogger(Main.class);
    private static final String DEFAULT_DB_URL = "jdbc:sqlite:rushhour.db";

    /**
     * Launches the Two-Player Rush Hour console application.
     *
     * @param args optional command-line arguments; {@code args[0]} may specify a board file path
     */
    public static void main(String[] args) {
        String levelFilePath = (args.length > 0) ? args[0] : null;
        LOGGER.info("Launching Two-Player Rush Hour...");

        BoardFactory boardFactory = new BoardFactory();
        Board initialBoard = boardFactory.createBoardFromFileOrDefault(levelFilePath);

        RushHourEngine engine = new RushHourEngine();
        BoardRepository repository = new BoardRepository(DEFAULT_DB_URL);

        ConsoleUI ui = new ConsoleUI(initialBoard, engine, boardFactory, repository);
        ui.start();
    }
}