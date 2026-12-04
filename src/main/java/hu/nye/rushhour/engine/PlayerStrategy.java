package hu.nye.rushhour.engine;

import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Move;

/**
 * Strategy interface representing a decision-maker (Human or AI) in Two-Player Rush Hour.
 */
public interface PlayerStrategy {

    /**
     * Selects the next valid move given the current board state.
     *
     * @param board the current game board
     * @return chosen {@link Move}
     */
    Move chooseMove(Board board);

    /**
     * Returns the display name of this player.
     *
     * @return player label
     */
    String getName();
}