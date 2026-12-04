package hu.nye.rushhour.model;

/**
 * Represents a single sliding action performed on a vehicle.
 *
 * @param vehicleId the identifier of the vehicle to slide
 * @param delta     number of cells to slide (positive = right/down, negative = left/up)
 */
public record Move(char vehicleId, int delta) {

    /**
     * Returns a human-readable description of the move (e.g., "A right 2").
     *
     * @param orientation the orientation of the moved vehicle
     * @return formatted direction and step count
     */
    public String describe(Orientation orientation) {
        String dir = (orientation == Orientation.HORIZONTAL)
                ? (delta > 0 ? "RIGHT" : "LEFT")
                : (delta > 0 ? "DOWN" : "UP");
        return String.format("Vehicle %c -> %s by %d", vehicleId, dir, Math.abs(delta));
    }
}