package com.gchat.mesh;

import com.gchat.crypto.CryptoEngine;
import java.io.*;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Base64;

public class PeerConnection {

    private final Socket socket;
    private final MeshNode node;
    private BufferedReader in;
    private PrintWriter out;
    private Thread readThread;

    private String remoteName = "Unknown Peer";
    private String remoteId = ""; // Public key fingerprint or host:port
    private String remotePublicKeyBase64 = null;
    private java.security.PublicKey remotePublicKey = null;
    private boolean handshaked = false;
    
    private String remoteAddress; // host:port
    private boolean isOutgoing = false;

    // File transfer state
    private FileOutputStream activeFileOut = null;
    private String activeFileName = null;
    private long activeFileSize = 0;
    private int receivedChunksCount = 0;
    
    // File sending state
    private volatile boolean sendingFile = false;

    public PeerConnection(Socket socket, MeshNode node, boolean isOutgoing) {
        this.socket = socket;
        this.node = node;
        this.isOutgoing = isOutgoing;
        this.remoteAddress = socket.getInetAddress().getHostAddress() + ":" + socket.getPort();
        
        try {
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
            this.out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);
        } catch (IOException e) {
            System.err.println("[PeerConnection] Error setting up streams: " + e.getMessage());
            close();
        }
    }

    public void start() {
        this.readThread = new Thread(this::readLoop);
        this.readThread.start();

        // If we initiated the connection, send the handshake immediately
        if (isOutgoing) {
            sendHandshake();
        }
    }

    private void readLoop() {
        try {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                Message msg = Message.fromJson(line);
                handleMessage(msg);
            }
        } catch (IOException e) {
            System.out.println("[PeerConnection] Connection lost with " + remoteName + " (" + remoteAddress + ")");
        } catch (Exception e) {
            System.err.println("[PeerConnection] Error in read loop: " + e.getMessage());
        } finally {
            close();
        }
    }

    private void handleMessage(Message msg) {
        // Track the relay path to avoid loops and mesh routing duplication
        msg.addRelayNode(node.getLocalAddressStr());

        switch (msg.getType()) {
            case HANDSHAKE:
                this.remoteName = msg.getSenderName();
                this.remoteId = msg.getSenderId();
                this.remotePublicKeyBase64 = msg.getSenderPublicKey();
                try {
                    this.remotePublicKey = CryptoEngine.stringToPublicKey(this.remotePublicKeyBase64);
                    this.handshaked = true;
                    System.out.println("[PeerConnection] E2E handshake complete with " + remoteName + " (" + remoteAddress + ")");
                    
                    // Reply with handshake if we didn't send it yet (i.e. we are the incoming connection)
                    if (!isOutgoing) {
                        sendHandshake();
                    }
                    
                    node.notifyPeerConnected(this);
                } catch (Exception e) {
                    System.err.println("[PeerConnection] Failed to parse peer public key: " + e.getMessage());
                    close();
                }
                break;

            case TEXT:
                // Decrypt message if encrypted
                if (msg.getEncryptedKey() != null && !msg.getEncryptedKey().isEmpty()) {
                    try {
                        String decrypted = CryptoEngine.decryptFromPeer(
                                msg.getEncryptedKey(), msg.getEncryptedPayload(), node.getPrivateKey());
                        msg.setEncryptedPayload(decrypted); // Replace ciphertext with cleartext
                    } catch (Exception e) {
                        System.err.println("[PeerConnection] Failed to decrypt message: " + e.getMessage());
                        msg.setEncryptedPayload("[Decryption Failed - Security mismatch]");
                    }
                }
                node.handleIncomingMessage(msg);
                break;

            case FILE_HEADER:
                handleFileHeader(msg);
                break;

            case FILE_CHUNK:
                handleFileChunk(msg);
                break;

            case FILE_ACK:
                synchronized (this) {
                    this.notifyAll(); // Wake up the file sending thread for next chunk
                }
                break;

            case DISCONNECT:
                close();
                break;
        }
    }

    private void sendHandshake() {
        String myPubStr = CryptoEngine.publicKeyToString(node.getPublicKey());
        Message handshake = Message.createHandshake(node.getUsername(), node.getNodeId(), myPubStr);
        send(handshake);
    }

    public synchronized void send(Message msg) {
        if (out != null) {
            out.println(msg.toJson());
        }
    }

    /**
     * Sends a text message, encrypting it first if E2E is established.
     */
    public void sendTextMessage(String text, String channel) {
        Message msg = Message.createText(node.getUsername(), node.getNodeId(), channel, text);
        
        // Encrypt if we have the peer's public key (direct 1-to-1 secure chat)
        if (remotePublicKey != null && !"#mesh-global".equals(channel)) {
            try {
                CryptoEngine.EncryptedResult result = CryptoEngine.encryptForPeer(text, remotePublicKey);
                msg.setEncryptedKey(result.encryptedKeyBase64);
                msg.setEncryptedPayload(result.ciphertextBase64);
            } catch (Exception e) {
                System.err.println("[PeerConnection] Failed to encrypt message: " + e.getMessage());
                // Fallback to cleartext if crypto fails, but log a warning
            }
        }
        send(msg);
    }

    // --- FILE SHARING LOGIC ---

    public void sendFileAsync(File file, String channel) {
        new Thread(() -> {
            try {
                sendingFile = true;
                byte[] data = Files.readAllBytes(Paths.get(file.getAbsolutePath()));
                int chunkSize = 49152; // 48KB chunks to prevent large network packets
                int totalChunks = (int) Math.ceil((double) data.length / chunkSize);
                
                // Send File Header and wait for initial receiver setup ACK (index -1)
                Message header = Message.createFileHeader(node.getUsername(), node.getNodeId(), channel, file.getName(), data.length, totalChunks);
                synchronized (this) {
                    send(header);
                    this.wait(5000); // 5s timeout for receiver setup
                }
                
                node.notifyFileProgress(file.getName(), 0, "Uploading");

                for (int i = 0; i < totalChunks; i++) {
                    int offset = i * chunkSize;
                    int length = Math.min(chunkSize, data.length - offset);
                    byte[] chunk = new byte[length];
                    System.arraycopy(data, offset, chunk, 0, length);
                    
                    String base64Data = Base64.getEncoder().encodeToString(chunk);
                    Message chunkMsg = Message.createFileChunk(node.getUsername(), node.getNodeId(), channel, file.getName(), i, totalChunks, base64Data);
                    
                    synchronized (this) {
                        send(chunkMsg);
                        // Wait for ACK from peer before sending next chunk (Stop-and-Wait)
                        this.wait(5000); // 5s timeout
                    }
                    
                    int progress = (int) (((double) (i + 1) / totalChunks) * 100);
                    node.notifyFileProgress(file.getName(), progress, "Uploading");
                }
                
                System.out.println("[File] Successfully sent file: " + file.getName());
                node.notifyFileProgress(file.getName(), 100, "Upload Complete");
            } catch (Exception e) {
                System.err.println("[File] Error sending file: " + e.getMessage());
                node.notifyFileProgress(file.getName(), 0, "Upload Failed: " + e.getMessage());
            } finally {
                sendingFile = false;
            }
        }).start();
    }

    private void handleFileHeader(Message msg) {
        try {
            this.activeFileName = msg.getFileName();
            this.activeFileSize = msg.getFileSize();
            this.receivedChunksCount = 0;

            String downloadsDir = "downloads";
            Files.createDirectories(Paths.get(downloadsDir));
            File saveFile = new File(downloadsDir, activeFileName);
            this.activeFileOut = new FileOutputStream(saveFile);

            System.out.println("[File] Receiving file: " + activeFileName + " (" + activeFileSize + " bytes)");
            node.notifyFileProgress(activeFileName, 0, "Downloading");
            
            // Send ACK for header
            send(Message.createFileAck(node.getUsername(), node.getNodeId(), activeFileName, -1));
        } catch (IOException e) {
            System.err.println("[File] Failed to initialize file download: " + e.getMessage());
            node.notifyFileProgress(msg.getFileName(), 0, "Download Error");
        }
    }

    private void handleFileChunk(Message msg) {
        if (activeFileOut == null || activeFileName == null) {
            return;
        }

        try {
            byte[] chunkData = Base64.getDecoder().decode(msg.getFileData());
            activeFileOut.write(chunkData);
            receivedChunksCount++;

            int totalChunks = msg.getTotalChunks(); // Or get from header
            int progress = (int) (((double) receivedChunksCount / msg.getTotalChunks()) * 100);
            node.notifyFileProgress(activeFileName, progress, "Downloading");

            // Send ACK back to speed up next chunk
            send(Message.createFileAck(node.getUsername(), node.getNodeId(), activeFileName, msg.getChunkIndex()));

            // If it is the last chunk, finalize
            if (msg.getChunkIndex() == msg.getTotalChunks() - 1) {
                activeFileOut.flush();
                activeFileOut.close();
                activeFileOut = null;
                
                System.out.println("[File] Completed downloading file: " + activeFileName);
                node.notifyFileProgress(activeFileName, 100, "Saved to downloads/");
                
                // Print system notification in chat
                Message systemMsg = Message.createText("System", "system", msg.getChannel(), 
                        "Received file: " + activeFileName + " (Saved to " + Paths.get("downloads").toAbsolutePath() + ")");
                node.handleIncomingMessage(systemMsg);
                
                activeFileName = null;
            }
        } catch (Exception e) {
            System.err.println("[File] Error writing file chunk: " + e.getMessage());
            node.notifyFileProgress(activeFileName, 0, "Download Failed");
            try {
                if (activeFileOut != null) activeFileOut.close();
            } catch (IOException ex) {}
            activeFileOut = null;
            activeFileName = null;
        }
    }

    public void close() {
        try {
            if (activeFileOut != null) {
                activeFileOut.close();
            }
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            // Ignore
        }
        node.notifyPeerDisconnected(this);
    }

    // Getters
    public String getRemoteName() { return remoteName; }
    public String getRemoteId() { return remoteId; }
    public String getRemoteAddress() { return remoteAddress; }
    public boolean isHandshaked() { return handshaked; }
    public java.security.PublicKey getRemotePublicKey() { return remotePublicKey; }
}
