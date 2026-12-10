package com.nie.bdms.web;

import com.nie.bdms.exception.BdmsException;
import com.nie.bdms.exception.ValidationException;
import com.nie.bdms.model.BloodGroup;
import com.nie.bdms.model.BloodRequest;
import com.nie.bdms.model.DashboardStats;
import com.nie.bdms.model.DonationRecord;
import com.nie.bdms.model.Donor;
import com.nie.bdms.model.DonorStatus;
import com.nie.bdms.model.RequestStatus;
import com.nie.bdms.model.UrgencyLevel;
import com.nie.bdms.model.UserRole;
import com.nie.bdms.service.AuthService;
import com.nie.bdms.service.BloodDonationService;
import com.nie.bdms.util.JsonUtil;
import com.nie.bdms.util.LocationResolver;
import com.nie.bdms.util.ValidationUtil;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Pure-Java embedded HTTP server built on {@link HttpServer} ({@code jdk.httpserver}).
 * Serves both the REST API endpoints and static web assets.
 */
public class BdmsHttpServer {
    private final int port;
    private final BloodDonationService service;
    private final AuthService authService;
    private final Path staticRoot;
    private HttpServer server;

    public BdmsHttpServer(int port,
                          BloodDonationService service,
                          AuthService authService,
                          Path staticRoot) {
        this.port = port;
        this.service = service;
        this.authService = authService;
        this.staticRoot = staticRoot;
    }

    public void start() throws IOException {
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(Executors.newFixedThreadPool(8, runnable -> {
            Thread t = new Thread(runnable, "bdms-http-worker");
            t.setDaemon(true);
            return t;
        }));

        server.createContext("/api/health", exchange -> handleApi(exchange, this::handleHealth));
        server.createContext("/api/auth/login", exchange -> handleApi(exchange, this::handleRoleLogin));
        server.createContext("/api/auth/register", exchange -> handleApi(exchange, this::handleRoleRegister));
        server.createContext("/api/auth/me", exchange -> handleApi(exchange, this::handleAuthMe));
        server.createContext("/api/auth/logout", exchange -> handleApi(exchange, this::handleAdminLogout));
        server.createContext("/api/donor/me/status", exchange -> handleApi(exchange, this::handleMyDonorStatus));
        server.createContext("/api/donor/me", exchange -> handleApi(exchange, this::handleMyDonorPortal));
        server.createContext("/api/requester/my-requests", exchange -> handleApi(exchange, this::handleRequesterMyRequests));
        server.createContext("/api/hospital/dashboard", exchange -> handleApi(exchange, this::handleHospitalDashboard));
        server.createContext("/api/hospital/requests/assign", exchange -> handleApi(exchange, this::handleHospitalAssignDonor));
        server.createContext("/api/hospital/requests/status", exchange -> handleApi(exchange, this::handleHospitalUpdateRequestStatus));
        server.createContext("/api/hospital/donors/verify", exchange -> handleApi(exchange, this::handleHospitalVerifyDonor));
        server.createContext("/api/donors/lookup", exchange -> handleApi(exchange, this::handleDonorLookup));
        server.createContext("/api/donors/status", exchange -> handleApi(exchange, this::handleDonorStatusUpdate));
        server.createContext("/api/donors", exchange -> handleApi(exchange, this::handleDonors));
        server.createContext("/api/requests/track", exchange -> handleApi(exchange, this::handleTrackRequest));
        server.createContext("/api/requests", exchange -> handleApi(exchange, this::handleRequests));
        server.createContext("/api/admin/login", exchange -> handleApi(exchange, this::handleAdminLogin));
        server.createContext("/api/admin/logout", exchange -> handleApi(exchange, this::handleAdminLogout));
        server.createContext("/api/admin/dashboard", exchange -> handleApi(exchange, this::handleAdminDashboard));
        server.createContext("/api/admin/donors/verify", exchange -> handleApi(exchange, this::handleAdminVerifyDonor));
        server.createContext("/api/admin/donors", exchange -> handleApi(exchange, this::handleAdminDeleteDonor));
        server.createContext("/api/admin/requests/assign", exchange -> handleApi(exchange, this::handleAdminAssignDonor));
        server.createContext("/api/admin/requests/status", exchange -> handleApi(exchange, this::handleAdminUpdateRequestStatus));
        server.createContext("/", this::handleStaticAsset);

        server.start();
    }

    public int getPort() {
        return server != null ? server.getAddress().getPort() : port;
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    @FunctionalInterface
    private interface ApiHandler {
        void handle(HttpExchange exchange) throws IOException;
    }

    private void handleApi(HttpExchange exchange, ApiHandler handler) throws IOException {
        addCorsHeaders(exchange.getResponseHeaders());
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }
        try {
            handler.handle(exchange);
        } catch (BdmsException ex) {
            sendJson(exchange, ex.getHttpStatus(), Map.of("error", ex.getMessage()));
        } catch (Exception ex) {
            sendJson(exchange, 500, Map.of("error", "Internal server error: " + ex.getMessage()));
        }
    }

