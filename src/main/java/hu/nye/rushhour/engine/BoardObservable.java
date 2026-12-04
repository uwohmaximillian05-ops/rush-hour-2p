package hu.nye.rushhour.engine;

import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Move;

import java.util.ArrayList;
import java.util.List;

/**
 * Observer-pattern publisher notifying registered listeners of board state changes.
 */
public class BoardObservable {

    /**
     * Listener interface for game events.
     */
    public interface GameListener {
        void onMoveExecuted(String playerName, Move move, Board updatedBoard);
    }

    private final List<GameListener> listeners = new ArrayList<>();

    /**
     * Registers a new listener.
     *
     * @param listener listener to notify
     */
    public void addListener(GameListener listener) {
        listeners.add(listener);
    }

    /**
     * Broadcasts a move event to all subscribed listeners.
     *
     * @param playerName   name of the player who moved
     * @param move         the move applied
     * @param updatedBoard the resulting board state
     */
    public void notifyMove(String playerName, Move move, Board updatedBoard) {
        for (GameListener listener : listeners) {
            listener.onMoveExecuted(playerName, move, updatedBoard);
        }
    }
}