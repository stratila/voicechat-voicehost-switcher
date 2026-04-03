package io.stratila.voicehostswitcher.configuration.objects;

import java.net.InetSocketAddress;
import java.util.List;

public class ProxyEntry {

    private final String name;
    private final String host;
    private final String address;
    private final int port;
    private final boolean isDefault;
    private final List<String> countries;

    public ProxyEntry(String name, String host, boolean isDefault, List<String> countries) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Proxy name must not be null or blank");
        }
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("Proxy host must not be null or blank for proxy '" + name + "'");
        }
        if (countries == null) {
            throw new IllegalArgumentException("Countries list must not be null for proxy '" + name + "'");
        }

        // Parse host:port using InetSocketAddress
        int lastColon = host.lastIndexOf(':');
        if (lastColon == -1) {
            throw new IllegalArgumentException(
                    "Invalid host format for proxy '" + name + "': expected 'host:port', got '" + host + "'");
        }

        String hostPart = host.substring(0, lastColon);
        String portPart = host.substring(lastColon + 1);

        try {
            int portNum = Integer.parseInt(portPart);
            // Use InetSocketAddress to validate the host:port combination
            InetSocketAddress socketAddress = new InetSocketAddress(hostPart, portNum);

            this.address = socketAddress.getHostString();
            this.port = socketAddress.getPort();
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Invalid port in host for proxy '" + name + "': '" + portPart + "' is not a valid number", e);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid host or port for proxy '" + name + "': " + e.getMessage(), e);
        }

        this.name = name;
        this.host = host;
        this.isDefault = isDefault;
        this.countries = countries;
    }

    public String getName() {
        return name;
    }

    /**
     * The full host address in the format "host:port", e.g. "192.168.1.10:8080"
     */
    public String getHost() {
        return host;
    }

    /**
     * The hostname or IP address part, e.g. "192.168.1.10"
     */
    public String getAddress() {
        return address;
    }

    /**
     * The port number, e.g. 8080
     */
    public int getPort() {
        return port;
    }

    public boolean isDefault() {
        return isDefault;
    }

    /**
     * Country codes this proxy should be used for, e.g. ["US", "CA"].
     * Empty list means it applies to all countries.
     */
    public List<String> getCountries() {
        return countries;
    }

    @Override
    public String toString() {
        return "ProxyEntry{name='" + name + "', address='" + address + "', port=" + port + ", isDefault=" + isDefault
                + ", countries=" + countries + "}";
    }

}