    private void handleHealth(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "GET");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("status", "UP");
        payload.put("application", "Blood Donation Management System");
        payload.put("institution", "The National Institute of Engineering (NIE), Mysuru");
        payload.put("javaVersion", System.getProperty("java.version"));
        sendJson(exchange, 200, payload);
    }

    private void handleDonors(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase();
        if ("GET".equals(method)) {
            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getRawQuery());
            String bgRaw = params.get("bloodGroup");
            BloodGroup bg = (bgRaw == null || bgRaw.isBlank() || "ALL".equalsIgnoreCase(bgRaw))
                    ? null
                    : BloodGroup.fromString(bgRaw);
            String location = params.getOrDefault("location", "");
            boolean includeCompatible = Boolean.parseBoolean(params.getOrDefault("compatible", "true"));
            boolean readyOnly = Boolean.parseBoolean(params.getOrDefault("readyOnly", "false"));

            List<Donor> matches = service.searchDonors(bg, location, includeCompatible, false);
            LocalDate today = LocalDate.now();
            boolean maskPhone = authService.getSession(extractBearerToken(exchange))
                    .map(s -> s.role() == UserRole.DONOR)
                    .orElse(true);
            List<Map<String, Object>> dtoList = matches.stream()
                    .filter(d -> !readyOnly || d.isReadyToDonate(today))
                    .map(d -> donorToMap(d, bg, maskPhone))
                    .toList();

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("count", dtoList.size());
            response.put("hiddenByReadiness", matches.size() - dtoList.size());
            response.put("compatibleGroups", bg == null
                    ? List.of()
                    : BloodGroup.compatibleDonorGroupsFor(bg).stream().map(BloodGroup::getLabel).toList());
            response.put("donors", dtoList);
            sendJson(exchange, 200, response);
        } else if ("POST".equals(method)) {
            Map<String, Object> body = readJsonBody(exchange);
            BloodGroup bloodGroup = BloodGroup.fromString(JsonUtil.getString(body, "bloodGroup"));
            int age = JsonUtil.getInt(body, "age", 0);
            LocalDate lastDonation = ValidationUtil.parseOptionalDate(
                    JsonUtil.getString(body, "lastDonationDate"),
                    "Last donation date"
            );

            Donor created = service.registerDonor(
                    JsonUtil.getString(body, "fullName"),
                    JsonUtil.getString(body, "phoneNumber"),
                    JsonUtil.getString(body, "email"),
                    JsonUtil.getString(body, "city"),
                    JsonUtil.getString(body, "locality"),
                    bloodGroup,
                    age,
                    lastDonation
            );
            sendJson(exchange, 201, Map.of(
                    "message", "Donor registered successfully.",
                    "donor", donorToMap(created, null)
            ));
        } else {
            sendJson(exchange, 405, Map.of("error", "Method not allowed"));
        }
    }

    private void handleDonorLookup(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "GET");
        Map<String, String> params = parseQueryParams(exchange.getRequestURI().getRawQuery());
        Donor donor = service.findDonorByIdOrPhone(params.get("query"));
        sendJson(exchange, 200, Map.of("donor", donorToMap(donor, null)));
    }

    private void handleDonorStatusUpdate(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase();
        if (!"POST".equals(method) && !"PATCH".equals(method)) {
            sendJson(exchange, 405, Map.of("error", "Method not allowed"));
            return;
        }
        Map<String, Object> body = readJsonBody(exchange);
        String identifier = JsonUtil.getString(body, "identifier");
        String statusRaw = JsonUtil.getString(body, "status");
        DonorStatus newStatus = (statusRaw == null || statusRaw.isBlank()) ? null : DonorStatus.fromString(statusRaw);
        LocalDate lastDonation = ValidationUtil.parseOptionalDate(
                JsonUtil.getString(body, "lastDonationDate"),
                "Last donation date"
        );

        Donor updated = service.updateDonorStatusAndProfile(
                identifier,
                newStatus,
                JsonUtil.getString(body, "city"),
                JsonUtil.getString(body, "locality"),
                lastDonation
        );
        sendJson(exchange, 200, Map.of(
                "message", "Donor profile and availability status updated.",
                "donor", donorToMap(updated, null)
        ));
    }

    private void handleRequests(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "POST");
        Map<String, Object> body = readJsonBody(exchange);
        BloodGroup requiredGroup = BloodGroup.fromString(JsonUtil.getString(body, "requiredBloodGroup"));
        int units = JsonUtil.getInt(body, "unitsRequired", 1);
        UrgencyLevel urgency = UrgencyLevel.fromString(JsonUtil.getString(body, "urgency"));

        BloodRequest created = service.submitBloodRequest(
                JsonUtil.getString(body, "patientName"),
                requiredGroup,
                units,
                JsonUtil.getString(body, "hospitalName"),
                JsonUtil.getString(body, "city"),
                JsonUtil.getString(body, "locality"),
                JsonUtil.getString(body, "contactPhone"),
                JsonUtil.getString(body, "requesterName"),
                urgency,
                JsonUtil.getString(body, "notes"),
                JsonUtil.getOptionalDouble(body, "latitude"),
                JsonUtil.getOptionalDouble(body, "longitude")
        );

        List<Map<String, Object>> suggestedDonors = service.searchDonors(
                requiredGroup, created.getCity(), true, true
        ).stream().limit(5).map(d -> donorToMap(d, requiredGroup)).toList();

        sendJson(exchange, 201, Map.of(
                "message", "Blood request submitted. Save your tracking code: " + created.getTrackingCode(),
                "request", requestToMap(created),
                "suggestedDonors", suggestedDonors
        ));
    }

    private void handleTrackRequest(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "GET");
        Map<String, String> params = parseQueryParams(exchange.getRequestURI().getRawQuery());
        String code = params.get("code");
        String phone = params.get("phone");

        if (code != null && !code.isBlank()) {
            BloodRequest req = service.trackByCode(code);
            List<Map<String, Object>> compatibleDonors = findCompatibleDonorMaps(req);
            Map<String, Object> reqMap = requestToMap(req);
            reqMap.put("nearbyDonors", compatibleDonors);
            sendJson(exchange, 200, Map.of(
                    "requests", List.of(reqMap),
                    "suggestedDonors", compatibleDonors
            ));
        } else if (phone != null && !phone.isBlank()) {
            List<Map<String, Object>> results = service.trackByPhone(phone).stream()
                    .map(req -> {
                        Map<String, Object> reqMap = requestToMap(req);
                        reqMap.put("nearbyDonors", findCompatibleDonorMaps(req));
                        return reqMap;
                    })
                    .toList();
            sendJson(exchange, 200, Map.of("requests", results));
        } else {
            throw new ValidationException("Provide either 'code' (e.g. BDMS-1001) or 'phone' to track requests.");
        }
    }

    private List<Map<String, Object>> findCompatibleDonorMaps(BloodRequest req) {
        return service.searchDonors(req.getRequiredBloodGroup(), req.getCity(), true, true)
                .stream()
                .limit(5)
                .map(d -> donorToMap(d, req.getRequiredBloodGroup()))
                .toList();
    }

    private void handleRoleLogin(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "POST");
        Map<String, Object> body = readJsonBody(exchange);
        UserRole role = UserRole.fromString(JsonUtil.getString(body, "role"));
        String identifier = JsonUtil.getString(body, "identifier");
        if (identifier == null || identifier.isBlank()) {
            identifier = JsonUtil.getString(body, "username");
        }
        String password = JsonUtil.getString(body, "password");
        AuthService.AuthSession session = authService.loginWithRole(role, identifier, password);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("token", session.token());
        response.put("session", sessionToMap(session));
        response.put("message", "Signed in as " + session.role().getDisplayName() + ".");
        if (session.role() == UserRole.DONOR && !session.linkedDonorId().isBlank()) {
            service.findDonorOptional(session.linkedDonorId())
                    .ifPresent(donor -> response.put("donor", donorToMap(donor, null)));
        }
        sendJson(exchange, 200, response);
    }

    private void handleRoleRegister(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "POST");
        Map<String, Object> body = readJsonBody(exchange);
        UserRole role = UserRole.fromString(JsonUtil.getString(body, "role"));
        String password = JsonUtil.getString(body, "password");
        String username = JsonUtil.getString(body, "username");

        if (role == UserRole.DONOR) {
            boolean claimExisting = JsonUtil.getBoolean(body, "claimExisting", false);
            if (claimExisting) {
                String existingQuery = ValidationUtil.requireNonBlank(
                        JsonUtil.getString(body, "existingDonorQuery"),
                        "Donor ID or Mobile Number"
                );
                Donor existing = service.findDonorByIdOrPhone(existingQuery);
                AuthService.AuthSession session = authService.claimDonorAccountAndLogin(existing, username, password);
                sendJson(exchange, 201, Map.of(
                        "message", "Password set for Donor " + existing.getId() + ". You are now signed in.",
                        "token", session.token(),
                        "session", sessionToMap(session),
                        "donor", donorToMap(existing, null)
                ));
                return;
            }

            String fullName = JsonUtil.getString(body, "fullName");
            String phone = JsonUtil.getString(body, "phoneNumber");
            authService.validateNewAccountInput(UserRole.DONOR, username, password, fullName, phone, "");

            BloodGroup bloodGroup = BloodGroup.fromString(JsonUtil.getString(body, "bloodGroup"));
            int age = JsonUtil.getInt(body, "age", 0);
            LocalDate lastDonation = ValidationUtil.parseOptionalDate(
                    JsonUtil.getString(body, "lastDonationDate"),
                    "Last donation date"
            );
            Donor createdDonor = service.registerDonor(
                    fullName,
                    phone,
                    JsonUtil.getString(body, "email"),
                    JsonUtil.getString(body, "city"),
                    JsonUtil.getString(body, "locality"),
                    bloodGroup,
                    age,
                    lastDonation
            );
            AuthService.AuthSession session = authService.createAccountAndLogin(
                    UserRole.DONOR,
                    username,
                    password,
                    createdDonor.getFullName(),
                    createdDonor.getPhoneNumber(),
                    createdDonor.getId(),
                    "",
                    createdDonor.getCity()
            );
            sendJson(exchange, 201, Map.of(
                    "message", "Donor account created! Your Donor ID is " + createdDonor.getId() + ".",
                    "token", session.token(),
                    "session", sessionToMap(session),
                    "donor", donorToMap(createdDonor, null)
            ));
            return;
        }

        if (role == UserRole.REQUESTER) {
            String fullName = JsonUtil.getString(body, "fullName");
            String phone = JsonUtil.getString(body, "phoneNumber");
            String city = JsonUtil.getString(body, "city");
            AuthService.AuthSession session = authService.createAccountAndLogin(
                    UserRole.REQUESTER,
                    username,
                    password,
                    fullName,
                    phone,
                    "",
                    "",
                    city
            );
            sendJson(exchange, 201, Map.of(
                    "message", "Requester account created and signed in.",
                    "token", session.token(),
                    "session", sessionToMap(session)
            ));
            return;
        }

        if (role == UserRole.HOSPITAL_STAFF) {
            String fullName = JsonUtil.getString(body, "fullName");
            String phone = JsonUtil.getString(body, "phoneNumber");
            String hospitalName = JsonUtil.getString(body, "hospitalName");
            String city = ValidationUtil.requireNonBlank(JsonUtil.getString(body, "city"), "City");
            AuthService.AuthSession session = authService.createAccountAndLogin(
                    UserRole.HOSPITAL_STAFF,
                    username,
                    password,
                    fullName,
                    phone,
                    "",
                    hospitalName,
                    city
            );
            sendJson(exchange, 201, Map.of(
                    "message", "Hospital / Blood Bank Staff account created and signed in.",
                    "token", session.token(),
                    "session", sessionToMap(session)
            ));
            return;
        }

        throw new ValidationException("Self-registration is not allowed for Administrator.");
    }

    private void handleAuthMe(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "GET");
        AuthService.AuthSession session = authService.requireRole(
                extractBearerToken(exchange),
                UserRole.DONOR, UserRole.REQUESTER, UserRole.HOSPITAL_STAFF, UserRole.ADMIN
        );
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("session", sessionToMap(session));
        if (session.role() == UserRole.DONOR && !session.linkedDonorId().isBlank()) {
            service.findDonorOptional(session.linkedDonorId())
                    .ifPresent(donor -> response.put("donor", donorToMap(donor, null)));
        }
        sendJson(exchange, 200, response);
    }

    private void handleMyDonorPortal(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "GET");
        AuthService.AuthSession session = authService.requireRole(extractBearerToken(exchange), UserRole.DONOR, UserRole.ADMIN);
        if (session.linkedDonorId().isBlank()) {
            throw new ValidationException("No donor profile linked to this account.");
        }
        Donor donor = service.findDonorByIdOrPhone(session.linkedDonorId());
        List<Map<String, Object>> matchingRequests = service.listCompatibleRequestsForDonor(donor).stream()
                .map(this::requestToMap)
                .toList();
        List<Map<String, Object>> donations = service.listDonationsForDonor(donor.getId()).stream()
                .map(this::donationToMap)
                .toList();
        sendJson(exchange, 200, Map.of(
                "donor", donorToMap(donor, null),
                "matchingRequests", matchingRequests,
                "donations", donations
        ));
    }

    private void handleMyDonorStatus(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "POST");
        AuthService.AuthSession session = authService.requireRole(extractBearerToken(exchange), UserRole.DONOR);
        if (session.linkedDonorId().isBlank()) {
            throw new ValidationException("No donor profile linked to this account.");
        }
        Map<String, Object> body = readJsonBody(exchange);
        String statusRaw = JsonUtil.getString(body, "status");
        DonorStatus newStatus = (statusRaw == null || statusRaw.isBlank()) ? null : DonorStatus.fromString(statusRaw);
        LocalDate lastDonation = ValidationUtil.parseOptionalDate(
                JsonUtil.getString(body, "lastDonationDate"),
                "Last donation date"
        );
        Donor updated = service.updateDonorStatusAndProfile(
                session.linkedDonorId(),
                newStatus,
                JsonUtil.getString(body, "city"),
                JsonUtil.getString(body, "locality"),
                lastDonation
        );
        sendJson(exchange, 200, Map.of(
                "message", "Donor profile and availability status updated.",
                "donor", donorToMap(updated, null)
        ));
    }

    private void handleRequesterMyRequests(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "GET");
        AuthService.AuthSession session = authService.requireRole(
                extractBearerToken(exchange),
                UserRole.REQUESTER, UserRole.ADMIN
        );
        List<Map<String, Object>> requests = service.listRequestsForRequester(session.phoneNumber()).stream()
                .map(req -> {
                    Map<String, Object> reqMap = requestToMap(req);
                    reqMap.put("nearbyDonors", findCompatibleDonorMaps(req));
                    return reqMap;
                })
                .toList();
        sendJson(exchange, 200, Map.of("requests", requests));
    }

    private void handleHospitalDashboard(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "GET");
        AuthService.AuthSession session = authService.requireRole(
                extractBearerToken(exchange),
                UserRole.HOSPITAL_STAFF, UserRole.ADMIN
        );
        String staffHospital = session.hospitalName().toLowerCase();
        String staffCity = session.city().toLowerCase();

        List<BloodRequest> allRequests = service.listAllRequests();
        List<Map<String, Object>> requests = allRequests.stream()
                .sorted((a, b) -> {
                    int pa = hospitalPriorityScore(a, staffHospital, staffCity);
                    int pb = hospitalPriorityScore(b, staffHospital, staffCity);
                    return Integer.compare(pb, pa);
                })
                .map(req -> {
                    Map<String, Object> m = requestToMap(req);
                    m.put("nearbyDonors", findCompatibleDonorMaps(req));
                    m.put("isMyHospital", !staffHospital.isBlank()
                            && req.getHospitalName() != null
                            && req.getHospitalName().toLowerCase().contains(staffHospital));
                    return m;
                })
                .toList();

        List<Map<String, Object>> donors = service.listAllDonors().stream()
                .map(d -> donorToMap(d, null))
                .toList();
        List<Map<String, Object>> donations = service.listDonationHistory().stream()
                .map(this::donationToMap)
                .toList();

        long activeCount = allRequests.stream().filter(r -> !r.getStatus().isTerminal()).count();
        long inTransitCount = allRequests.stream().filter(r -> r.getStatus() == RequestStatus.IN_TRANSIT).count();
        long hospitalReqCount = allRequests.stream()
                .filter(r -> !staffHospital.isBlank() && r.getHospitalName() != null
                        && r.getHospitalName().toLowerCase().contains(staffHospital))
                .count();
        long readyCityDonors = service.listAllDonors().stream()
                .filter(d -> d.isReadyToDonate(LocalDate.now()))
                .filter(d -> staffCity.isBlank() || (d.getCity() != null && d.getCity().equalsIgnoreCase(staffCity)))
                .count();

        sendJson(exchange, 200, Map.of(
                "summary", Map.of(
                        "hospitalName", session.hospitalName(),
                        "city", session.city(),
                        "hospitalRequests", hospitalReqCount,
                        "activeRequests", activeCount,
                        "inTransitRequests", inTransitCount,
                        "readyCityDonors", readyCityDonors
                ),
                "requests", requests,
                "donors", donors,
                "donations", donations
        ));
    }

    private int hospitalPriorityScore(BloodRequest req, String staffHospital, String staffCity) {
        int score = 0;
        if (!staffHospital.isBlank() && req.getHospitalName() != null
                && req.getHospitalName().toLowerCase().contains(staffHospital)) {
            score += 20;
        }
        if (!staffCity.isBlank() && req.getCity() != null
                && req.getCity().equalsIgnoreCase(staffCity)) {
            score += 10;
        }
        return score;
    }

    private void handleHospitalAssignDonor(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "POST");
        authService.requireRole(extractBearerToken(exchange), UserRole.HOSPITAL_STAFF, UserRole.ADMIN);
        Map<String, Object> body = readJsonBody(exchange);
        String requestId = ValidationUtil.requireNonBlank(JsonUtil.getString(body, "requestId"), "requestId");
        String donorId = ValidationUtil.requireNonBlank(JsonUtil.getString(body, "donorId"), "donorId");
        BloodRequest updated = service.assignDonorToRequest(requestId, donorId);
        sendJson(exchange, 200, Map.of(
                "message", "Donor matched to blood request.",
                "request", requestToMap(updated)
        ));
    }

    private void handleHospitalUpdateRequestStatus(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "POST");
        AuthService.AuthSession session = authService.requireRole(
                extractBearerToken(exchange),
                UserRole.HOSPITAL_STAFF, UserRole.ADMIN
        );
        Map<String, Object> body = readJsonBody(exchange);
        String requestId = ValidationUtil.requireNonBlank(JsonUtil.getString(body, "requestId"), "requestId");
        RequestStatus status = RequestStatus.fromString(JsonUtil.getString(body, "status"));
        String note = JsonUtil.getString(body, "note");
        if (note == null || note.isBlank()) {
            note = "Updated by Hospital Staff (" + session.hospitalName() + ")";
        }
        BloodRequest updated = service.updateRequestStatus(requestId, status, note);
        sendJson(exchange, 200, Map.of(
                "message", "Request status updated to " + updated.getStatus().getDisplayName(),
                "request", requestToMap(updated)
        ));
    }

    private void handleHospitalVerifyDonor(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "POST");
        authService.requireRole(extractBearerToken(exchange), UserRole.HOSPITAL_STAFF, UserRole.ADMIN);
        Map<String, Object> body = readJsonBody(exchange);
        String donorId = ValidationUtil.requireNonBlank(JsonUtil.getString(body, "donorId"), "donorId");
        boolean verified = JsonUtil.getBoolean(body, "verified", true);
        Donor updated = service.setDonorVerified(donorId, verified);
        sendJson(exchange, 200, Map.of(
                "message", "Donor verification updated.",
                "donor", donorToMap(updated, null)
        ));
    }

    private Map<String, Object> sessionToMap(AuthService.AuthSession session) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("userId", session.userId());
        m.put("role", session.role().name());
        m.put("roleLabel", session.role().getDisplayName());
        m.put("username", session.username());
        m.put("fullName", session.fullName());
        m.put("phoneNumber", session.phoneNumber());
        m.put("linkedDonorId", session.linkedDonorId());
        m.put("hospitalName", session.hospitalName());
        m.put("city", session.city());
        return m;
    }

    private void handleAdminLogin(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "POST");
        Map<String, Object> body = readJsonBody(exchange);
        String token = authService.login(
                JsonUtil.getString(body, "username"),
                JsonUtil.getString(body, "password")
        );
        sendJson(exchange, 200, Map.of(
                "token", token,
                "username", authService.getAdminUsername(),
                "message", "Admin login successful."
        ));
    }

    private void handleAdminLogout(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "POST");
        authService.logout(extractBearerToken(exchange));
        sendJson(exchange, 200, Map.of("message", "Logged out."));
    }

    private void handleAdminDashboard(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "GET");
        requireAdmin(exchange);

        DashboardStats stats = service.getDashboardStats();
        Map<String, Object> statsMap = new LinkedHashMap<>();
        statsMap.put("totalDonors", stats.totalDonors());
        statsMap.put("availableDonors", stats.availableDonors());
        statsMap.put("eligibleDonors", stats.eligibleDonors());
        statsMap.put("verifiedDonors", stats.verifiedDonors());
        statsMap.put("totalRequests", stats.totalRequests());
        statsMap.put("pendingRequests", stats.pendingRequests());
        statsMap.put("activeCriticalRequests", stats.activeCriticalRequests());
        statsMap.put("fulfilledRequests", stats.fulfilledRequests());
        statsMap.put("totalUnitsDonated", stats.totalUnitsDonated());
        statsMap.put("donorsByBloodGroup", stats.donorsByBloodGroup());
        statsMap.put("availableDonorsByBloodGroup", stats.availableDonorsByBloodGroup());
        statsMap.put("donorsByCity", stats.donorsByCity());
        statsMap.put("requestsByStatus", stats.requestsByStatus());

        List<Map<String, Object>> donors = service.listAllDonors().stream()
                .map(d -> donorToMap(d, null))
                .toList();
        List<Map<String, Object>> requests = service.listAllRequests().stream()
                .map(this::requestToMap)
                .toList();
        List<Map<String, Object>> donations = service.listDonationHistory().stream()
                .map(this::donationToMap)
                .toList();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("stats", statsMap);
        response.put("donors", donors);
        response.put("requests", requests);
        response.put("donations", donations);
        sendJson(exchange, 200, response);
    }

    private void handleAdminVerifyDonor(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "POST");
        requireAdmin(exchange);
        Map<String, Object> body = readJsonBody(exchange);
        String donorId = ValidationUtil.requireNonBlank(JsonUtil.getString(body, "donorId"), "donorId");
        boolean verified = JsonUtil.getBoolean(body, "verified", true);
        Donor updated = service.setDonorVerified(donorId, verified);
        sendJson(exchange, 200, Map.of(
                "message", "Donor verification updated.",
                "donor", donorToMap(updated, null)
        ));
    }

    private void handleAdminDeleteDonor(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "DELETE");
        requireAdmin(exchange);
        Map<String, String> params = parseQueryParams(exchange.getRequestURI().getRawQuery());
        String donorId = ValidationUtil.requireNonBlank(params.get("id"), "Donor id");
        boolean deleted = service.deleteDonor(donorId);
        if (!deleted) {
            sendJson(exchange, 404, Map.of("error", "Donor not found: " + donorId));
            return;
        }
        sendJson(exchange, 200, Map.of("message", "Donor removed: " + donorId));
    }

    private void handleAdminAssignDonor(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "POST");
        requireAdmin(exchange);
        Map<String, Object> body = readJsonBody(exchange);
        String requestId = ValidationUtil.requireNonBlank(JsonUtil.getString(body, "requestId"), "requestId");
        String donorId = ValidationUtil.requireNonBlank(JsonUtil.getString(body, "donorId"), "donorId");
        BloodRequest updated = service.assignDonorToRequest(requestId, donorId);
        sendJson(exchange, 200, Map.of(
                "message", "Donor matched to blood request.",
                "request", requestToMap(updated)
        ));
    }

    private void handleAdminUpdateRequestStatus(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "POST");
        requireAdmin(exchange);
        Map<String, Object> body = readJsonBody(exchange);
        String requestId = ValidationUtil.requireNonBlank(JsonUtil.getString(body, "requestId"), "requestId");
        RequestStatus status = RequestStatus.fromString(JsonUtil.getString(body, "status"));
        String note = JsonUtil.getString(body, "note");
        BloodRequest updated = service.updateRequestStatus(requestId, status, note);
        sendJson(exchange, 200, Map.of(
                "message", "Request status updated to " + updated.getStatus().getDisplayName(),
                "request", requestToMap(updated)
        ));
    }

    private void handleStaticAsset(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "text/plain", "Method Not Allowed");
            return;
        }
        String rawPath = exchange.getRequestURI().getPath();
        String relPath = ("/".equals(rawPath) || rawPath.isBlank()) ? "index.html" : rawPath.substring(1);

        // Prevent path traversal
        if (relPath.contains("..")) {
            sendText(exchange, 403, "text/plain", "Forbidden");
            return;
        }

        byte[] content = loadStaticBytes(relPath);
        if (content == null && !relPath.contains(".")) {
            content = loadStaticBytes("index.html");
            relPath = "index.html";
        }
        if (content == null) {
            sendText(exchange, 404, "text/plain", "Not Found: " + rawPath);
            return;
        }
        String contentType = detectContentType(relPath);
        exchange.getResponseHeaders().set("Content-Type", contentType + "; charset=utf-8");
        exchange.sendResponseHeaders(200, content.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(content);
        }
    }

    private byte[] loadStaticBytes(String relPath) throws IOException {
        if (staticRoot != null) {
            Path resolved = staticRoot.resolve(relPath).normalize();
            if (resolved.startsWith(staticRoot.normalize()) && Files.isRegularFile(resolved)) {
                return Files.readAllBytes(resolved);
            }
        }
        try (InputStream is = BdmsHttpServer.class.getResourceAsStream("/web/" + relPath)) {
            if (is != null) {
                return is.readAllBytes();
            }
        }
        return null;
    }

    private String detectContentType(String path) {
        if (path.endsWith(".html")) return "text/html";
        if (path.endsWith(".css")) return "text/css";
        if (path.endsWith(".js")) return "application/javascript";
        if (path.endsWith(".json")) return "application/json";
        if (path.endsWith(".svg")) return "image/svg+xml";
        return "application/octet-stream";
    }

    private void requireMethod(HttpExchange exchange, String expected) {
        if (!expected.equalsIgnoreCase(exchange.getRequestMethod())) {
            throw new BdmsException("Expected HTTP " + expected + " method.", 405);
        }
    }

    private void requireAdmin(HttpExchange exchange) {
        authService.requireValidAdmin(extractBearerToken(exchange));
    }

    private String extractBearerToken(HttpExchange exchange) {
        String header = exchange.getRequestHeaders().getFirst("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7).trim();
        }
        return null;
    }

    private Map<String, Object> readJsonBody(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        return JsonUtil.parseObject(body);
    }

    private Map<String, String> parseQueryParams(String rawQuery) {
        Map<String, String> params = new LinkedHashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) {
            return params;
        }
        for (String pair : rawQuery.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String k = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                params.put(k, v);
            } else if (!pair.isBlank()) {
                params.put(URLDecoder.decode(pair, StandardCharsets.UTF_8), "");
            }
        }
        return params;
    }

    private Map<String, Object> donorToMap(Donor d, BloodGroup requestedGroup) {
        return donorToMap(d, requestedGroup, false);
    }

    private Map<String, Object> donorToMap(Donor d, BloodGroup requestedGroup, boolean maskPhone) {
        LocalDate today = LocalDate.now();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId());
        m.put("fullName", d.getFullName());
        m.put("phoneNumber", maskPhone ? maskPhoneNumber(d.getPhoneNumber()) : d.getPhoneNumber());
        m.put("phoneMasked", maskPhone);
        m.put("email", maskPhone ? "" : d.getEmail());
        m.put("city", d.getCity());
        m.put("locality", d.getLocality());
        m.put("location", d.getFormattedLocation());
        m.put("bloodGroup", d.getBloodGroup().getLabel());
        m.put("age", d.getAge());
        m.put("status", d.getStatus().name());
        m.put("statusLabel", d.getStatus().getDisplayName());
        m.put("lastDonationDate", d.getLastDonationDate() == null ? "" : d.getLastDonationDate().toString());
        m.put("nextEligibleDate", d.getNextEligibleDate().toString());
        m.put("medicallyEligible", d.isMedicallyEligible(today));
        m.put("readyToDonate", d.isReadyToDonate(today));
        m.put("verified", d.isVerified());
        m.put("totalDonations", d.getTotalDonations());
        LocationResolver.Coordinates donorCoords = LocationResolver.resolveDonorCoordinates(d);
        m.put("latitude", donorCoords != null ? donorCoords.latitude() : null);
        m.put("longitude", donorCoords != null ? donorCoords.longitude() : null);
        if (requestedGroup != null) {
            m.put("exactMatch", d.getBloodGroup() == requestedGroup);
        }
        return m;
    }

    private Map<String, Object> requestToMap(BloodRequest r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("trackingCode", r.getTrackingCode());
        m.put("patientName", r.getPatientName());
        m.put("requiredBloodGroup", r.getRequiredBloodGroup().getLabel());
        m.put("compatibleDonorGroups", BloodGroup.compatibleDonorGroupsFor(r.getRequiredBloodGroup())
                .stream().map(BloodGroup::getLabel).toList());
        m.put("unitsRequired", r.getUnitsRequired());
        m.put("hospitalName", r.getHospitalName());
        m.put("city", r.getCity());
        m.put("locality", r.getLocality());
        Double lat = r.getLatitude();
        Double lng = r.getLongitude();
        if (lat == null || lng == null) {
            LocationResolver.Coordinates resolved =
                    LocationResolver.resolveHospitalCoordinates(r.getHospitalName(), r.getCity(), r.getLocality());
            if (resolved != null) {
                lat = resolved.latitude();
                lng = resolved.longitude();
            }
        }
        m.put("latitude", lat);
        m.put("longitude", lng);
        m.put("contactPhone", r.getContactPhone());
        m.put("requesterName", r.getRequesterName());
        m.put("urgency", r.getUrgency().name());
        m.put("urgencyLabel", r.getUrgency().getDescription());
        m.put("status", r.getStatus().name());
        m.put("statusLabel", r.getStatus().getDisplayName());
        m.put("assignedDonorId", r.getAssignedDonorId() == null ? "" : r.getAssignedDonorId());
        m.put("assignedDonorName", r.getAssignedDonorName() == null ? "" : r.getAssignedDonorName());
        service.findDonorOptional(r.getAssignedDonorId()).ifPresent(donor -> {
            m.put("assignedDonorCity", donor.getCity());
            m.put("assignedDonorLocality", donor.getLocality());
            m.put("assignedDonorLocation", donor.getFormattedLocation());
            LocationResolver.Coordinates donorCoords = LocationResolver.resolveDonorCoordinates(donor);
            if (donorCoords != null) {
                m.put("assignedDonorLatitude", donorCoords.latitude());
                m.put("assignedDonorLongitude", donorCoords.longitude());
            }
        });
        m.put("notes", r.getNotes());
        m.put("createdAt", r.getCreatedAt().withNano(0).toString());
        m.put("updatedAt", r.getUpdatedAt().withNano(0).toString());
        m.put("timeline", r.getTimeline());
        return m;
    }

    private static String maskPhoneNumber(String phone) {
        if (phone == null || phone.length() < 4) {
            return "Hidden";
        }
        return phone.substring(0, 2) + "******" + phone.substring(phone.length() - 2);
    }

    private Map<String, Object> donationToMap(DonationRecord rec) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rec.id());
        m.put("donorId", rec.donorId());
        m.put("donorName", rec.donorName());
        m.put("requestId", rec.requestId());
        m.put("trackingCode", rec.trackingCode());
        m.put("bloodGroup", rec.bloodGroup().getLabel());
        m.put("unitsDonated", rec.unitsDonated());
        m.put("hospitalName", rec.hospitalName());
        m.put("city", rec.city());
        m.put("donationDate", rec.donationDate().toString());
        return m;
    }

    private void addCorsHeaders(Headers headers) {
        headers.set("Access-Control-Allow-Origin", "*");
        headers.set("Access-Control-Allow-Methods", "GET, POST, PATCH, DELETE, OPTIONS");
        headers.set("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }

    private void sendJson(HttpExchange exchange, int status, Object payload) throws IOException {
        byte[] bytes = JsonUtil.toJson(payload).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void sendText(HttpExchange exchange, int status, String contentType, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType + "; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
