package dev.rndmorris.salisarcana.lib;

import java.util.*;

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
        final var toVisit = new Stack<HexUtils.Hex>();
        toVisit.push(nodes.get(0));
        final var visited = new HashSet<String>();
        final var toFind = new ArrayList<>(nodes);

        while (!toVisit.empty()) {
            final var hex = toVisit.pop();
            if (!visited.contains(hex.toString())) {
                visited.add(hex.toString());

                // not normal List.remove because this is specifically using Hex.equals, not Object.equals
                toFind.removeIf(h -> h.equals(hex));
                if (toFind.isEmpty()) {
                    return true;
                }

                for (int d = 0; d < 6; d++) {
                    final var neighbor = hex.getNeighbour(d);
                    if (grid.contains(neighbor.toString())) {
                        toVisit.push(neighbor);
                    }
                }
            }
        }

        return false;
    }
}
