package com.gchat.mesh;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Message {

    public enum Type {
        HANDSHAKE,
        TEXT,
        FILE_REQUEST,
        FILE_HEADER,
        FILE_CHUNK,
        FILE_ACK,
        DISCONNECT
    }

    private String id;
    private Type type;
    private String senderName;
    private String senderId; // Username or public key hash
    private long timestamp;
    private String channel;  // "#mesh-global" for group or username for direct

    // E2E Encrypted Payloads (Base64 encoded)
    private String encryptedKey;     // AES key encrypted with recipient's RSA public key
    private String encryptedPayload; // Payload text encrypted with AES-GCM

    // File Sharing Metadata
    private String fileName;
    private long fileSize;
    private int chunkIndex;
    private int totalChunks;
    private String fileData; // Base64 encoded chunk data

    // P2P Mesh Routing fields
    private int hopCount;
    private List<String> relayPath; // History of peer IPs/Ids that processed this packet

    // Cryptographic Handshake fields
    private String senderPublicKey; // Base64 RSA Public Key

    private static final Gson gson = new GsonBuilder().create();

    public Message() {
        this.id = UUID.randomUUID().toString();
        this.timestamp = System.currentTimeMillis();
        this.hopCount = 0;
        this.relayPath = new ArrayList<>();
    }

    public Message(Type type, String senderName, String senderId) {
        this();
        this.type = type;
        this.senderName = senderName;
        this.senderId = senderId;
    }

    public static Message createHandshake(String name, String id, String publicKeyBase64) {
        Message msg = new Message(Type.HANDSHAKE, name, id);
        msg.senderPublicKey = publicKeyBase64;
        return msg;
    }

    public static Message createText(String name, String id, String channel, String cleartext) {
        Message msg = new Message(Type.TEXT, name, id);
        msg.channel = channel;
        msg.encryptedPayload = cleartext; // Will be encrypted separately if E2E
        return msg;
    }

    public static Message createFileHeader(String name, String id, String channel, String fileName, long fileSize, int totalChunks) {
        Message msg = new Message(Type.FILE_HEADER, name, id);
        msg.channel = channel;
        msg.fileName = fileName;
        msg.fileSize = fileSize;
        msg.totalChunks = totalChunks;
        return msg;
    }

    public static Message createFileChunk(String name, String id, String channel, String fileName, int chunkIndex, int totalChunks, String base64Data) {
        Message msg = new Message(Type.FILE_CHUNK, name, id);
        msg.channel = channel;
        msg.fileName = fileName;
        msg.chunkIndex = chunkIndex;
        msg.totalChunks = totalChunks;
        msg.fileData = base64Data;
        return msg;
    }

    public static Message createFileAck(String name, String id, String fileName, int chunkIndex) {
        Message msg = new Message(Type.FILE_ACK, name, id);
        msg.fileName = fileName;
        msg.chunkIndex = chunkIndex;
        return msg;
    }

    public static Message createDisconnect(String name, String id) {
        return new Message(Type.DISCONNECT, name, id);
    }

    // JSON Serialization
    public String toJson() {
        return gson.toJson(this);
    }

    public static Message fromJson(String json) {
        return gson.fromJson(json, Message.class);
    }

    // Mesh Routing helpers
    public void incrementHop() {
        this.hopCount++;
    }

    public void addRelayNode(String nodeAddress) {
        if (this.relayPath == null) {
            this.relayPath = new ArrayList<>();
        }
        if (!this.relayPath.contains(nodeAddress)) {
            this.relayPath.add(nodeAddress);
        }
    }

    public boolean hasRelayedThrough(String nodeAddress) {
        return this.relayPath != null && this.relayPath.contains(nodeAddress);
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }
    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }
    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public String getEncryptedKey() { return encryptedKey; }
    public void setEncryptedKey(String encryptedKey) { this.encryptedKey = encryptedKey; }
    public String getEncryptedPayload() { return encryptedPayload; }
    public void setEncryptedPayload(String encryptedPayload) { this.encryptedPayload = encryptedPayload; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }
    public int getChunkIndex() { return chunkIndex; }
    public void setChunkIndex(int chunkIndex) { this.chunkIndex = chunkIndex; }
    public int getTotalChunks() { return totalChunks; }
    public void setTotalChunks(int totalChunks) { this.totalChunks = totalChunks; }
    public String getFileData() { return fileData; }
    public void setFileData(String fileData) { this.fileData = fileData; }
    public int getHopCount() { return hopCount; }
    public void setHopCount(int hopCount) { this.hopCount = hopCount; }
    public List<String> getRelayPath() { return relayPath; }
    public void setRelayPath(List<String> relayPath) { this.relayPath = relayPath; }
    public String getSenderPublicKey() { return senderPublicKey; }
    public void setSenderPublicKey(String senderPublicKey) { this.senderPublicKey = senderPublicKey; }
}
