package me.rekis.cogworks.kinetic;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;

/**
 * Pure-Java Kinetic Network Graph Solver (Blueprint v2.0):
 * - Exact Rational arithmetic (zero floating-point drift across chained gears)
 * - Incremental subgraph solve (splits/merges only affected components)
 * - Safe Speed Conflict shutdown + origin diagnostics (NEVER auto-destroys blocks)
 * - Cross-chunk awareness (never force-loads chunks; marks hasUnloadedBoundary)
 */
public final class KineticNetworkSolver {

    public static final Rational MAX_RPM = Rational.of(256);
    public static final Rational MIN_RPM = Rational.of(-256);
    public static final int DEFAULT_MAX_NODES_PER_NETWORK = 512;

    private final int maxNodesPerNetwork;
    private final AtomicLong networkIdSeq = new AtomicLong(1L);

    public record NeighborEdge(KineticNode target, Rational ratio) {}

    public record SolveResult(
            int networkCount,
            List<BlockPos> overstressedNodes,
            List<BlockPos> conflictOrigins,
            List<BlockPos> boundaryNodes
    ) {}

    public KineticNetworkSolver() {
        this(DEFAULT_MAX_NODES_PER_NETWORK);
    }

    public KineticNetworkSolver(int maxNodesPerNetwork) {
        this.maxNodesPerNetwork = Math.max(16, maxNodesPerNetwork);
    }

    public SolveResult solveAll(Map<BlockPos, KineticNode> nodes) {
        return solveAll(nodes, pos -> true);
    }

    public SolveResult solveAll(Map<BlockPos, KineticNode> nodes, Predicate<BlockPos> isChunkLoaded) {
        return solveSubgraph(nodes.keySet(), nodes, isChunkLoaded);
    }

    /**
     * Solves only the connected components reachable from {@code seedPositions}.
     * Used for incremental split/merge on place, break, wrench rotate, or redstone toggle.
     */
    public SolveResult solveSubgraph(
            Collection<BlockPos> seedPositions,
            Map<BlockPos, KineticNode> allNodes,
            Predicate<BlockPos> isChunkLoaded
    ) {
        Set<BlockPos> visited = new HashSet<>();
        List<BlockPos> overstressedNodes = new ArrayList<>();
        List<BlockPos> conflictOrigins = new ArrayList<>();
        List<BlockPos> boundaryNodes = new ArrayList<>();
        int networksSolved = 0;

        for (BlockPos seedPos : seedPositions) {
            if (visited.contains(seedPos) || !isChunkLoaded.test(seedPos)) {
                continue;
            }
            KineticNode start = allNodes.get(seedPos);
            if (start == null) {
                continue;
            }
            if (!start.type().isKinetic()) {
                start.resetComputedState();
                visited.add(seedPos);
                continue;
            }
            long netId = networkIdSeq.getAndIncrement();
            solveComponent(start, netId, allNodes, isChunkLoaded, visited, overstressedNodes, conflictOrigins, boundaryNodes);
            networksSolved++;
        }

        return new SolveResult(networksSolved, overstressedNodes, conflictOrigins, boundaryNodes);
    }

