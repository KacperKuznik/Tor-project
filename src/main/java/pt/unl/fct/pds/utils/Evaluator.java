package pt.unl.fct.pds.utils;

import pt.unl.fct.pds.model.Node;
import java.util.*;

public class Evaluator {

    private final PathSelector selector;
    private final int runs;

    public Evaluator(PathSelector selector, int runs) {
        this.selector = selector;
        this.runs = runs;
    }

    public void evaluate(double alpha, double beta) {

        Set<Node> torAll = new HashSet<>();
        Set<Node> geoAll = new HashSet<>();

        Set<Node> torGuard = new HashSet<>();
        Set<Node> torMiddle = new HashSet<>();
        Set<Node> torExit = new HashSet<>();

        Set<Node> geoGuard = new HashSet<>();
        Set<Node> geoMiddle = new HashSet<>();
        Set<Node> geoExit = new HashSet<>();

        Map<String, Integer> torCountries = new HashMap<>();
        Map<String, Integer> geoCountries = new HashMap<>();

        List<Integer> torBandwidths = new ArrayList<>();
        List<Integer> geoBandwidths = new ArrayList<>();

        for (int i = 0; i < runs; i++) {

            Node[] tor = selector.selectPath();
            if (tor.length == 3) {
                torGuard.add(tor[0]);
                torMiddle.add(tor[1]);
                torExit.add(tor[2]);

                Collections.addAll(torAll, tor);

                recordCountry(tor[0], torCountries);
                recordCountry(tor[1], torCountries);
                recordCountry(tor[2], torCountries);

                torBandwidths.add(minBandwidth(tor));
            }

            Node[] geo = selector.selectGeographicPath(alpha, beta);
            if (geo.length == 3) {
                geoGuard.add(geo[0]);
                geoMiddle.add(geo[1]);
                geoExit.add(geo[2]);

                Collections.addAll(geoAll, geo);

                recordCountry(geo[0], geoCountries);
                recordCountry(geo[1], geoCountries);
                recordCountry(geo[2], geoCountries);

                geoBandwidths.add(minBandwidth(geo));
            }
        }

        System.out.println("\n===== UNIQUE NODE COUNTS =====");
        System.out.println("Original Tor:     " + torAll.size());
        System.out.println("Geographic:       " + geoAll.size());

        System.out.println("\n--- Per Position ---");
        System.out.println("Guards:  Tor=" + torGuard.size() + "   Geo=" + geoGuard.size());
        System.out.println("Middle:  Tor=" + torMiddle.size() + " Geo=" + geoMiddle.size());
        System.out.println("Exit:    Tor=" + torExit.size() + "   Geo=" + geoExit.size());

        System.out.println("\n===== ENTROPY =====");
        System.out.println(
                "Tor entropy: " + entropy(torCountries, torCountries.values().stream().mapToInt(i -> i).sum()));
        System.out.println(
                "Geo entropy: " + entropy(geoCountries, geoCountries.values().stream().mapToInt(i -> i).sum()));

        System.out.println("\n===== BANDWIDTH =====");
        System.out.println("Tor avg bandwidth: " + avg(torBandwidths));
        System.out.println("Geo avg bandwidth: " + avg(geoBandwidths));
    }

    private void recordCountry(Node node, Map<String, Integer> map) {
        String c = node.getCountry();
        map.put(c, map.getOrDefault(c, 0) + 1);
    }

    private int minBandwidth(Node[] nodes) {
        return Math.min(nodes[0].getBandwidth(),
                Math.min(nodes[1].getBandwidth(), nodes[2].getBandwidth()));
    }

    private double avg(List<Integer> list) {
        return list.stream().mapToDouble(i -> i).average().orElse(0);
    }

    private double entropy(Map<String, Integer> freq, int total) {
        double h = 0.0;
        for (int count : freq.values()) {
            double p = (double) count / total;
            h -= p * (Math.log(p) / Math.log(2));
        }
        return h;
    }
}
