package com.github.codealpha;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Embedded HTTP server that exposes a REST JSON API and serves the frontend
 * static files. Runs on port 8088 by default to match the MiniDC frontend proxy,
 * but is configurable. All endpoints delegate to HotelService.
 */
public class HotelServer {

    private static final int DEFAULT_PORT = 8088;
    private final HotelService service;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private HttpServer server;
    private final Path webappRoot;

    public HotelServer(HotelService service) {
        this(service, DEFAULT_PORT);
    }

    public HotelServer(HotelService service, int port) {
        this.service = service;
        this.webappRoot = Paths.get("src", "main", "resources", "webapp").toAbsolutePath();
        try {
            this.server = HttpServer.create(new InetSocketAddress(port), 0);
        } catch (IOException e) {
            throw new RuntimeException("Could not create HTTP server on port " + port, e);
        }
        registerRoutes();
    }

    private void registerRoutes() {
        // API
        server.createContext("/api/rooms", new RoomsHandler());
        server.createContext("/api/rooms/available", new AvailableRoomsHandler());
        server.createContext("/api/reservations", new ReservationsHandler());
        server.createContext("/api/reservations/cancel", new CancelHandler());
        server.createContext("/api/stats", new StatsHandler());
        // Frontend static + SPA fallback
        server.createContext("/", new FrontendHandler());
        server.setExecutor(null); // default executor
    }

    public void start() {
        server.start();
        System.out.println("Hotel Reservation API running at http://localhost:" + server.getAddress().getPort());
        System.out.println("Frontend: http://localhost:" + server.getAddress().getPort() + "/");
    }

    public void stop() {
        server.stop(0);
    }

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try { port = Integer.parseInt(args[0]); } catch (NumberFormatException ignored) {}
        }
        HotelServer s = new HotelServer(new HotelService(), port);
        s.start();
        System.out.println("Press Ctrl+C to stop.");
    }

    /* ---------------------------------------------------------------- helpers */

    private void sendJson(HttpExchange exchange, int status, Object body) throws IOException {
        String json = gson.toJson(body);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void sendError(HttpExchange exchange, int status, String message) throws IOException {
        Map<String, String> err = new HashMap<>();
        err.put("error", message);
        sendJson(exchange, status, err);
    }

    private Map<String, String> parseQuery(String query) {
        Map<String, String> params = new HashMap<>();
        if (query == null) return params;
        for (String param : query.split("&")) {
            String[] pair = param.split("=", 2);
            if (pair.length == 2) {
                params.put(decode(pair[0]), decode(pair[1]));
            } else if (pair.length == 1) {
                params.put(decode(pair[0]), "");
            }
        }
        return params;
    }

    private String decode(String s) {
        try {
            return java.net.URLDecoder.decode(s, StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            return s;
        }
    }

    private String readBody(HttpExchange exchange) throws IOException {
        InputStream is = exchange.getRequestBody();
        StringBuilder sb = new StringBuilder();
        int n;
        while ((n = is.read()) != -1) {
            sb.append((char) n);
        }
        return sb.toString();
    }

    /* ---------------------------------------------------------------- handlers */

    private class RoomsHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJson(exchange, 200, service.getRooms());
            } else {
                sendError(exchange, 405, "Method not allowed");
            }
        }
    }

    private class AvailableRoomsHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendError(exchange, 405, "Method not allowed");
                return;
            }
            Map<String, String> params = parseQuery(exchange.getRequestURI().getQuery());
            String ci = params.get("checkIn");
            String co = params.get("checkOut");
            if (ci == null || co == null) {
                sendError(exchange, 400, "checkIn and checkOut query params required (YYYY-MM-DD)");
                return;
            }
            List<Room> available = service.getAvailableRooms(ci, co);
            sendJson(exchange, 200, available);
        }
    }

    private class ReservationsHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            if ("GET".equalsIgnoreCase(method)) {
                sendJson(exchange, 200, service.getPaidReservations());
            } else if ("POST".equalsIgnoreCase(method)) {
                String body = readBody(exchange);
                CreateRequest req = gson.fromJson(body, CreateRequest.class);
                if (req == null || req.customerName == null || req.checkIn == null || req.checkOut == null) {
                    sendError(exchange, 400, "customerName, roomNumber, checkIn, checkOut required");
                    return;
                }
                HotelService.Result<Reservation> result = service.createReservation(
                        req.customerName, req.roomNumber, req.checkIn, req.checkOut, req.paymentMethod);
                if (result.ok) {
                    sendJson(exchange, 201, result.value);
                } else {
                    sendError(exchange, 400, result.error);
                }
            } else {
                sendError(exchange, 405, "Method not allowed");
            }
        }
    }

    private class CancelHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendError(exchange, 405, "Method not allowed");
                return;
            }
            String body = readBody(exchange);
            CancelRequest req = gson.fromJson(body, CancelRequest.class);
            if (req == null || req.customerName == null) {
                sendError(exchange, 400, "customerName required");
                return;
            }
            HotelService.Result<Boolean> result = service.cancelReservation(req.customerName);
            if (result.ok) {
                sendJson(exchange, 200, Map.of("message", "Reservation cancelled for " + req.customerName));
            } else {
                sendError(exchange, 400, result.error);
            }
        }
    }

    private class StatsHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJson(exchange, 200, service.getStats());
            } else {
                sendError(exchange, 405, "Method not allowed");
            }
        }
    }

    /* ---------------------------------------------------------------- frontend */

    private class FrontendHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if ("/".equals(path)) {
                path = "/index.html";
            }
            Path file = webappRoot.resolve(path.substring(1)).normalize();
            // Prevent path traversal outside webappRoot
            if (!file.startsWith(webappRoot)) {
                sendError(exchange, 403, "Forbidden");
                return;
            }
            if (Files.isDirectory(file)) {
                file = file.resolve("index.html");
            }
            if (Files.exists(file) && Files.isRegularFile(file)) {
                String contentType = contentTypeFor(file);
                exchange.getResponseHeaders().set("Content-Type", contentType + "; charset=UTF-8");
                byte[] bytes = Files.readAllBytes(file);
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            } else {
                // SPA fallback: serve index.html for client-side routing
                Path index = webappRoot.resolve("index.html");
                if (Files.exists(index)) {
                    exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                    byte[] bytes = Files.readAllBytes(index);
                    exchange.sendResponseHeaders(200, bytes.length);
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(bytes);
                    }
                } else {
                    sendError(exchange, 404, "Not found");
                }
            }
        }

        private String contentTypeFor(Path file) {
            String name = file.getFileName().toString().toLowerCase();
            if (name.endsWith(".html")) return "text/html";
            if (name.endsWith(".css")) return "text/css";
            if (name.endsWith(".js")) return "application/javascript";
            if (name.endsWith(".png")) return "image/png";
            if (name.endsWith(".jpg") || name.endsWith(".jpeg")) return "image/jpeg";
            if (name.endsWith(".svg")) return "image/svg+xml";
            if (name.endsWith(".ico")) return "image/x-icon";
            return "application/octet-stream";
        }
    }

    /* ---------------------------------------------------------------- request DTOs */

    public static class CreateRequest {
        public String customerName;
        public int roomNumber;
        public String checkIn;
        public String checkOut;
        public String paymentMethod;
    }

    public static class CancelRequest {
        public String customerName;
    }
}
