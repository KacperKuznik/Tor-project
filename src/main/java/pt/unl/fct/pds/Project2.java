package pt.unl.fct.pds;

import pt.unl.fct.pds.model.Node;
import pt.unl.fct.pds.utils.ConsensusParser;
import pt.unl.fct.pds.utils.PathSelector;
import pt.unl.fct.pds.utils.Evaluator;

public class Project2 {
    public static void main(String[] args) {
        System.out.println("Welcome to the Circuit Simulator!");
        String consensusSource = args.length > 0 ? args[0] : "sample_consensus.txt";
        ConsensusParser parser = new ConsensusParser(consensusSource);

        System.out.println("Parsing consensus document...");
        Node[] nodes = parser.parseConsensus();

        if (nodes.length == 0) {
            System.out.println("No nodes found or error parsing consensus.");
            return;
        }

        PathSelector selector = new PathSelector(nodes);
        // Node[] selectedNodes = selector.selectPath();
        double alpha = 0.7;
        double beta = 0.2;
        Node[] selectedNodes = selector.selectGeographicPath(alpha, beta);

        if (selectedNodes.length == 3) {
            System.out.println("\nSelected Path:");
            System.out.println(
                    "Guard  : " + selectedNodes[0].getNickname() + " (" + selectedNodes[0].getIpAddress() + ")");
            System.out.println(
                    "Middle : " + selectedNodes[1].getNickname() + " (" + selectedNodes[1].getIpAddress() + ")");
            System.out.println(
                    "Exit   : " + selectedNodes[2].getNickname() + " (" + selectedNodes[2].getIpAddress() + ")");
        } else {
            System.out.println("Failed to build a 3-node path.");
        }

        Evaluator evaluator = new Evaluator(selector, 5000);
        evaluator.evaluate(alpha, beta);
    }
}
