package com.gchat.mesh;

import com.gchat.crypto.CryptoEngine;
import com.gchat.network.UPnPHelper;
import java.io.IOException;
import java.net.*;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class MeshNode {

    private final String username;
    private final String nodeId;
    private PublicKey publicKey;
    private PrivateKey privateKey;

    private String localIP;
    private String publicIP = "Unknown";
    private int tcpPort;
    private boolean upnpSuccess = false;

    // Active sockets
    private ServerSocket serverSocket;
    private final Map<String, PeerConnection> activeConnections = new ConcurrentHashMap<>(); // Key: remoteId
    
    // UDP discovery settings
    private static final String MULTICAST_ADDRESS = "224.0.0.251";
    private static final int UDP_DISCOVERY_PORT = 8888;
    private MulticastSocket multicastSocket;
    private InetAddress multicastGroup;
    
    // Thread pools/References
    private Thread tcpServerThread;
    private Thread udpBroadcasterThread;
    private Thread udpListenerThread;
    private volatile boolean running = false;

    // Mesh message routing deduplication cache
    private final Set<String> processedMessageIds = Collections.synchronizedSet(new HashSet<>());
    private final List<Message> chatHistory = new CopyOnWriteArrayList<>();

    // UI Callbacks
    private MeshListener listener;

    public MeshNode(String username) throws Exception {
        this.username = username;
        this.nodeId = UUID.randomUUID().toString().substring(0, 8);
        
        // Generate E2E RSA Keys
        KeyPair kp = CryptoEngine.generateRSAKeyPair();
        this.publicKey = kp.getPublic();
        this.privateKey = kp.getPrivate();
    }

    public void start() throws IOException {
        this.running = true;
        this.localIP = UPnPHelper.getLocalIP();

        // 1. Start TCP Server on dynamic port (9090 upwards)
        this.tcpPort = findFreePort(9090);
        this.serverSocket = new ServerSocket(tcpPort);
        
        this.tcpServerThread = new Thread(this::tcpServerLoop, "TCP-Server-Thread");
        this.tcpServerThread.start();
        System.out.println("[MeshNode] TCP Server listening on " + localIP + ":" + tcpPort);

        // 2. Map Port Async using UPnP
        UPnPHelper.mapPortAsync(tcpPort, localIP, (success, extIP) -> {
            this.upnpSuccess = success;
            this.publicIP = extIP;
            if (listener != null) {
                listener.onNetworkStatusUpdated();
            }
        });

        // 3. Setup UDP Multicast for offline discovery
        setupUDPDiscovery();
    }

    private int findFreePort(int startPort) {
        int port = startPort;
        while (port < 65535) {
            try (ServerSocket ignored = new ServerSocket(port)) {
                return port;
            } catch (IOException e) {
                port++;
            }
        }
        return 9090; // Default fallback
    }

    private void tcpServerLoop() {
        while (running) {
            try {
                Socket clientSocket = serverSocket.accept();
                System.out.println("[MeshNode] Received incoming TCP connection from " + clientSocket.getRemoteSocketAddress());
                PeerConnection conn = new PeerConnection(clientSocket, this, false);
                conn.start();
            } catch (IOException e) {
                if (!running) break;
                System.err.println("[MeshNode] TCP Server accept error: " + e.getMessage());
            }
        }
    }

    private void setupUDPDiscovery() {
        try {
            multicastGroup = InetAddress.getByName(MULTICAST_ADDRESS);
            multicastSocket = new MulticastSocket(UDP_DISCOVERY_PORT);
            
            // Try to join group on default network interface
            try {
                multicastSocket.joinGroup(new InetSocketAddress(multicastGroup, UDP_DISCOVERY_PORT), NetworkInterface.getByInetAddress(InetAddress.getByName(localIP)));
            } catch (Exception e) {
                // Fallback to simpler join
                multicastSocket.joinGroup(multicastGroup);
            }

            // Start UDP Broadcaster
            this.udpBroadcasterThread = new Thread(this::udpBroadcastLoop, "UDP-Broadcaster-Thread");
            this.udpBroadcasterThread.start();

            // Start UDP Listener
            this.udpListenerThread = new Thread(this::udpListenLoop, "UDP-Listener-Thread");
            this.udpListenerThread.start();
            System.out.println("[MeshNode] UDP discovery started on multicast " + MULTICAST_ADDRESS + ":" + UDP_DISCOVERY_PORT);
        } catch (Exception e) {
            System.err.println("[MeshNode] Failed to setup UDP discovery: " + e.getMessage() + " (Running offline without autodiscovery)");
        }
    }

    private void udpBroadcastLoop() {
        while (running) {
            try {
                // Send heartbeat packet: "name,id,ip,port"
                String heartbeat = String.format("%s,%s,%s,%d", username, nodeId, localIP, tcpPort);
                byte[] buf = heartbeat.getBytes("UTF-8");
                DatagramPacket packet = new DatagramPacket(buf, buf.length, multicastGroup, UDP_DISCOVERY_PORT);
                multicastSocket.send(packet);
            } catch (IOException e) {
                if (!running) break;
            }
            try {
                Thread.sleep(4000); // Heartbeat every 4 seconds
            } catch (InterruptedException e) {
                break;
            }
        }
    }

    private void udpListenLoop() {
        byte[] buf = new byte[1024];
        while (running) {
            try {
                DatagramPacket packet = new DatagramPacket(buf, buf.length);
                multicastSocket.receive(packet);
                String msg = new String(packet.getData(), 0, packet.getLength(), "UTF-8");
                
                String[] parts = msg.split(",");
                if (parts.length == 4) {
                    String peerName = parts[0];
                    String peerId = parts[1];
                    String peerIP = parts[2];
                    int peerPort = Integer.parseInt(parts[3]);

                    // Ignore ourselves
                    if (peerId.equals(nodeId)) {
                        continue;
                    }

                    // If not currently connected, initiate a connection
                    if (!activeConnections.containsKey(peerId)) {
                        System.out.println("[MeshNode] Discovered new local peer " + peerName + " at " + peerIP + ":" + peerPort + ". Connecting...");
                        connectToPeerAsync(peerIP, peerPort);
                    }
                }
            } catch (IOException e) {
                if (!running) break;
            } catch (NumberFormatException e) {
                // Ignore corrupt packet
            }
        }
    }

    public void connectToPeerAsync(String ip, int port) {
        new Thread(() -> {
            try {
                Socket socket = new Socket();
                socket.connect(new InetSocketAddress(ip, port), 4000); // 4 seconds timeout
                PeerConnection conn = new PeerConnection(socket, this, true);
                conn.start();
            } catch (Exception e) {
                System.err.println("[MeshNode] Failed to connect to peer " + ip + ":" + port + " - " + e.getMessage());
            }
        }).start();
    }

    public void connectToInviteCode(String inviteCode) throws Exception {
        byte[] decoded = Base64.getDecoder().decode(inviteCode.trim());
        String data = new String(decoded, "UTF-8");
        String[] parts = data.split(":");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid Invite Code format.");
        }
        String ip = parts[0];
        int port = Integer.parseInt(parts[1]);
        connectToPeerAsync(ip, port);
    }

    public String generateInviteCode() {
        // Encode "IP:Port"
        String ip = "Unknown".equals(publicIP) ? localIP : publicIP;
        String connectionString = ip + ":" + tcpPort;
        return Base64.getEncoder().encodeToString(connectionString.getBytes());
    }

    // --- MESH FLOODING ROUTING & DATA PROCESSING ---

    public void handleIncomingMessage(Message msg) {
        if (processedMessageIds.contains(msg.getId())) {
            return; // Deduplicate: already routed this message
        }
        processedMessageIds.add(msg.getId());
        chatHistory.add(msg);

        // Notify UI to render the message
        if (listener != null) {
            listener.onMessageReceived(msg);
        }

        // If it is a group/channel message, relay it to all other peers in the mesh
        if ("#mesh-global".equals(msg.getChannel())) {
            relayMeshMessage(msg);
        }
    }

    private void relayMeshMessage(Message msg) {
        if (msg.getHopCount() >= 5) {
            return; // Prevent infinite routing via hop limit
        }
        
        msg.incrementHop();

        for (Map.Entry<String, PeerConnection> entry : activeConnections.entrySet()) {
            PeerConnection conn = entry.getValue();
            // Don't relay back to sender, or any node that has already relayed this message
            if (!msg.getSenderId().equals(conn.getRemoteId()) &&
                !msg.hasRelayedThrough(conn.getRemoteAddress()) &&
                conn.isHandshaked()) {
                conn.send(msg);
            }
        }
    }

    /**
     * Sends a text message. If it's a channel, we relay it through mesh. If direct, we send to the peer directly.
     */
    public void sendMessage(String text, String channel) {
        Message msg;
        if ("#mesh-global".equals(channel)) {
            // Group chat is unencrypted or signs with sender, relays via mesh
            msg = Message.createText(username, nodeId, channel, text);
            msg.addRelayNode(getLocalAddressStr());
            processedMessageIds.add(msg.getId());
            chatHistory.add(msg);
            
            // Distribute to all neighbors
            for (PeerConnection conn : activeConnections.values()) {
                if (conn.isHandshaked()) {
                    conn.send(msg);
                }
            }
            if (listener != null) {
                listener.onMessageReceived(msg);
            }
        } else {
            // Direct message: Encrypted using RSA key exchange
            PeerConnection conn = findPeerByName(channel);
            if (conn != null) {
                conn.sendTextMessage(text, channel);
                
                // Add to history locally
                msg = Message.createText(username, nodeId, channel, text);
                chatHistory.add(msg);
                if (listener != null) {
                    listener.onMessageReceived(msg);
                }
            }
        }
    }

    public void sendFile(java.io.File file, String channel) {
        if ("#mesh-global".equals(channel)) {
            // Mesh global files are sent to all direct neighbors
            for (PeerConnection conn : activeConnections.values()) {
                if (conn.isHandshaked()) {
                    conn.sendFileAsync(file, channel);
                }
            }
        } else {
            PeerConnection conn = findPeerByName(channel);
            if (conn != null) {
                conn.sendFileAsync(file, channel);
            }
        }
    }

    private PeerConnection findPeerByName(String name) {
        for (PeerConnection conn : activeConnections.values()) {
            if (conn.getRemoteName().equals(name)) {
                return conn;
            }
        }
        return null;
    }

    // --- CONNECTION CALLBACKS ---

    public void notifyPeerConnected(PeerConnection conn) {
        activeConnections.put(conn.getRemoteId(), conn);
        if (listener != null) {
            listener.onPeerListChanged();
        }
    }

    public void notifyPeerDisconnected(PeerConnection conn) {
        if (conn.getRemoteId() != null) {
            activeConnections.remove(conn.getRemoteId());
        }
        if (listener != null) {
            listener.onPeerListChanged();
        }
    }

    public void notifyFileProgress(String fileName, int progress, String status) {
        if (listener != null) {
            listener.onFileProgress(fileName, progress, status);
        }
    }

    public void shutdown() {
        running = false;
        try {
            if (multicastSocket != null) {
                multicastSocket.leaveGroup(multicastGroup);
                multicastSocket.close();
            }
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (Exception e) {}

        for (PeerConnection conn : activeConnections.values()) {
            conn.close();
        }
        activeConnections.clear();
    }

    // Getters and helper methods
    public String getUsername() { return username; }
    public String getNodeId() { return nodeId; }
    public PublicKey getPublicKey() { return publicKey; }
    public PrivateKey getPrivateKey() { return privateKey; }
    public String getLocalIP() { return localIP; }
    public int getTcpPort() { return tcpPort; }
    public String getPublicIP() { return publicIP; }
    public boolean isUpnpSuccess() { return upnpSuccess; }
    public List<Message> getChatHistory() { return chatHistory; }
    public Collection<PeerConnection> getActiveConnections() { return activeConnections.values(); }
    public String getLocalAddressStr() { return localIP + ":" + tcpPort; }

    public void setListener(MeshListener listener) { this.listener = listener; }

    public interface MeshListener {
        void onPeerListChanged();
        void onMessageReceived(Message msg);
        void onFileProgress(String fileName, int progress, String status);
        void onNetworkStatusUpdated();
    }
}
