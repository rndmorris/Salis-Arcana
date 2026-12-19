package dev.rndmorris.salisarcana.lib;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Stack;

import javax.annotation.Nonnull;

import thaumcraft.common.lib.utils.HexUtils;

public class HexHelper {

    /**
     * Determines whether there exists a path that connects all specified nodes.
     *
     * @param grid  The hex grid to work with.
     * @param nodes The nodes that should be connected. Each position must also exist in grid.
     */
    public static boolean allNodesConnected(@Nonnull Set<String> grid, @Nonnull List<HexUtils.Hex> nodes) {
        // DFS-based node traversal that starts at the one of the nodes and ensures that all others are reached
        final Stack<HexUtils.Hex> toVisit = new Stack<>();
        toVisit.push(nodes.get(0));
        final Set<String> visited = new HashSet<>();
        final List<HexUtils.Hex> toFind = new ArrayList<>(nodes);

        while (!toVisit.empty()) {
            final HexUtils.Hex hex = toVisit.pop();
            if (!visited.contains(hex.toString())) {
                visited.add(hex.toString());

                // `Hex` does not override `Object#equals`, it has a `Hex#equals` method that should be used instead.
                // `toFind.remove(hex)` would remove by the default object identity equality, but we need hex equality.
                toFind.removeIf(h -> h.equals(hex));
                if (toFind.isEmpty()) {
                    return true;
                }

                for (int d = 0; d < 6; d++) {
                    final HexUtils.Hex neighbor = hex.getNeighbour(d);
                    if (grid.contains(neighbor.toString())) {
                        toVisit.push(neighbor);
                    }
                }
            }
        }

        return false;
    }
}
