package me.rekis.cogworks.resourcepack;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;
import java.util.concurrent.Executors;

/**
 * HTTPS-first Vanilla Resource Pack service using official Paper/Adventure ResourcePackRequest API.
 * - Production mode: uses configured HTTPS URL + SHA-1 checksum (built by Gradle).
 * - Optional Dev mode: runs a local embedded HTTP server only when configured & URL is blank.
 */
public final class ResourcePackService {

    private static final UUID PACK_UUID = UUID.nameUUIDFromBytes("gearhaven-cogworks-resource-pack".getBytes());

    private final Plugin plugin;
    private HttpServer devHttpServer;
    private byte[] localPackBytes;
    private String activeUrl;
    private String activeSha1Hex;
    private boolean required;
    private Component prompt;
    private String modeLabel = "disabled";

    public ResourcePackService(Plugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (!plugin.getConfig().getBoolean("resource-pack.enabled", true)) {
            plugin.getLogger().info("Resource pack delivery disabled in config.yml.");
            return;
        }

        this.required = plugin.getConfig().getBoolean("resource-pack.required", false);
        this.prompt = Component.text(
                plugin.getConfig().getString(
                        "resource-pack.prompt",
                        "Gearhaven membutuhkan Resource Pack Cogworks untuk menampilkan model 3D gir dan mesin."
                ),
                NamedTextColor.GOLD
        );

        String configuredUrl = plugin.getConfig().getString("resource-pack.url", "").trim();
        String configuredSha1 = plugin.getConfig().getString("resource-pack.sha1", "").trim().toLowerCase();

        if (!configuredUrl.isEmpty() && !configuredSha1.isEmpty()) {
            this.activeUrl = configuredUrl;
            this.activeSha1Hex = configuredSha1;
            this.modeLabel = "HTTPS/External";
            plugin.getLogger().info("Resource Pack configured via External URL: " + activeUrl + " (SHA-1: " + activeSha1Hex + ")");
            return;
        }

        if (plugin.getConfig().getBoolean("resource-pack.dev-embedded-server.enabled", false)) {
            startDevEmbeddedServer();
        } else {
            plugin.getLogger().warning("Resource Pack enabled, but resource-pack.url/sha1 is blank and dev-embedded-server is disabled.");
        }
    }

    private void startDevEmbeddedServer() {
        try {
            loadLocalPackBytes();
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to load local cogworks-pack.zip: " + e.getMessage());
            return;
        }

        String bindHost = plugin.getConfig().getString("resource-pack.dev-embedded-server.bind-host", "0.0.0.0");
        String publicHost = plugin.getConfig().getString("resource-pack.dev-embedded-server.public-host", "127.0.0.1");
        int port = plugin.getConfig().getInt("resource-pack.dev-embedded-server.port", 8089);

        this.activeUrl = "http://" + publicHost + ":" + port + "/cogworks-pack.zip?v=" + activeSha1Hex.substring(0, 8);
        this.modeLabel = "Dev Embedded HTTP";

        try {
            devHttpServer = HttpServer.create(new InetSocketAddress(bindHost, port), 0);
            devHttpServer.createContext("/cogworks-pack.zip", this::handlePackRequest);
            devHttpServer.createContext("/health", this::handleHealthRequest);
            devHttpServer.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
            devHttpServer.start();
            plugin.getLogger().info("[DEV] Embedded Resource Pack HTTP server listening on " + bindHost + ":" + port
                    + " -> " + activeUrl + " (SHA-1: " + activeSha1Hex + ", " + localPackBytes.length + " bytes)");
        } catch (IOException e) {
            plugin.getLogger().severe("Could not start dev embedded HTTP server on port " + port + ": " + e.getMessage());
        }
    }

    public void stop() {
        if (devHttpServer != null) {
            devHttpServer.stop(0);
            devHttpServer = null;
        }
    }

    public boolean isActive() {
        return activeUrl != null && !activeUrl.isEmpty() && activeSha1Hex != null && activeSha1Hex.length() == 40;
    }

    public void sendToPlayer(Player player) {
        if (!isActive()) return;
        ResourcePackInfo info = ResourcePackInfo.resourcePackInfo()
                .id(PACK_UUID)
                .uri(URI.create(activeUrl))
                .hash(activeSha1Hex)
                .build();
        ResourcePackRequest request = ResourcePackRequest.resourcePackRequest()
                .packs(info)
                .prompt(prompt)
                .required(required)
                .build();
        player.sendResourcePacks(request);
    }

    public boolean reload() {
        stop();
        plugin.reloadConfig();
        this.activeUrl = null;
        this.activeSha1Hex = null;
        start();
        return isActive();
    }

    private void loadLocalPackBytes() throws IOException {
        File dataDir = plugin.getDataFolder();
        if (!dataDir.exists()) dataDir.mkdirs();
        File externalPack = new File(dataDir, "cogworks-pack.zip");
        if (externalPack.exists() && externalPack.length() > 0) {
            this.localPackBytes = Files.readAllBytes(externalPack.toPath());
        } else {
            try (InputStream bundled = plugin.getResource("resourcepack/cogworks-pack.zip")) {
                if (bundled == null) {
                    throw new IOException("No cogworks-pack.zip found in plugin jar or data folder!");
                }
                this.localPackBytes = bundled.readAllBytes();
                Files.write(externalPack.toPath(), this.localPackBytes);
            }
        }
        this.activeSha1Hex = computeSha1Hex(this.localPackBytes);
    }

    private static String computeSha1Hex(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] digest = md.digest(bytes);
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 unavailable", e);
        }
    }

    private void handlePackRequest(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod()) && !"HEAD".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            exchange.close();
            return;
        }
        byte[] data = this.localPackBytes;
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
        byte[] body = ("OK " + (activeSha1Hex != null ? activeSha1Hex : "none")).getBytes();
        exchange.getResponseHeaders().set("Content-Type", "text/plain");
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    public Component statusMessage() {
        if (!isActive()) {
            return Component.text("Resource pack belum aktif (set resource-pack.url & sha1 atau aktifkan dev-embedded-server).", NamedTextColor.RED);
        }
        return Component.text("Resource pack [" + modeLabel + "]: ", NamedTextColor.GREEN)
                .append(Component.text(activeUrl, NamedTextColor.YELLOW))
                .append(Component.text(" (SHA-1: " + activeSha1Hex.substring(0, 12) + "...)", NamedTextColor.GRAY));
    }
}
