package hu.nye.rushhour.ui;

import hu.nye.rushhour.model.Board;
import hu.nye.rushhour.model.Vehicle;

/**
 * Renders an N x M Rush Hour board cleanly to the console with lettered columns and numbered rows.
 */
public class BoardRenderer {

    /**
     * Builds a formatted ASCII representation of the board state.
     *
     * @param board the board to render
     * @return multi-line string ready for console output
     */
    public String render(Board board) {
        StringBuilder sb = new StringBuilder();
        char[][] grid = board.buildOccupancyGrid('\0');

        // Column header: a b c ...
        sb.append("\n     ");
        for (int c = 0; c < board.getCols(); c++) {
            sb.append((char) ('a' + c)).append(' ');
        }
        sb.append("\n   +-");
        sb.append("--".repeat(board.getCols()));
        sb.append("+\n");

        for (int r = 0; r < board.getRows(); r++) {
            // Left margin indicator for Exit B or Exit A
            String leftMargin = "  ";
            if (board.getExitBRow() == r && board.getExitBCol() == 0) {
                leftMargin = "B<";
            } else if (board.getExitARow() == r && board.getExitACol() == 0) {
                leftMargin = "A<";
            }

            sb.append(String.format("%2d%s| ", r + 1, leftMargin));
            for (int c = 0; c < board.getCols(); c++) {
                sb.append(grid[r][c]).append(' ');
            }

            // Right margin indicator for Exit A or Exit B
            String rightMargin = "";
            if (board.getExitARow() == r && board.getExitACol() == board.getCols() - 1) {
                rightMargin = " > EXIT A (Human)";
            } else if (board.getExitBRow() == r && board.getExitBCol() == board.getCols() - 1) {
                rightMargin = " > EXIT B (Machine)";
            } else if (board.getExitBRow() == r && board.getExitBCol() == 0) {
                rightMargin = "   (Exit B is on left at " + (r + 1) + "a)";
            }

            sb.append("|").append(rightMargin).append("\n");
        }

        sb.append("   +-");
        sb.append("--".repeat(board.getCols()));
        sb.append("+\n");

        sb.append(String.format("Legend: Hero A -> (%d%c) | Hero B -> (%d%c)\n",
                board.getExitARow() + 1, (char) ('a' + board.getExitACol()),
                board.getExitBRow() + 1, (char) ('a' + board.getExitBCol())));

        sb.append("Vehicles: ");
        for (Vehicle v : board.getVehicles()) {
            sb.append(String.format("[%c:%s,len=%d] ",
                    v.getId(), v.getOrientation() == hu.nye.rushhour.model.Orientation.HORIZONTAL ? "H" : "V", v.getLength()));
        }
        sb.append("\n");
        return sb.toString();
    }
}