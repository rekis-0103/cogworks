package com.cogworks.resourcepack;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;
import java.util.concurrent.Executors;

/**
 * Lightweight embedded HTTP server that hosts cogworks-pack.zip so vanilla clients
 * automatically download the 3D models & textures upon joining the server.
 */
public final class EmbeddedResourcePackServer {

    private static final UUID PACK_UUID = UUID.nameUUIDFromBytes("cogworks-vanilla-resource-pack".getBytes());

    private final Plugin plugin;
    private HttpServer httpServer;
    private byte[] packBytes;
    private byte[] sha1Bytes;
    private String sha1Hex;
    private String publicUrl;
    private boolean required;
    private String prompt;

    public EmbeddedResourcePackServer(Plugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (!plugin.getConfig().getBoolean("resource-pack.enabled", true)) {
            plugin.getLogger().info("Embedded Resource Pack server disabled in config.yml.");
            return;
        }

        try {
            loadPackBytes();
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to load cogworks-pack.zip: " + e.getMessage());
            return;
        }

        String bindHost = plugin.getConfig().getString("resource-pack.bind-host", "0.0.0.0");
        String publicHost = plugin.getConfig().getString("resource-pack.public-host", "127.0.0.1");
        int port = plugin.getConfig().getInt("resource-pack.port", 8089);
        this.required = plugin.getConfig().getBoolean("resource-pack.required", false);
        this.prompt = plugin.getConfig().getString(
                "resource-pack.prompt",
                "Cogworks membutuhkan Resource Pack untuk menampilkan model 3D gir dan mesin."
        );
        // Append short hash query param so Minecraft clients refresh cache whenever pack changes
        this.publicUrl = "http://" + publicHost + ":" + port + "/cogworks-pack.zip?v=" + sha1Hex.substring(0, 8);

        try {
            httpServer = HttpServer.create(new InetSocketAddress(bindHost, port), 0);
            httpServer.createContext("/cogworks-pack.zip", this::handlePackRequest);
            httpServer.createContext("/health", this::handleHealthRequest);
            httpServer.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
            httpServer.start();
            plugin.getLogger().info("Embedded Resource Pack HTTP server listening on " + bindHost + ":" + port
                    + " -> " + publicUrl + " (SHA-1: " + sha1Hex + ", " + packBytes.length + " bytes)");
        } catch (IOException e) {
            plugin.getLogger().severe("Could not start embedded HTTP server on port " + port + ": " + e.getMessage());
        }
    }

    public void stop() {
        if (httpServer != null) {
            httpServer.stop(0);
            httpServer = null;
        }
    }

    public boolean isRunning() {
        return httpServer != null && packBytes != null && sha1Bytes != null;
    }

    public String getPublicUrl() {
        return publicUrl;
    }

    public String getSha1Hex() {
        return sha1Hex;
    }

    public void sendToPlayer(Player player) {
        if (!isRunning()) {
            return;
        }
        player.addResourcePack(
                PACK_UUID,
                publicUrl,
                sha1Bytes,
                prompt,
                required
        );
    }

    public boolean reloadPack() {
        try {
            loadPackBytes();
            String publicHost = plugin.getConfig().getString("resource-pack.public-host", "127.0.0.1");
            int port = plugin.getConfig().getInt("resource-pack.port", 8089);
            this.publicUrl = "http://" + publicHost + ":" + port + "/cogworks-pack.zip?v=" + sha1Hex.substring(0, 8);
            plugin.getLogger().info("Reloaded cogworks-pack.zip (SHA-1: " + sha1Hex + ")");
            return true;
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to reload resource pack: " + e.getMessage());
            return false;
        }
    }

    private void loadPackBytes() throws IOException {
        File dataDir = plugin.getDataFolder();
        if (!dataDir.exists()) {
            dataDir.mkdirs();
        }
        File externalPack = new File(dataDir, "cogworks-pack.zip");
        if (externalPack.exists() && externalPack.length() > 0) {
            this.packBytes = Files.readAllBytes(externalPack.toPath());
        } else {
            try (InputStream bundled = plugin.getResource("resourcepack/cogworks-pack.zip")) {
                if (bundled == null) {
                    throw new IOException("No cogworks-pack.zip found in plugin jar or data folder!");
                }
                this.packBytes = bundled.readAllBytes();
                Files.write(externalPack.toPath(), this.packBytes);
            }
        }
        computeSha1();
    }

    private void computeSha1() {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            this.sha1Bytes = md.digest(this.packBytes);
            StringBuilder sb = new StringBuilder(sha1Bytes.length * 2);
            for (byte b : sha1Bytes) {
                sb.append(String.format("%02x", b));
            }
            this.sha1Hex = sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 algorithm unavailable", e);
        }
    }

    private void handlePackRequest(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod()) && !"HEAD".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            exchange.close();
            return;
        }
        byte[] data = this.packBytes;
        exchange.getResponseHeaders().set("Content-Type", "application/zip");
        exchange.getResponseHeaders().set("Cache-Control", "no-cache");
        if ("HEAD".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
            return;
        }
        exchange.sendResponseHeaders(200, data.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(data);
        }
    }

    private void handleHealthRequest(HttpExchange exchange) throws IOException {
        byte[] body = ("OK " + (sha1Hex != null ? sha1Hex : "none")).getBytes();
        exchange.getResponseHeaders().set("Content-Type", "text/plain");
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    public Component statusMessage() {
        if (!isRunning()) {
            return Component.text("Resource pack server belum aktif.", NamedTextColor.RED);
        }
        return Component.text("Resource pack aktif: ", NamedTextColor.GREEN)
                .append(Component.text(publicUrl, NamedTextColor.YELLOW))
                .append(Component.text(" (SHA-1: " + sha1Hex.substring(0, 12) + "...)", NamedTextColor.GRAY));
    }
}
