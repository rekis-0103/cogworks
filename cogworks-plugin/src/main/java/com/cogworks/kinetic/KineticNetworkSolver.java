package com.cogworks.kinetic;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/**
 * Pure-Java kinetic graph solver implementing Create Mod rotational force rules:
 * - Shaft-to-shaft propagation
 * - Small Cog <-> Small Cog meshing (-1x)
 * - Large Cog <-> Small Cog diagonal gear ratio (-2x / -0.5x)
 * - Large Cog <-> Large Cog 90-degree axis transfer
 * - Gearbox / Vertical Gearbox 4-way corner & opposite reversal
 * - Clutch redstone disconnect & Gearshift redstone reversal
 * - Stress Units (SU) summation & Overstress shutdown
 * - Loop Speed Conflict detection
 */
public final class KineticNetworkSolver {

    public static final float MAX_RPM = 256f;
    private static final float EPSILON = 1e-3f;

    public record NeighborEdge(KineticNode target, float ratio) {}

    public record SolveResult(
            int networkCount,
            List<BlockPos> overstressedNodes,
            List<BlockPos> conflictNodes
    ) {}

    /**
     * Solves rotational speed, stress, overstress, and conflicts across all nodes in a world map.
     */
    public SolveResult solveAll(Map<BlockPos, KineticNode> nodes) {
        for (KineticNode node : nodes.values()) {
            node.resetComputedState();
        }

        Set<BlockPos> visited = new HashSet<>();
        List<BlockPos> overstressedNodes = new ArrayList<>();
        List<BlockPos> conflictNodes = new ArrayList<>();
        long nextNetworkId = 1L;

        for (KineticNode start : nodes.values()) {
            if (visited.contains(start.pos())) {
                continue;
            }
            long netId = nextNetworkId++;
            solveComponent(start, netId, nodes, visited, overstressedNodes, conflictNodes);
        }

        return new SolveResult((int) (nextNetworkId - 1L), overstressedNodes, conflictNodes);
    }

