package com.gchat.network;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.*;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UPnPHelper {

    private static String publicIP = "Unknown";
    private static boolean upnpMapped = false;
    private static String controlURL = null;
    private static String serviceType = null;

    /**
     * Attempts to map the specified local port on the router to the WAN.
     * Also resolves the WAN IP address. Runs asynchronously to prevent freezing.
     */
    public static void mapPortAsync(int port, String localIP, UPnPCallback callback) {
        new Thread(() -> {
            try {
                // 1. Fetch public IP via Web API first as a fast, reliable backup
                resolvePublicIPWeb();

                // 2. SSDP discovery for UPnP router
                discoverUPnP(2000);

                if (controlURL != null && serviceType != null) {
                    // 3. Perform port mapping SOAP request
                    boolean success = sendPortMappingRequest(port, localIP);
                    if (success) {
                        upnpMapped = true;
                        // 4. Resolve public IP via UPnP if web lookup didn't succeed
                        if ("Unknown".equals(publicIP)) {
                            resolvePublicIPUPnP();
                        }
                    }
                }
            } catch (Exception e) {
                System.err.println("[UPnP] Failed to configure auto port-mapping: " + e.getMessage());
            } finally {
                if (callback != null) {
                    callback.onResult(upnpMapped, publicIP);
                }
            }
        }).start();
    }

    /**
     * SSDP Discovery of Internet Gateway Devices.
     */
    private static void discoverUPnP(int timeoutMs) {
        String ssdpRequest = "M-SEARCH * HTTP/1.1\r\n" +
                "HOST: 239.255.255.250:1900\r\n" +
                "MAN: \"ssdp:discover\"\r\n" +
                "MX: 2\r\n" +
                "ST: urn:schemas-upnp-org:device:InternetGatewayDevice:1\r\n\r\n";

        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setSoTimeout(timeoutMs);
            byte[] txBuf = ssdpRequest.getBytes();
            DatagramPacket txPacket = new DatagramPacket(
                    txBuf, txBuf.length, InetAddress.getByName("239.255.255.250"), 1900);
            socket.send(txPacket);

            byte[] rxBuf = new byte[8192];
            long startTime = System.currentTimeMillis();
            while (System.currentTimeMillis() - startTime < timeoutMs) {
                DatagramPacket rxPacket = new DatagramPacket(rxBuf, rxBuf.length);
                try {
                    socket.receive(rxPacket);
                    String response = new String(rxPacket.getData(), 0, rxPacket.getLength());
                    if (parseSSDPResponse(response)) {
                        break;
                    }
                } catch (SocketTimeoutException e) {
                    break;
                }
            }
        } catch (Exception e) {
            System.err.println("[UPnP] Discovery socket error: " + e.getMessage());
        }
    }

    private static boolean parseSSDPResponse(String response) {
        // Look for LOCATION header
        String location = null;
        for (String line : response.split("\r\n")) {
            if (line.toLowerCase().startsWith("location:")) {
                location = line.substring(9).trim();
                break;
            }
        }
        if (location == null) return false;

        try {
            // Fetch the XML descriptor at LOCATION
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(2))
                    .build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(location))
                    .GET()
                    .build();
            HttpResponse<String> xmlResponse = client.send(request, HttpResponse.BodyHandlers.ofString());
            String xml = xmlResponse.body();

            // Find WANIPConnection or WANPPPConnection service details
            return parseServiceDescriptor(xml, location);
        } catch (Exception e) {
            System.err.println("[UPnP] Failed to fetch device descriptor: " + e.getMessage());
            return false;
        }
    }

    private static boolean parseServiceDescriptor(String xml, String locationURL) throws Exception {
        // We look for service type WANIPConnection or WANPPPConnection
        String patternStr = "<service>.*?<serviceType>(urn:schemas-upnp-org:service:WAN(IP|PPP)Connection:1)</serviceType>.*?<controlURL>(.*?)</controlURL>.*?</service>";
        Pattern pattern = Pattern.compile(patternStr, Pattern.DOTALL);
        Matcher matcher = pattern.matcher(xml);
        if (matcher.find()) {
            serviceType = matcher.group(1);
            String rawControlURL = matcher.group(3);

            // Reconstruct absolute control URL
            URL descURL = new URL(locationURL);
            if (rawControlURL.startsWith("http://") || rawControlURL.startsWith("https://")) {
                controlURL = rawControlURL;
            } else {
                if (!rawControlURL.startsWith("/")) {
                    rawControlURL = "/" + rawControlURL;
                }
                controlURL = descURL.getProtocol() + "://" + descURL.getHost() + ":" + descURL.getPort() + rawControlURL;
            }
            System.out.println("[UPnP] Found service: " + serviceType);
            System.out.println("[UPnP] Control URL: " + controlURL);
            return true;
        }
        return false;
    }

    private static boolean sendPortMappingRequest(int port, String localIP) {
        String soapBody = "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n" +
                "<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\">\n" +
                "  <s:Body>\n" +
                "    <u:AddPortMapping xmlns:u=\"" + serviceType + "\">\n" +
                "      <NewRemoteHost></NewRemoteHost>\n" +
                "      <NewExternalPort>" + port + "</NewExternalPort>\n" +
                "      <NewProtocol>TCP</NewProtocol>\n" +
                "      <NewInternalPort>" + port + "</NewInternalPort>\n" +
                "      <NewInternalClient>" + localIP + "</NewInternalClient>\n" +
                "      <NewEnabled>1</NewEnabled>\n" +
                "      <NewPortMappingDescription>GChat Mesh Node</NewPortMappingDescription>\n" +
                "      <NewLeaseDuration>0</NewLeaseDuration>\n" +
                "    </u:AddPortMapping>\n" +
                "  </s:Body>\n" +
                "</s:Envelope>";

        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(controlURL).openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "text/xml; charset=\"utf-8\"");
            conn.setRequestProperty("SOAPAction", "\"" + serviceType + "#AddPortMapping\"");
            
            try (OutputStream os = conn.getOutputStream()) {
                os.write(soapBody.getBytes("UTF-8"));
            }

            int code = conn.getResponseCode();
            if (code == 200) {
                System.out.println("[UPnP] Port " + port + " mapped successfully to local client " + localIP);
                return true;
            } else {
                System.err.println("[UPnP] Port mapping failed with HTTP code: " + code);
            }
        } catch (Exception e) {
            System.err.println("[UPnP] SOAP Request error: " + e.getMessage());
        }
        return false;
    }

    private static void resolvePublicIPUPnP() {
        String soapBody = "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n" +
                "<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\">\n" +
                "  <s:Body>\n" +
                "    <u:GetExternalIPAddress xmlns:u=\"" + serviceType + "\"/>\n" +
                "  </s:Body>\n" +
                "</s:Envelope>";

        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(controlURL).openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "text/xml; charset=\"utf-8\"");
            conn.setRequestProperty("SOAPAction", "\"" + serviceType + "#GetExternalIPAddress\"");
            
            try (OutputStream os = conn.getOutputStream()) {
                os.write(soapBody.getBytes("UTF-8"));
            }

            int code = conn.getResponseCode();
            if (code == 200) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                    Pattern p = Pattern.compile("<NewExternalIPAddress>(.*?)</NewExternalIPAddress>");
                    Matcher m = p.matcher(response.toString());
                    if (m.find()) {
                        publicIP = m.group(1);
                        System.out.println("[UPnP] Resolved public IP via UPnP: " + publicIP);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[UPnP] Failed to get public IP via UPnP: " + e.getMessage());
        }
    }

    private static void resolvePublicIPWeb() {
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(3))
                    .build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.ipify.org"))
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                publicIP = response.body().trim();
                System.out.println("[Network] Resolved WAN IP via Web API: " + publicIP);
            }
        } catch (Exception e) {
            System.err.println("[Network] Web WAN IP lookup failed (offline?): " + e.getMessage());
        }
    }

    /**
     * Resolves the primary local network IP address by establishing a dummy UDP socket.
     */
    public static String getLocalIP() {
        try (DatagramSocket socket = new DatagramSocket()) {
            // Establish a dummy socket to resolve local routing interface IP.
            // Port/IP doesn't need to be active.
            socket.connect(InetAddress.getByName("8.8.8.8"), 10002);
            return socket.getLocalAddress().getHostAddress();
        } catch (Exception e) {
            try {
                return InetAddress.getLocalHost().getHostAddress();
            } catch (Exception ex) {
                return "127.0.0.1";
            }
        }
    }

    public static boolean isUpnpMapped() {
        return upnpMapped;
    }

    public static String getPublicIP() {
        return publicIP;
    }

    public interface UPnPCallback {
        void onResult(boolean success, String publicIP);
    }
}
