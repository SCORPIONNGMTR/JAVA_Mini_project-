package com.nie.bdms;

import com.nie.bdms.exception.DuplicateDonorException;
import com.nie.bdms.exception.ValidationException;
import com.nie.bdms.model.BloodGroup;
import com.nie.bdms.model.BloodRequest;
import com.nie.bdms.model.DashboardStats;
import com.nie.bdms.model.Donor;
import com.nie.bdms.model.DonorStatus;
import com.nie.bdms.model.RequestStatus;
import com.nie.bdms.model.UrgencyLevel;
import com.nie.bdms.repository.FileDonationRecordRepository;
import com.nie.bdms.repository.FileDonorRepository;
import com.nie.bdms.repository.FileRequestRepository;
import com.nie.bdms.repository.FileUserAccountRepository;
import com.nie.bdms.service.AuthService;
import com.nie.bdms.service.BloodDonationService;
import com.nie.bdms.service.DonorMatchingService;
import com.nie.bdms.util.JsonUtil;
import com.nie.bdms.util.LocationResolver;
import com.nie.bdms.web.BdmsHttpServer;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Pure-Java automated test suite verifying domain models, validation rules,
 * persistence, matching, admin workflows, and the embedded HTTP REST API.
 */
public class BdmsTestSuite {
    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        testBloodCompatibilityMatrix();
        testJsonRoundTrip();
        testLocationResolverAndStatuses();
        testServiceEndToEnd();
        testHttpServerApi();
        testRoleAuthAndPortals();
        System.out.println("\nALL " + passed + " TESTS PASSED SUCCESSFULLY.");
        System.exit(0);
    }

    private static void testLocationResolverAndStatuses() {
        LocationResolver.Coordinates jss = LocationResolver.resolveHospitalCoordinates("JSS Hospital", "Mysuru", "MG Road");
        assertTrue(jss != null && jss.latitude() > 12.2 && jss.longitude() > 76.6, "Resolves JSS Hospital Mysuru");
        LocationResolver.Coordinates pune = LocationResolver.resolveHospitalCoordinates("Ruby Hall Clinic", "Pune", "");
        assertTrue(pune != null && pune.latitude() > 18.4 && pune.longitude() > 73.7, "Resolves Indian city Pune");
        LocationResolver.Coordinates unknown = LocationResolver.resolveHospitalCoordinates("District Hospital", "UnknownSmallTownXYZ", "");
        assertEquals(null, unknown, "Unknown town returns null for frontend Nominatim fallback");
        assertEquals(RequestStatus.IN_TRANSIT, RequestStatus.fromString("DISPATCHED"), "DISPATCHED maps to IN_TRANSIT");
        assertEquals(RequestStatus.IN_TRANSIT, RequestStatus.fromString("IN_TRANSIT"), "IN_TRANSIT parses cleanly");
        pass("LocationResolver & RequestStatus transitions");
    }

    private static void testBloodCompatibilityMatrix() {
        assertTrue(BloodGroup.O_NEG.canDonateTo(BloodGroup.AB_POS), "O- should donate to AB+");
        assertTrue(BloodGroup.O_NEG.canDonateTo(BloodGroup.O_NEG), "O- should donate to O-");
        assertTrue(!BloodGroup.A_POS.canDonateTo(BloodGroup.O_POS), "A+ cannot donate to O+");
        assertTrue(BloodGroup.A_NEG.canDonateTo(BloodGroup.A_POS), "A- should donate to A+");
        assertTrue(!BloodGroup.AB_POS.canDonateTo(BloodGroup.A_POS), "AB+ cannot donate to A+");
        pass("BloodGroup compatibility matrix");
    }

    private static void testJsonRoundTrip() {
        Map<String, Object> sample = Map.of(
                "name", "Avinash \"GH\"",
                "age", 21,
                "active", true,
                "groups", List.of("A+", "O-")
        );
        String json = JsonUtil.toJson(sample);
        Map<String, Object> parsed = JsonUtil.parseObject(json);
        assertEquals("Avinash \"GH\"", JsonUtil.getString(parsed, "name"), "JSON string unescape");
        assertEquals(21, JsonUtil.getInt(parsed, "age", 0), "JSON integer parse");
        assertTrue(JsonUtil.getBoolean(parsed, "active", false), "JSON boolean parse");
        pass("JsonUtil serializer & parser");
    }

    private static void testServiceEndToEnd() throws IOException {
        Path tempDir = Files.createTempDirectory("bdms-svc-test-");
        try {
            FileDonorRepository donorRepo = new FileDonorRepository(tempDir);
            FileRequestRepository reqRepo = new FileRequestRepository(tempDir);
            FileDonationRecordRepository donRepo = new FileDonationRecordRepository(tempDir);
            BloodDonationService svc = new BloodDonationService(donorRepo, reqRepo, donRepo, new DonorMatchingService());

            // 1. Register donors
            Donor d1 = svc.registerDonor("Kiran Kumar", "9876543210", "kiran@nie.ac.in",
                    "Mysuru", "Gokulam", BloodGroup.O_NEG, 23, LocalDate.now().minusDays(120));
            Donor d2 = svc.registerDonor("Sneha M", "9876543211", "sneha@nie.ac.in",
                    "Mysuru", "Vijayanagar", BloodGroup.A_POS, 22, LocalDate.now().minusDays(15));
            assertEquals(DonorStatus.AVAILABLE, d1.getStatus(), "Eligible donor should be AVAILABLE");
            assertEquals(DonorStatus.RECENTLY_DONATED, d2.getStatus(), "Recent donor should enter cooldown");

            // 2. Duplicate & cooldown enforcement
            assertThrows(DuplicateDonorException.class, () ->
                    svc.registerDonor("Duplicate", "9876543210", "", "Mysuru", "", BloodGroup.O_POS, 25, null));
            assertThrows(ValidationException.class, () ->
                    svc.updateDonorStatusAndProfile(d2.getId(), DonorStatus.AVAILABLE, null, null, null));
            LocalDate previousDonation = d1.getLastDonationDate();
            assertThrows(ValidationException.class, () ->
                    svc.updateDonorStatusAndProfile(d1.getId(), DonorStatus.AVAILABLE, null, null, LocalDate.now()));
            assertEquals(previousDonation, svc.findDonorByIdOrPhone(d1.getId()).getLastDonationDate(),
                    "Rejected update leaves the existing donation date intact");

            Donor relocated = svc.updateDonorStatusAndProfile(d1.getId(), DonorStatus.UNAVAILABLE,
                    "Mandya", "West End", null);
            String location = relocated.getFormattedLocation();
            assertEquals(0, svc.searchDonors(BloodGroup.O_NEG, location, false, true).size(),
                    "Unavailable donor is hidden by ready-only search");
            assertEquals(d1.getId(), svc.searchDonors(BloodGroup.O_NEG, location, false, false).get(0).getId(),
                    "Exact-group search finds the updated formatted location");
            assertEquals("Mandya", new FileDonorRepository(tempDir).findById(d1.getId()).orElseThrow().getCity(),
                    "Donor profile update persists to CSV");
            svc.updateDonorStatusAndProfile(d1.getId(), DonorStatus.AVAILABLE, "Mysuru", "Gokulam", null);

            // 3. Location + compatibility search
            List<Donor> matchesForApos = svc.searchDonors(BloodGroup.A_POS, "Mysuru", true, true);
            assertEquals(1, matchesForApos.size(), "O- eligible donor should match A+ in Mysuru");
            assertEquals(d1.getId(), matchesForApos.get(0).getId(), "Matched donor ID");

            // 4. Online request + tracking + fulfillment
            BloodRequest req = svc.submitBloodRequest("Raju", BloodGroup.A_POS, 2, "JSS Hospital",
                    "Mysuru", "MG Road", "9988776655", "Meena", UrgencyLevel.CRITICAL, "ICU");
            assertEquals(RequestStatus.PENDING, req.getStatus(), "Initial request status");
            assertEquals(req.getId(), svc.trackByCode(req.getTrackingCode()).getId(), "Tracking code lookup");

            svc.assignDonorToRequest(req.getTrackingCode(), d1.getId());
            BloodRequest fulfilled = svc.updateRequestStatus(req.getTrackingCode(), RequestStatus.FULFILLED, "Done");
            assertEquals(RequestStatus.FULFILLED, fulfilled.getStatus(), "Request should be fulfilled");
            svc.updateRequestStatus(req.getTrackingCode(), RequestStatus.FULFILLED, "Retry");

            Donor reloadedD1 = svc.findDonorByIdOrPhone(d1.getId());
            assertEquals(DonorStatus.RECENTLY_DONATED, reloadedD1.getStatus(), "Fulfilled donor enters cooldown");
            assertEquals(2, reloadedD1.getTotalDonations(), "Total donations incremented");

            // 5. Persistence across repository reload
            FileDonorRepository reloadedRepo = new FileDonorRepository(tempDir);
            assertEquals(2L, reloadedRepo.count(), "Persisted donor count");

            DashboardStats stats = svc.getDashboardStats();
            assertEquals(2L, stats.totalDonors(), "Dashboard total donors");
            assertEquals(1L, stats.fulfilledRequests(), "Dashboard fulfilled requests");
            assertEquals(2L, stats.totalUnitsDonated(), "Dashboard units donated");

            pass("Service registration, cooldown, matching, fulfillment & CSV persistence");
        } finally {
            deleteRecursively(tempDir);
        }
    }

    private static void testHttpServerApi() throws Exception {
        Path tempDir = Files.createTempDirectory("bdms-http-test-");
        BdmsHttpServer httpServer = null;
        try {
            FileDonorRepository donorRepo = new FileDonorRepository(tempDir);
            FileRequestRepository reqRepo = new FileRequestRepository(tempDir);
            FileDonationRecordRepository donRepo = new FileDonationRecordRepository(tempDir);
            BloodDonationService svc = new BloodDonationService(donorRepo, reqRepo, donRepo, new DonorMatchingService());
            AuthService auth = new AuthService("admin", "secret123");

            httpServer = new BdmsHttpServer(0, svc, auth, Path.of("src/main/resources/web"));
            httpServer.start();
            String baseUrl = "http://localhost:" + httpServer.getPort();

            HttpClient client = HttpClient.newHttpClient();

            HttpResponse<String> health = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/health")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, health.statusCode(), "Health endpoint 200");

            HttpResponse<String> regResp = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/donors"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString("""
                                    {
                                      "fullName": "Likith K",
                                      "phoneNumber": "8660812350",
                                      "email": "likith@nie.ac.in",
                                      "city": "Mysuru",
                                      "locality": "Saraswathipuram",
                                      "bloodGroup": "B+",
                                      "age": 20
                                    }
                                    """))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(201, regResp.statusCode(), "Donor registration 201");

            HttpResponse<String> unauthDash = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/admin/dashboard")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(401, unauthDash.statusCode(), "Admin dashboard requires auth");

            HttpResponse<String> loginResp = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/admin/login"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString("{\"username\":\"admin\",\"password\":\"secret123\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, loginResp.statusCode(), "Admin login 200");
            String token = JsonUtil.getString(JsonUtil.parseObject(loginResp.body()), "token");

            HttpResponse<String> authDash = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/admin/dashboard"))
                            .header("Authorization", "Bearer " + token)
                            .GET()
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, authDash.statusCode(), "Authorized admin dashboard 200");

            HttpResponse<String> indexHtml = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, indexHtml.statusCode(), "Serves index.html");
            assertTrue(indexHtml.body().contains("Blood Donation Management System"), "HTML title present");
            assertTrue(indexHtml.body().contains("leaflet"), "Leaflet map library linked in index.html");

            // Create a blood request and verify tracking endpoint returns coordinates & live status updates
            HttpResponse<String> createReqResp = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/requests"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString("""
                                    {
                                      "patientName": "Anita Sharma",
                                      "requiredBloodGroup": "B+",
                                      "unitsRequired": 1,
                                      "urgency": "HIGH",
                                      "hospitalName": "JSS Hospital",
                                      "city": "Mysuru",
                                      "locality": "MG Road",
                                      "contactPhone": "9876543219",
                                      "requesterName": "Rohan Sharma"
                                    }
                                    """))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(201, createReqResp.statusCode(), "Create blood request 201");
            Map<String, Object> createdPayload = JsonUtil.parseObject(createReqResp.body());
            @SuppressWarnings("unchecked")
            Map<String, Object> createdReq = (Map<String, Object>) createdPayload.get("request");
            String trackingCode = String.valueOf(createdReq.get("trackingCode"));
            assertTrue(createdReq.get("latitude") instanceof Number, "Created request returns latitude");
            assertTrue(createdReq.get("longitude") instanceof Number, "Created request returns longitude");

            // Assign donor and dispatch (IN_TRANSIT)
            String donorId = String.valueOf(((Map<?, ?>) JsonUtil.parseObject(regResp.body()).get("donor")).get("id"));
            String reqId = String.valueOf(createdReq.get("id"));
            HttpResponse<String> assignResp = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/admin/requests/assign"))
                            .header("Content-Type", "application/json")
                            .header("Authorization", "Bearer " + token)
                            .POST(HttpRequest.BodyPublishers.ofString("{\"requestId\":\"" + reqId + "\",\"donorId\":\"" + donorId + "\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, assignResp.statusCode(), "Assign donor 200");

            HttpResponse<String> dispatchResp = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/admin/requests/status"))
                            .header("Content-Type", "application/json")
                            .header("Authorization", "Bearer " + token)
                            .POST(HttpRequest.BodyPublishers.ofString("{\"requestId\":\"" + reqId + "\",\"status\":\"IN_TRANSIT\",\"note\":\"Courier dispatched\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, dispatchResp.statusCode(), "Dispatch request 200");

            HttpResponse<String> trackResp = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/requests/track?code=" + trackingCode))
                            .GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, trackResp.statusCode(), "Track request 200");
            Map<String, Object> trackPayload = JsonUtil.parseObject(trackResp.body());
            @SuppressWarnings("unchecked")
            List<Object> trackedList = (List<Object>) trackPayload.get("requests");
            @SuppressWarnings("unchecked")
            Map<String, Object> trackedReq = (Map<String, Object>) trackedList.get(0);
            assertEquals("IN_TRANSIT", trackedReq.get("status"), "Tracked request status is IN_TRANSIT");
            assertTrue(trackedReq.get("assignedDonorLatitude") instanceof Number, "Assigned donor latitude included");
            assertTrue(trackedReq.get("assignedDonorLongitude") instanceof Number, "Assigned donor longitude included");

            pass("Embedded Java HttpServer REST API & Static UI");
        } finally {
            if (httpServer != null) {
                httpServer.stop();
            }
            deleteRecursively(tempDir);
        }
    }

    private static void testRoleAuthAndPortals() throws Exception {
        Path tempDir = Files.createTempDirectory("bdms-role-test-");
        BdmsHttpServer httpServer = null;
        try {
            FileDonorRepository donorRepo = new FileDonorRepository(tempDir);
            FileRequestRepository reqRepo = new FileRequestRepository(tempDir);
            FileDonationRecordRepository donRepo = new FileDonationRecordRepository(tempDir);
            FileUserAccountRepository userRepo = new FileUserAccountRepository(tempDir);
            BloodDonationService svc = new BloodDonationService(donorRepo, reqRepo, donRepo, new DonorMatchingService());
            AuthService auth = new AuthService(userRepo, donorRepo, "admin", "secret123");

            httpServer = new BdmsHttpServer(0, svc, auth, Path.of("src/main/resources/web"));
            httpServer.start();
            String baseUrl = "http://localhost:" + httpServer.getPort();
            HttpClient client = HttpClient.newHttpClient();

            // 1. Register new Donor with password
            HttpResponse<String> donorReg = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/auth/register"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString("""
                                    {
                                      "role": "DONOR",
                                      "fullName": "Neha Shetty",
                                      "phoneNumber": "9845009911",
                                      "bloodGroup": "O+",
                                      "age": 24,
                                      "city": "Mysuru",
                                      "locality": "Vijayanagar",
                                      "password": "mypassword1"
                                    }
                                    """))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(201, donorReg.statusCode(), "Donor register + password 201");
            String donorToken = JsonUtil.getString(JsonUtil.parseObject(donorReg.body()), "token");

            // Donor token must be rejected from Admin and Hospital portals (403)
            HttpResponse<String> donorToAdmin = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/admin/dashboard"))
                            .header("Authorization", "Bearer " + donorToken)
                            .GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(403, donorToAdmin.statusCode(), "Donor cannot access admin dashboard");

            HttpResponse<String> donorMe = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/donor/me"))
                            .header("Authorization", "Bearer " + donorToken)
                            .GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, donorMe.statusCode(), "Donor accesses own portal");

            // 2. Register Requester with password & submit request
            HttpResponse<String> reqReg = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/auth/register"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString("""
                                    {
                                      "role": "REQUESTER",
                                      "fullName": "Karthik Rao",
                                      "phoneNumber": "9845112233",
                                      "city": "Mysuru",
                                      "password": "reqpass123"
                                    }
                                    """))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(201, reqReg.statusCode(), "Requester register 201");
            String reqToken = JsonUtil.getString(JsonUtil.parseObject(reqReg.body()), "token");

            HttpResponse<String> submitReq = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/requests"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString("""
                                    {
                                      "patientName": "Ravi Rao",
                                      "requiredBloodGroup": "O+",
                                      "unitsRequired": 1,
                                      "urgency": "CRITICAL",
                                      "hospitalName": "JSS Hospital",
                                      "city": "Mysuru",
                                      "contactPhone": "9845112233"
                                    }
                                    """))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(201, submitReq.statusCode(), "Submit request 201");

            HttpResponse<String> myReqs = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/requester/my-requests"))
                            .header("Authorization", "Bearer " + reqToken)
                            .GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, myReqs.statusCode(), "Requester views own requests");
            assertTrue(myReqs.body().contains("Ravi Rao"), "Requester sees submitted request");

            // 3. Register Hospital Staff with password, login again, and dispatch request
            HttpResponse<String> hospReg = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/auth/register"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString("""
                                    {
                                      "role": "HOSPITAL_STAFF",
                                      "fullName": "Dr. Suma",
                                      "phoneNumber": "9845002211",
                                      "hospitalName": "JSS Hospital",
                                      "city": "Mysuru",
                                      "username": "jss.staff",
                                      "password": "hosppass1"
                                    }
                                    """))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(201, hospReg.statusCode(), "Hospital staff register 201");

            HttpResponse<String> hospLogin = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/auth/login"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString("{\"role\":\"HOSPITAL_STAFF\",\"identifier\":\"jss.staff\",\"password\":\"hosppass1\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, hospLogin.statusCode(), "Hospital staff login 200");
            String hospToken = JsonUtil.getString(JsonUtil.parseObject(hospLogin.body()), "token");

            HttpResponse<String> hospDash = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/hospital/dashboard"))
                            .header("Authorization", "Bearer " + hospToken)
                            .GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, hospDash.statusCode(), "Hospital dashboard 200");
            assertTrue(hospDash.body().contains("JSS Hospital"), "Hospital dashboard contains hospital requests");

            // 4. Verify CSV persistence across FileUserAccountRepository reload
            FileUserAccountRepository reloadedUsers = new FileUserAccountRepository(tempDir);
            assertEquals(3L, reloadedUsers.count(), "All 3 role accounts persisted to users.csv");

            // 5. Verify optional latitude/longitude passed from hospital autocomplete persists & returns
            HttpResponse<String> geoReq = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/requests"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString("""
                                    {
                                      "patientName": "Deepak S",
                                      "requiredBloodGroup": "A+",
                                      "unitsRequired": 1,
                                      "urgency": "HIGH",
                                      "hospitalName": "McGann District Hospital (SIMS)",
                                      "city": "Shivamogga",
                                      "contactPhone": "9845112233",
                                      "latitude": 13.9324,
                                      "longitude": 75.5656
                                    }
                                    """))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(201, geoReq.statusCode(), "Request with explicit coordinates 201");
            Map<String, Object> geoReqMap = (Map<String, Object>) JsonUtil.parseObject(geoReq.body()).get("request");
            assertEquals(13.9324, ((Number) geoReqMap.get("latitude")).doubleValue(), "Explicit hospital latitude preserved");
            assertEquals(75.5656, ((Number) geoReqMap.get("longitude")).doubleValue(), "Explicit hospital longitude preserved");

            pass("Role-based Auth, Password Setup & Portal Authorization");
        } finally {
            if (httpServer != null) {
                httpServer.stop();
            }
            deleteRecursively(tempDir);
        }
    }

    private static void pass(String name) {
        passed++;
        System.out.println("[PASS] " + name);
    }

    private static void assertTrue(boolean condition, String msg) {
        if (!condition) {
            throw new AssertionError("Assertion failed: " + msg);
        }
    }

    private static void assertEquals(Object expected, Object actual, String msg) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(msg + " — expected <" + expected + "> but got <" + actual + ">");
        }
    }

    private static void assertThrows(Class<? extends Throwable> exType, Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            if (exType.isInstance(t)) {
                return;
            }
            throw new AssertionError("Expected " + exType.getSimpleName() + " but threw " + t.getClass().getSimpleName());
        }
        throw new AssertionError("Expected " + exType.getSimpleName() + " to be thrown.");
    }

    private static void deleteRecursively(Path root) throws IOException {
        if (Files.exists(root)) {
            try (var walk = Files.walk(root)) {
                walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (IOException ignored) {
                    }
                });
            }
        }
    }
}