    private void solveComponent(
            KineticNode start,
            long netId,
            Map<BlockPos, KineticNode> allNodes,
            Set<BlockPos> globalVisited,
            List<BlockPos> overstressedOut,
            List<BlockPos> conflictsOut
    ) {
        // Phase 1: BFS to discover connected component & relative speed ratios from start
        Map<BlockPos, Float> relativeSpeed = new HashMap<>();
        List<KineticNode> component = new ArrayList<>();
        Queue<KineticNode> queue = new ArrayDeque<>();
        boolean componentHasConflict = false;

        relativeSpeed.put(start.pos(), 1.0f);
        globalVisited.add(start.pos());
        queue.add(start);

        while (!queue.isEmpty()) {
            KineticNode current = queue.poll();
            component.add(current);
            float curRel = relativeSpeed.get(current.pos());

            for (NeighborEdge edge : findConnectedNeighbors(current, allNodes)) {
                KineticNode neighbor = edge.target();
                float expectedRel = curRel * edge.ratio();

                Float existingRel = relativeSpeed.get(neighbor.pos());
                if (existingRel == null) {
                    relativeSpeed.put(neighbor.pos(), expectedRel);
                    globalVisited.add(neighbor.pos());
                    queue.add(neighbor);
                } else if (Math.abs(existingRel - expectedRel) > EPSILON) {
                    componentHasConflict = true;
                }
            }
        }

        if (componentHasConflict) {
            for (KineticNode node : component) {
                node.applyComputedState(netId, 0f, false, true, 0f, 0f);
                conflictsOut.add(node.pos());
            }
            return;
        }

        // Phase 2: Find active generators & compute total capacity + driving scale
        float totalCapacity = 0f;
        float bestScale = 0f;
        float bestAbsScale = 0f;
        List<KineticNode> activeGenerators = new ArrayList<>();

        for (KineticNode node : component) {
            float genRpm = node.generatedRpm();
            if (Math.abs(genRpm) > EPSILON) {
                activeGenerators.add(node);
                totalCapacity += node.generatedStressCapacity();
                float rel = relativeSpeed.get(node.pos());
                float impliedScale = genRpm / rel;
                if (Math.abs(impliedScale) > bestAbsScale) {
                    bestAbsScale = Math.abs(impliedScale);
                    bestScale = impliedScale;
                }
            }
        }

        if (activeGenerators.isEmpty() || bestAbsScale <= EPSILON) {
            for (KineticNode node : component) {
                node.applyComputedState(netId, 0f, false, false, 0f, 0f);
            }
            return;
        }

        // Check if two fixed-direction generators (e.g. Creative Motors) actively fight each other
        for (KineticNode gen : activeGenerators) {
            if (gen.type() == KineticBlockType.CREATIVE_MOTOR) {
                float rel = relativeSpeed.get(gen.pos());
                float impliedScale = gen.generatedRpm() / rel;
                if (Math.signum(impliedScale) != Math.signum(bestScale)
                        || Math.abs(Math.abs(impliedScale) - bestAbsScale) > EPSILON) {
                    for (KineticNode node : component) {
                        node.applyComputedState(netId, 0f, false, true, 0f, totalCapacity);
                        conflictsOut.add(node.pos());
                    }
                    return;
                }
            }
        }

        // Phase 3: Compute node RPMs (clamped to MAX_RPM) and total stress impact
        Map<BlockPos, Float> computedRpms = new HashMap<>(component.size());
        float totalStressUsed = 0f;
        for (KineticNode node : component) {
            float rawRpm = relativeSpeed.get(node.pos()) * bestScale;
            float clampedRpm = Math.max(-MAX_RPM, Math.min(MAX_RPM, rawRpm));
            computedRpms.put(node.pos(), clampedRpm);
            totalStressUsed += Math.abs(clampedRpm) * node.type().stressImpactPerRpm();
        }

        boolean overstressed = totalStressUsed > totalCapacity + EPSILON;
        for (KineticNode node : component) {
            float finalSpeed = overstressed ? 0f : computedRpms.get(node.pos());
            node.applyComputedState(netId, finalSpeed, overstressed, false, totalStressUsed, totalCapacity);
            if (overstressed) {
                overstressedOut.add(node.pos());
            }
        }
    }

