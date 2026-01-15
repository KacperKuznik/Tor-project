package pt.unl.fct.pds.utils;

import pt.unl.fct.pds.model.Node;
import java.util.*;
import java.util.stream.Collectors;

public class PathSelector {

    private final Node[] allNodes;
    private final Random random = new Random();

    public PathSelector(Node[] allNodes) {
        this.allNodes = allNodes;
    }

    // ===================== ORIGINAL PATH SELECTION ==========================
    public Node[] selectPath() {
        Node exit = selectExit();
        if (exit == null)
            return new Node[0];

        Node guard = selectGuard(exit);
        if (guard == null)
            return new Node[0];

        Node middle = selectMiddle(guard, exit);
        if (middle == null)
            return new Node[0];

        return new Node[] { guard, middle, exit };
    }

    // ===================== GEOGRAPHY-AWARE PATH SELECTION ===================
    public Node[] selectGeographicPath(double alpha, double beta) {
        Node exit = selectExit();
        if (exit == null)
            return new Node[0];

        Node guard = selectGeographicGuard(exit, alpha);
        if (guard == null)
            return new Node[0];

        Node middle = selectGeographicMiddle(guard, exit, beta);
        if (middle == null)
            return new Node[0];

        return new Node[] { guard, middle, exit };
    }

    // ========================== EXIT SELECTION ===============================
    private Node selectExit() {
        List<Node> candidates = Arrays.stream(allNodes)
                .filter(n -> hasFlag(n, "Fast"))
                .filter(n -> n.getExitPolicy() != null && !n.getExitPolicy().isEmpty())
                .collect(Collectors.toList());

        return weightedRandomSample(candidates);
    }

    // ========================== GUARD SELECTION ==============================
    private Node selectGuard(Node exit) {
        List<Node> candidates = Arrays.stream(allNodes)
                .filter(n -> hasFlag(n, "Guard"))
                .filter(n -> !sameSubnet(n, exit))
                .collect(Collectors.toList());

        return weightedRandomSample(candidates);
    }

    private Node selectGeographicGuard(Node exit, double alpha) {
        List<Node> candidates = Arrays.stream(allNodes)
                .filter(n -> hasFlag(n, "Guard"))
                .filter(n -> !sameSubnet(n, exit))
                .collect(Collectors.toList());

        Map<Node, Double> weights = new HashMap<>();
        for (Node n : candidates) {
            double w = n.getBandwidth();
            if (!safeEquals(n.getCountry(), exit.getCountry())) {
                w *= (1 + alpha);
            }
            weights.put(n, w);
        }

        return weightedRandomSampleWeighted(weights);
    }

    // ========================== MIDDLE SELECTION =============================
    private Node selectMiddle(Node guard, Node exit) {
        List<Node> candidates = Arrays.stream(allNodes)
                .filter(n -> hasFlag(n, "Fast"))
                .filter(n -> !sameSubnet(n, guard))
                .filter(n -> !sameSubnet(n, exit))
                .collect(Collectors.toList());

        return weightedRandomSample(candidates);
    }

    private Node selectGeographicMiddle(Node guard, Node exit, double beta) {
        List<Node> candidates = Arrays.stream(allNodes)
                .filter(n -> hasFlag(n, "Fast"))
                .filter(n -> !sameSubnet(n, guard))
                .filter(n -> !sameSubnet(n, exit))
                .collect(Collectors.toList());

        Map<Node, Double> weights = new HashMap<>();
        for (Node n : candidates) {
            int c;
            boolean matchGuard = safeEquals(n.getCountry(), guard.getCountry());
            boolean matchExit = safeEquals(n.getCountry(), exit.getCountry());

            if (!matchGuard && !matchExit) {
                c = 3;
            } else if (!matchGuard || !matchExit) {
                c = 2;
            } else {
                c = 1;
            }

            double w = n.getBandwidth() * (1 + beta * c);
            weights.put(n, w);
        }

        return weightedRandomSampleWeighted(weights);
    }

    // ========================== UTILITY METHODS =============================
    private boolean hasFlag(Node node, String flag) {
        if (node.getFlags() == null)
            return false;
        for (String f : node.getFlags()) {
            if (f.equalsIgnoreCase(flag))
                return true;
        }
        return false;
    }

    private boolean sameSubnet(Node a, Node b) {
        if (a == null || b == null)
            return false;
        try {
            String[] ipA = a.getIpAddress().split("\\.");
            String[] ipB = b.getIpAddress().split("\\.");
            return ipA[0].equals(ipB[0]) && ipA[1].equals(ipB[1]);
        } catch (Exception e) {
            return false;
        }
    }

    private Node weightedRandomSample(List<Node> candidates) {
        if (candidates.isEmpty())
            return null;

        double totalWeight = candidates.stream()
                .mapToDouble(Node::getBandwidth)
                .sum();

        double r = random.nextDouble() * totalWeight;
        double cumulative = 0;

        for (Node node : candidates) {
            cumulative += node.getBandwidth();
            if (r <= cumulative)
                return node;
        }
        return candidates.get(candidates.size() - 1);
    }

    private Node weightedRandomSampleWeighted(Map<Node, Double> weights) {
        if (weights.isEmpty())
            return null;

        double totalWeight = weights.values().stream().mapToDouble(Double::doubleValue).sum();
        double r = random.nextDouble() * totalWeight;

        double cumulative = 0;
        for (Map.Entry<Node, Double> entry : weights.entrySet()) {
            cumulative += entry.getValue();
            if (r <= cumulative)
                return entry.getKey();
        }

        return weights.keySet().iterator().next();
    }

    private boolean safeEquals(String a, String b) {
        if (a == null || b == null)
            return false;
        return a.equalsIgnoreCase(b);
    }
}
