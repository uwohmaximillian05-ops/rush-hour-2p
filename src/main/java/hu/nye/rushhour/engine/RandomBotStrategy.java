package hu.nye.rushhour.engine;

import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Move;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Random;

/**
 * Machine opponent strategy that generates all reachable 1-turn states
 * and selects one move randomly with uniform probability.
 */
public class RandomBotStrategy implements PlayerStrategy {

    private static final Logger LOGGER = LoggerFactory.getLogger(RandomBotStrategy.class);
    private final RushHourEngine engine;
    private final Random random;

    /**
     * Constructs a random bot using the provided game engine and random generator.
     *
     * @param engine game engine used to generate valid moves
     * @param random random number generator (injectable for deterministic unit testing)
     */
    public RandomBotStrategy(RushHourEngine engine, Random random) {
        this.engine = engine;
        this.random = random;
    }

    @Override
    public Move chooseMove(Board board) {
        List<Move> possibleMoves = engine.getAllValidMoves(board);
        if (possibleMoves.isEmpty()) {
            throw new IllegalStateException("Machine has no valid moves available.");
        }
        Move chosen = possibleMoves.get(random.nextInt(possibleMoves.size()));
        LOGGER.debug("Bot evaluated {} reachable moves and selected {}", possibleMoves.size(), chosen);
        return chosen;
    }

    @Override
    public String getName() {
        return "Machine (Random AI)";
    }
}