package pt.unl.fct.pds.utils;

import pt.unl.fct.pds.model.Node;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.InputStreamReader;
import java.io.IOException;
import java.net.URL;
import java.net.URLConnection;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import com.maxmind.geoip2.DatabaseReader;
import com.maxmind.geoip2.model.CountryResponse;
import java.io.File;
import java.net.InetAddress;

public class ConsensusParser {

    private String filename;
    private GeoLocator geoLocator;

    public ConsensusParser() {
    }

    public ConsensusParser(String filename) {
        this.filename = filename;
        try {
            this.geoLocator = new GeoLocator(
                    "./src/main/java/pt/unl/fct/pds/GeoLite2-Country.mmdb");
        } catch (Exception e) {
            System.err.println("Failed to load GeoLite2 DB: " + e.getMessage());
            this.geoLocator = null;
        }
    }

    public String getFilename() {
        return filename;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }

    /**
     * Parses a Tor consensus document and returns an array of Node objects.
     */
    public Node[] parseConsensus() {
        List<Node> nodeList = new ArrayList<>();

        if (filename == null) {
            return new Node[0];
        }

        BufferedReader reader = null;
        try {
            // Check if filename is a URL
            if (filename.startsWith("http://") || filename.startsWith("https://")) {
                URLConnection conn = new URL(filename).openConnection();
                conn.setConnectTimeout(10000);
                reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            } else {
                reader = new BufferedReader(new FileReader(filename));
            }

            String line;
            Node currentNode = null;

            while ((line = reader.readLine()) != null) {
                if (line.startsWith("r ")) {
                    if (currentNode != null)
                        nodeList.add(currentNode);
                    currentNode = parseRouterLine(line);

                } else if (line.startsWith("s ") && currentNode != null) {
                    parseFlags(line, currentNode);

                } else if (line.startsWith("v ") && currentNode != null) {
                    parseVersion(line, currentNode);

                } else if (line.startsWith("w ") && currentNode != null) {
                    parseBandwidth(line, currentNode);

                } else if (line.startsWith("p ") && currentNode != null) {
                    parseExitPolicy(line, currentNode);
                }
            }

            if (currentNode != null)
                nodeList.add(currentNode);

        } catch (IOException e) {
            System.err.println("Error reading consensus: " + e.getMessage());
            return new Node[0];
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {
                }
            }
        }

        return nodeList.toArray(new Node[0]);
    }

    /** Parses router (r) line */
    private Node parseRouterLine(String line) {
        Node node = new Node();
        String[] parts = line.substring(2).split(" ");

        if (parts.length >= 8) {
            node.setNickname(parts[0]);
            node.setFingerprint(parts[1]);

            // Parse publication time
            String dateStr = parts[3] + " " + parts[4];
            try {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                LocalDateTime publishTime = LocalDateTime.parse(dateStr, formatter);
                node.setTimePublished(publishTime);
            } catch (Exception e) {
                System.err.println("Error parsing publication time: " + e.getMessage());
            }

            node.setIpAddress(parts[5]);
            node.setOrPort(Integer.parseInt(parts[6]));
            node.setDirPort(Integer.parseInt(parts[7]));

            // Geo-locate the node using MaxMind
            String country = geoLocator.geoLocateIP(parts[5]);
            node.setCountry(country);
        }

        return node;
    }

    /** Parses flags (s) line */
    private void parseFlags(String line, Node node) {
        String[] flags = line.substring(2).split(" ");
        node.setFlags(flags);
    }

    /** Parses version (v) line */
    private void parseVersion(String line, Node node) {
        node.setVersion(line.substring(2).trim());
    }

    /** Parses bandwidth (w) line */
    private void parseBandwidth(String line, Node node) {
        String[] parts = line.substring(2).split("=");
        if (parts.length == 2) {
            try {
                node.setBandwidth(Integer.parseInt(parts[1]));
            } catch (NumberFormatException e) {
                System.err.println("Error parsing bandwidth: " + e.getMessage());
            }
        }
    }

    /** Parses exit policy (p) line */
    private void parseExitPolicy(String line, Node node) {
        node.setExitPolicy(line.substring(2).trim());
    }

    /** Inner class for MaxMind geo lookup */
    private static class GeoLocator {
        private DatabaseReader dbReader;

        public GeoLocator(String dbPath) throws Exception {
            File database = new File(dbPath);
            dbReader = new DatabaseReader.Builder(database).build();
        }

        public String geoLocateIP(String ipAddress) {
            try {
                InetAddress ip = InetAddress.getByName(ipAddress);
                CountryResponse response = dbReader.country(ip);
                return response.getCountry().getIsoCode();
            } catch (Exception e) {
                System.err.println("Error geolocating IP " + ipAddress + ": " + e.getMessage());
                return "Unknown";
            }
        }
    }
}
