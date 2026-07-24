# 🌐 GChat Mesh: Serverless P2P Encrypted Hybrid Chat

[![Java Version](https://img.shields.io/badge/Java-17%2B-orange.svg?style=flat-square)](https://adoptium.net/)
[![Encryption](https://img.shields.io/badge/Security-E2E%20RSA%20%26%20AES--GCM-green.svg?style=flat-square)](#-end-to-end-encryption)
[![Build Tool](https://img.shields.io/badge/Build-Maven-blue.svg?style=flat-square)](https://maven.apache.org/)
[![License](https://img.shields.io/badge/License-MIT-purple.svg?style=flat-square)](LICENSE)

**GChat Mesh** is a serverless, hybrid real-time chat and file-sharing application built in Java 17. It allows users to chat and share files completely offline over local Wi-Fi networks (using zero-config UDP multicast discovery) or across the Internet (using automated UPnP port mapping and secure Invite Codes), all without relying on central servers.

Every communication is secured end-to-end (E2E), and the app features smart local utilities like TF-IDF-based chat summarizers and inline contextual auto-translation—all running **100% offline**.

---

## 🚀 Key Features

*   **Offline Local-First Mesh**: Automatically discovers peers on the same local Wi-Fi subnet using UDP multicast (port `8888`), establishing direct TCP connections for zero-server messaging.
*   **Decentralized WAN Connections**: Connect over the Internet without a central registry. Share a Base64-encoded **Invite Code** (containing your public IP, listening port, and fingerprint) to connect directly.
*   **Zero-Config UPnP Forwarding**: Includes a custom Java Universal Plug and Play (UPnP) SOAP driver that automatically registers port mapping rules on your router, allowing internet connections without manual port forwarding.
*   **Robust E2E Cryptography**: Employs a hybrid crypto system: RSA-2048 key exchange on connection handshakes and AES-256-GCM for message and file encryption.
*   **Contextual Auto-Translation**: Translates incoming foreign language messages (Spanish, French, German, Japanese) instantly inside the chat bubble using a pure-Java local translation engine.
*   **Summary Rollups**: Generates extractive bulleted summaries of long, missed group discussions automatically using a local TF-IDF text summarizer.

---

## 📐 Architecture & Protocol Flow

GChat Mesh operates on a gossip-style mesh network. When nodes join `#mesh-global`, they form a serverless routing network:

```mermaid
sequenceDiagram
    participant User A (192.168.1.5)
    participant User B (192.168.1.10)
    participant User C (192.168.1.20)
    
    Note over User A, User B: Local Auto-Discovery (UDP Multicast)
    User A->>User B: UDP Heartbeat Broadcast (Username, Port)
    User B->>User A: Connect over TCP Socket
    
    Note over User A, User B: Cryptographic Handshake
    User A->>User B: Send RSA-2048 Public Key
    User B->>User A: Send RSA-2048 Public Key
    
    Note over User A, User B: Secure Communication (E2E)
    User A->>User B: Encrypted Message (AES-GCM ciphertext + RSA-encrypted AES key)
    
    Note over User B, User C: Mesh Routing (Flooding Relay)
    User A->>User B: Send Message to Group (#mesh-global)
    User B->>User C: Relay Message to User C (deduplicated via UUID)
```

---

## 🛠️ Tech Stack & Requirements

*   **Runtime**: OpenJDK 17 or higher.
*   **UI Framework**: Java Swing styled with **FlatLaf** (Dark/Light themes, vector icons, modern spacing).
*   **JSON Engine**: Google Gson.
*   **Build System**: Apache Maven.

---

## ⚡ Quick Start

### 1. Prerequisites
Ensure you have Java 17 and Maven setup. If you do not have Maven globally, you can execute using the local script.

### 2. Clone and Compile
Clone the repository and build the fat executable JAR:
```bash
# Build the project and package all dependencies
mvn clean package
```

### 3. Run GChat Mesh
You can launch multiple instances on the same machine to test local mesh discovery:
```bash
# Start instance 1
java -jar target/gchat-1.0-SNAPSHOT-jar-with-dependencies.jar

# Start instance 2 (on the same machine or local LAN)
java -jar target/gchat-1.0-SNAPSHOT-jar-with-dependencies.jar
```

---

## 📖 How to Use

### A. Local Subnet Chat (LAN)
1. Launch two instances of GChat Mesh on different machines connected to the same Wi-Fi router.
2. Enter unique usernames.
3. Within 4 seconds, the instances will automatically discover each other over UDP multicast and populate the **Mesh Peers** sidebar list.
4. Click on `#mesh-global` for multi-user chat, or click on a peer's name to initiate a secure, private E2E chat.

### B. Internet Chat (WAN)
1. Ensure your router has UPnP enabled (the app will configure forwarding rules automatically).
2. Click **Copy Invite Code** on the sidebar. Send this code to a friend over the internet.
3. Your friend pastes the code into the **Enter invite code** field and clicks **Connect**.
4. The client will establish a direct TCP connection, perform key exchange, and allow secure messaging.

### C. Contextual Auto-Translation
1. When a peer sends a message in Spanish, German, French, or Japanese (e.g. `"Guten Morgen mein Freund, wie geht es dir?"`), the app automatically detects the foreign language.
2. A **Translate 🌐** button will appear in their chat bubble.
3. Click the button to translate the text instantly to English inside the bubble.

### D. Conversation Summaries
1. If you open `#mesh-global` and have unread messages, a banner will slide down: `"You missed X group messages in #mesh-global."`
2. Click **Generate TF-IDF Summary** to extract the top sentences from the missed history and present them as a bulleted summary.


---

## 🔒 End-to-End Encryption Details
GChat uses a robust security envelope for private chats:
1. **Key Generation**: On startup, each node generates a unique RSA-2048 keypair.
2. **Exchange**: Upon TCP socket connection, clients exchange public keys.
3. **Transmission**:
    *   Sender generates a random ephemeral **AES-256 key**.
    *   Sender encrypts the text using **AES/GCM/NoPadding** with a random 12-byte IV.
    *   Sender encrypts the AES key with the recipient's **RSA public key**.
    *   Ciphertext and encrypted AES key are sent as a JSON object.
4. **Decryption**: Recipient decrypts the AES key using their private RSA key, then decrypts the payload.