    /**
     * Finds all kinetically coupled neighbors of {@code node} and the speed ratio (neighborRpm / nodeRpm).
     */
    public List<NeighborEdge> findConnectedNeighbors(KineticNode node, Map<BlockPos, KineticNode> allNodes) {
        List<NeighborEdge> edges = new ArrayList<>();

        // Powered clutch breaks transmission completely so downstream stops cleanly
        if (node.type() == KineticBlockType.CLUTCH && node.isRedstonePowered()) {
            return edges;
        }

        // 1. Direct shaft-to-shaft connections along all 6 cardinal directions
        for (Direction3D dir : Direction3D.values()) {
            if (!node.hasShaftPortOn(dir)) {
                continue;
            }
            KineticNode other = allNodes.get(node.pos().offset(dir));
            if (other == null) {
                continue;
            }
            if (other.type() == KineticBlockType.CLUTCH && other.isRedstonePowered()) {
                continue;
            }
            if (!other.hasShaftPortOn(dir.opposite())) {
                continue;
            }

            float ratio = shaftEdgeRatio(node, dir, other);
            edges.add(new NeighborEdge(other, ratio));
        }

        // 2. Small Cog <-> Small Cog meshing (same axis, orthogonally adjacent on perpendicular plane)
        if (node.type().isSmallCogLike()) {
            for (Direction3D dir : Direction3D.values()) {
                if (dir.axis() == node.axis()) {
                    continue;
                }
                KineticNode other = allNodes.get(node.pos().offset(dir));
                if (other != null && other.type().isSmallCogLike() && other.axis() == node.axis()) {
                    edges.add(new NeighborEdge(other, -1.0f));
                }
            }
        }

        // 3. Large Cog <-> Small Cog meshing (same axis, diagonal on perpendicular plane)
        if (node.type() == KineticBlockType.LARGE_COGWHEEL || node.type().isSmallCogLike()) {
            Axis3D[] perpAxes = perpendicularAxes(node.axis());
            for (int s1 : new int[]{-1, 1}) {
                for (int s2 : new int[]{-1, 1}) {
                    BlockPos diag = node.pos()
                            .offset(perpAxes[0], s1)
                            .offset(perpAxes[1], s2);
                    KineticNode other = allNodes.get(diag);
                    if (other == null || other.axis() != node.axis()) {
                        continue;
                    }
                    if (node.type() == KineticBlockType.LARGE_COGWHEEL && other.type().isSmallCogLike()) {
                        edges.add(new NeighborEdge(other, -2.0f));
                    } else if (node.type().isSmallCogLike() && other.type() == KineticBlockType.LARGE_COGWHEEL) {
                        edges.add(new NeighborEdge(other, -0.5f));
                    }
                }
            }
        }

        // 4. Large Cog <-> Large Cog 90-degree axis transfer
        // Offset is (+-1 along A.axis, +-1 along B.axis, 0 along the third axis)
        if (node.type() == KineticBlockType.LARGE_COGWHEEL) {
            Axis3D axisA = node.axis();
            for (Axis3D axisB : perpendicularAxes(axisA)) {
                for (int sa : new int[]{-1, 1}) {
                    for (int sb : new int[]{-1, 1}) {
                        BlockPos targetPos = node.pos()
                                .offset(axisA, sa)
                                .offset(axisB, sb);
                        KineticNode other = allNodes.get(targetPos);
                        if (other != null
                                && other.type() == KineticBlockType.LARGE_COGWHEEL
                                && other.axis() == axisB) {
                            // Symmetric ratio sign based on offset product
                            float sign = (sa * sb > 0) ? -1.0f : 1.0f;
                            edges.add(new NeighborEdge(other, sign));
                        }
                    }
                }
            }
        }

        return edges;
    }

    /**
     * Computes symmetric shaft connection ratio across an adjacent face between {@code from} and {@code to}.
     */
    private float shaftEdgeRatio(KineticNode from, Direction3D dirFromTo, KineticNode to) {
        return nodePortMultiplier(from, dirFromTo) * nodePortMultiplier(to, dirFromTo.opposite());
    }

    /**
     * Per-port sign multiplier on a node's shaft face.
     * Guarantees symmetry: ratio(A->B) * ratio(B->A) == 1.0.
     */
    private float nodePortMultiplier(KineticNode node, Direction3D face) {
        if (node.type() == KineticBlockType.GEARSHIFT && node.isRedstonePowered()) {
            // Reverses rotation across the gearshift (negative face inverted relative to positive face)
            return face == node.axis().negativeDirection() ? -1.0f : 1.0f;
        }
        if (node.type().isGearbox()) {
            // Opposite faces have opposite sign (-1 across gearbox), perpendicular corners couple consistently
            return face.sign() > 0 ? 1.0f : -1.0f;
        }
        return 1.0f;
    }

    private static Axis3D[] perpendicularAxes(Axis3D axis) {
        return switch (axis) {
            case X -> new Axis3D[]{Axis3D.Y, Axis3D.Z};
            case Y -> new Axis3D[]{Axis3D.X, Axis3D.Z};
            case Z -> new Axis3D[]{Axis3D.X, Axis3D.Y};
        };
    }

    /**
     * Convenience helper for tests/debugging to inspect all nodes of a single network ID.
     */
    public static List<KineticNode> getNodesInNetwork(Collection<KineticNode> allNodes, long networkId) {
        List<KineticNode> result = new ArrayList<>();
        for (KineticNode node : allNodes) {
            if (node.networkId() == networkId) {
                result.add(node);
            }
        }
        return result;
    }
}