    private void solveComponent(
            KineticNode start,
            long netId,
            Map<BlockPos, KineticNode> allNodes,
            Predicate<BlockPos> isChunkLoaded,
            Set<BlockPos> globalVisited,
            List<BlockPos> overstressedOut,
            List<BlockPos> conflictOriginsOut,
            List<BlockPos> boundaryOut
    ) {
        Map<BlockPos, Rational> relativeSpeed = new HashMap<>();
        List<KineticNode> component = new ArrayList<>();
        Set<BlockPos> localConflictOrigins = new HashSet<>();
        Set<BlockPos> localBoundaryNodes = new HashSet<>();
        Queue<KineticNode> queue = new ArrayDeque<>();
        String firstConflictReason = null;

        relativeSpeed.put(start.pos(), Rational.ONE);
        globalVisited.add(start.pos());
        queue.add(start);

        while (!queue.isEmpty() && component.size() < maxNodesPerNetwork) {
            KineticNode current = queue.poll();
            component.add(current);
            Rational curRel = relativeSpeed.get(current.pos());

            for (NeighborEdge edge : findConnectedNeighbors(current, allNodes)) {
                KineticNode neighbor = edge.target();
                if (!isChunkLoaded.test(neighbor.pos())) {
                    localBoundaryNodes.add(current.pos());
                    continue;
                }

                Rational expectedRel = curRel.mul(edge.ratio());
                Rational existingRel = relativeSpeed.get(neighbor.pos());
                if (existingRel == null) {
                    relativeSpeed.put(neighbor.pos(), expectedRel);
                    globalVisited.add(neighbor.pos());
                    queue.add(neighbor);
                } else if (!existingRel.equals(expectedRel)) {
                    localConflictOrigins.add(neighbor.pos());
                    if (firstConflictReason == null) {
                        firstConflictReason = "Konflik rasio pada [" + neighbor.pos().toKey()
                                + "]: rasio " + existingRel + " vs " + expectedRel;
                    }
                }
            }
        }

        boundaryOut.addAll(localBoundaryNodes);

        // Safe Speed Conflict Shutdown: NEVER destroy blocks; halt network & record diagnostics
        if (!localConflictOrigins.isEmpty()) {
            conflictOriginsOut.addAll(localConflictOrigins);
            for (KineticNode node : component) {
                boolean isOrigin = localConflictOrigins.contains(node.pos());
                boolean isBoundary = localBoundaryNodes.contains(node.pos());
                node.applyComputedState(
                        netId,
                        Rational.ZERO,
                        NetworkStatus.SPEED_CONFLICT,
                        isOrigin,
                        firstConflictReason,
                        isBoundary,
                        Rational.ZERO,
                        Rational.ZERO
                );
            }
            return;
        }

        // Phase 2: Find active generators & compute exact total Stress Capacity + driving scale
        Rational totalCapacity = Rational.ZERO;
        Rational bestScale = Rational.ZERO;
        Rational bestAbsScale = Rational.ZERO;
        List<KineticNode> activeGenerators = new ArrayList<>();

        for (KineticNode node : component) {
            Rational genRpm = node.generatedRpm();
            if (!genRpm.isZero()) {
                activeGenerators.add(node);
                totalCapacity = totalCapacity.add(node.generatedStressCapacity());
                Rational rel = relativeSpeed.get(node.pos());
                Rational impliedScale = genRpm.div(rel);
                if (impliedScale.abs().compareTo(bestAbsScale) > 0) {
                    bestAbsScale = impliedScale.abs();
                    bestScale = impliedScale;
                }
            }
        }

        if (activeGenerators.isEmpty() || bestAbsScale.isZero()) {
            for (KineticNode node : component) {
                node.applyComputedState(
                        netId,
                        Rational.ZERO,
                        NetworkStatus.IDLE,
                        false,
                        null,
                        localBoundaryNodes.contains(node.pos()),
                        Rational.ZERO,
                        Rational.ZERO
                );
            }
            return;
        }

        // Fixed-direction generators (Creative Motors) fighting each other trigger Safe Speed Conflict
        for (KineticNode gen : activeGenerators) {
            if (gen.type() == KineticBlockType.CREATIVE_MOTOR) {
                Rational rel = relativeSpeed.get(gen.pos());
                Rational impliedScale = gen.generatedRpm().div(rel);
                if (!impliedScale.equals(bestScale)) {
                    String reason = "Konflik generator pada [" + gen.pos().toKey() + "]: dua motor berlawanan/beda RPM";
                    conflictOriginsOut.add(gen.pos());
                    for (KineticNode node : component) {
                        node.applyComputedState(
                                netId,
                                Rational.ZERO,
                                NetworkStatus.SPEED_CONFLICT,
                                node.pos().equals(gen.pos()),
                                reason,
                                localBoundaryNodes.contains(node.pos()),
                                Rational.ZERO,
                                totalCapacity
                        );
                    }
                    return;
                }
            }
        }

        // Phase 3: Compute exact node RPMs & exact total Stress Impact
        Map<BlockPos, Rational> computedRpms = new HashMap<>(component.size());
        Rational totalStressUsed = Rational.ZERO;
        for (KineticNode node : component) {
            Rational rawRpm = relativeSpeed.get(node.pos()).mul(bestScale);
            Rational clampedRpm = rawRpm.clamp(MIN_RPM, MAX_RPM);
            computedRpms.put(node.pos(), clampedRpm);
            totalStressUsed = totalStressUsed.add(clampedRpm.abs().mul(node.type().stressImpactPerRpm()));
        }

        boolean overstressed = totalStressUsed.compareTo(totalCapacity) > 0;
        for (KineticNode node : component) {
            Rational finalSpeed = overstressed ? Rational.ZERO : computedRpms.get(node.pos());
            NetworkStatus status = overstressed ? NetworkStatus.OVERSTRESSED : NetworkStatus.OK;
            node.applyComputedState(
                    netId,
                    finalSpeed,
                    status,
                    false,
                    null,
                    localBoundaryNodes.contains(node.pos()),
                    totalStressUsed,
                    totalCapacity
            );
            if (overstressed) {
                overstressedOut.add(node.pos());
            }
        }
    }

