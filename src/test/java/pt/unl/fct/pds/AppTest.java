package pt.unl.fct.pds;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pt.unl.fct.pds.model.Node;
import pt.unl.fct.pds.utils.ConsensusParser;
import pt.unl.fct.pds.utils.PathSelector;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Combined tests for ConsensusParser and PathSelector.
 */
public class AppTest {

    private static Node[] allNodes;

    @BeforeAll
    public static void setup() {
        String url = "http://217.196.147.77/tor/status-vote/current/consensus";
        System.out.println("Downloading live Tor consensus data...");
        ConsensusParser parser = new ConsensusParser(url);
        long start = System.currentTimeMillis();
        allNodes = parser.parseConsensus();
        long time = System.currentTimeMillis() - start;

        System.out.println("Parsed " + allNodes.length + " relays in " + time + " ms");
        assertNotNull(allNodes, "Parser returned null");
        assertTrue(allNodes.length > 0, "No nodes were parsed");
    }

    @Test
    public void testConsensusParserReturnsValidNodes() {
        Node first = allNodes[0];
        assertNotNull(first.getNickname(), "Node should have a nickname");
        assertNotNull(first.getIpAddress(), "Node should have an IP address");
        assertTrue(first.getBandwidth() >= 0, "Bandwidth should be non-negative");
    }

    @Test
    public void testPathSelectorReturnsThreeNodes() {
        PathSelector selector = new PathSelector(allNodes);
        Node[] path = selector.selectPath();

        assertNotNull(path, "Path should not be null");
        assertEquals(3, path.length, "Path should contain exactly 3 nodes");
        assertNotSame(path[0], path[1], "Guard and middle nodes should differ");
        assertNotSame(path[1], path[2], "Middle and exit nodes should differ");
        assertNotSame(path[0], path[2], "Guard and exit nodes should differ");

        System.out.println("\nSelected Path:");
        System.out.println("----------------------------------------------");
        System.out.printf("Guard : %-16s | IP: %-15s | BW: %10d%n",
                path[0].getNickname(), path[0].getIpAddress(), path[0].getBandwidth());
        System.out.printf("Middle: %-16s | IP: %-15s | BW: %10d%n",
                path[1].getNickname(), path[1].getIpAddress(), path[1].getBandwidth());
        System.out.printf("Exit  : %-16s | IP: %-15s | BW: %10d%n",
                path[2].getNickname(), path[2].getIpAddress(), path[2].getBandwidth());
    }

    @Test
    public void testPathSelectorNodesHaveExpectedFlags() {
        PathSelector selector = new PathSelector(allNodes);
        Node[] path = selector.selectPath();

        assertTrue(hasFlag(path[0], "Guard"), "First node should be a Guard");
        assertTrue(hasFlag(path[1], "Fast"), "Middle node should be Fast");
        assertTrue(hasFlag(path[2], "Fast"), "Exit node should be Fast or have exit policy");
    }

    // Helper method for checking flags
    private boolean hasFlag(Node node, String flag) {
        if (node.getFlags() == null) return false;
        for (String f : node.getFlags()) {
            if (f.equalsIgnoreCase(flag)) return true;
        }
        return false;
    }
}