    public List<NeighborEdge> findConnectedNeighbors(KineticNode node, Map<BlockPos, KineticNode> allNodes) {
        List<NeighborEdge> edges = new ArrayList<>();
        if (!node.type().isKinetic()) {
            return edges;
        }
        if (node.type() == KineticBlockType.CLUTCH && node.isRedstonePowered()) {
            return edges;
        }

        // 1. Direct shaft-to-shaft connections along cardinal faces
        for (Direction3D dir : Direction3D.values()) {
            if (!node.hasShaftPortOn(dir)) continue;
            KineticNode other = allNodes.get(node.pos().offset(dir));
            if (other == null || !other.type().isKinetic()) continue;
            if (other.type() == KineticBlockType.CLUTCH && other.isRedstonePowered()) continue;
            if (!other.hasShaftPortOn(dir.opposite())) continue;

            Rational ratio = nodePortMultiplier(node, dir).mul(nodePortMultiplier(other, dir.opposite()));
            edges.add(new NeighborEdge(other, ratio));
        }

        // 1b. Encased Chain Drive / Adjustable Chain Gearshift lateral chaining (perpendicular to axis)
        if (node.type().isChainDrive()) {
            for (Direction3D dir : Direction3D.values()) {
                if (dir.axis() == node.axis()) continue;
                KineticNode other = allNodes.get(node.pos().offset(dir));
                if (other != null && other.type().isChainDrive()) {
                    Rational chainRatio = Rational.ONE;
                    if (node.type() == KineticBlockType.ADJUSTABLE_CHAIN_GEARSHIFT && node.isRedstonePowered()) {
                        chainRatio = Rational.TWO;
                    } else if (other.type() == KineticBlockType.ADJUSTABLE_CHAIN_GEARSHIFT && other.isRedstonePowered()) {
                        chainRatio = Rational.of(1, 2);
                    }
                    edges.add(new NeighborEdge(other, chainRatio));
                }
            }
        }

        // 1c. Rotation Speed Controller drives Large Cogwheel directly above it with configurable multiplier
        if (node.type() == KineticBlockType.ROTATION_SPEED_CONTROLLER) {
            KineticNode above = allNodes.get(node.pos().offset(Direction3D.UP));
            if (above != null && above.type() == KineticBlockType.LARGE_COGWHEEL) {
                Rational ratio = node.configuredRpm().isZero() ? Rational.ONE : node.configuredRpm();
                edges.add(new NeighborEdge(above, ratio));
            }
        } else if (node.type() == KineticBlockType.LARGE_COGWHEEL) {
            KineticNode below = allNodes.get(node.pos().offset(Direction3D.DOWN));
            if (below != null && below.type() == KineticBlockType.ROTATION_SPEED_CONTROLLER) {
                Rational ratio = below.configuredRpm().isZero() ? Rational.ONE : Rational.ONE.div(below.configuredRpm());
                edges.add(new NeighborEdge(below, ratio));
            }
        }

        // 2. Small Cog <-> Small Cog meshing (same axis, orthogonally adjacent perpendicular to axis)
        if (node.type().isSmallCogLike()) {
            for (Direction3D dir : Direction3D.values()) {
                if (dir.axis() == node.axis()) continue;
                KineticNode other = allNodes.get(node.pos().offset(dir));
                if (other != null && other.type().isSmallCogLike() && other.axis() == node.axis()) {
                    edges.add(new NeighborEdge(other, Rational.MINUS_ONE));
                }
            }
        }

        // 3. Large Cog <-> Small Cog meshing (same axis, diagonal on perpendicular plane)
        if (node.type() == KineticBlockType.LARGE_COGWHEEL || node.type().isSmallCogLike()) {
            Axis3D[] perpAxes = perpendicularAxes(node.axis());
            for (int s1 : new int[]{-1, 1}) {
                for (int s2 : new int[]{-1, 1}) {
                    BlockPos diag = node.pos().offset(perpAxes[0], s1).offset(perpAxes[1], s2);
                    KineticNode other = allNodes.get(diag);
                    if (other == null || other.axis() != node.axis()) continue;
                    if (node.type() == KineticBlockType.LARGE_COGWHEEL && other.type().isSmallCogLike()) {
                        edges.add(new NeighborEdge(other, Rational.MINUS_TWO));
                    } else if (node.type().isSmallCogLike() && other.type() == KineticBlockType.LARGE_COGWHEEL) {
                        edges.add(new NeighborEdge(other, Rational.MINUS_HALF));
                    }
                }
            }
        }

        // 4. Large Cog <-> Large Cog 90-degree axis transfer
        if (node.type() == KineticBlockType.LARGE_COGWHEEL) {
            Axis3D axisA = node.axis();
            for (Axis3D axisB : perpendicularAxes(axisA)) {
                for (int sa : new int[]{-1, 1}) {
                    for (int sb : new int[]{-1, 1}) {
                        BlockPos targetPos = node.pos().offset(axisA, sa).offset(axisB, sb);
                        KineticNode other = allNodes.get(targetPos);
                        if (other != null && other.type() == KineticBlockType.LARGE_COGWHEEL && other.axis() == axisB) {
                            Rational ratio = (sa * sb > 0) ? Rational.MINUS_ONE : Rational.ONE;
                            edges.add(new NeighborEdge(other, ratio));
                        }
                    }
                }
            }
        }

        return edges;
    }

    private Rational nodePortMultiplier(KineticNode node, Direction3D face) {
        if (node.type() == KineticBlockType.GEARSHIFT && node.isRedstonePowered()) {
            return face == node.axis().negativeDirection() ? Rational.MINUS_ONE : Rational.ONE;
        }
        if (node.type().isGearbox()) {
            return face.sign() > 0 ? Rational.ONE : Rational.MINUS_ONE;
        }
        return Rational.ONE;
    }

    private static Axis3D[] perpendicularAxes(Axis3D axis) {
        return switch (axis) {
            case X -> new Axis3D[]{Axis3D.Y, Axis3D.Z};
            case Y -> new Axis3D[]{Axis3D.X, Axis3D.Z};
            case Z -> new Axis3D[]{Axis3D.X, Axis3D.Y};
        };
    }

    /**
     * Collects the position plus all potential kinetic neighbor positions (used as incremental solve seeds).
     */
    public static List<BlockPos> affectedNeighborhood(BlockPos center) {
        List<BlockPos> seeds = new ArrayList<>(27);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    seeds.add(center.offset(dx, dy, dz));
                }
            }
        }
        return seeds;
    }
}
