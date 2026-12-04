package com.kuet.rideease;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kuet.rideease.dto.*;
import com.kuet.rideease.entity.*;
import com.kuet.rideease.repository.RoleRepository;
import com.kuet.rideease.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RideEaseIntegrationIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User adminUser;
    private User passengerUser;

    @BeforeEach
    void setUpUsers() {
        Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN).orElseThrow();
        Role passengerRole = roleRepository.findByName(RoleName.ROLE_PASSENGER).orElseThrow();

        adminUser = userRepository.save(User.builder()
                .name("Test Admin")
                .email("admin.it@rideease.com")
                .phone("01710000001")
                .passwordHash(passwordEncoder.encode("Admin@123"))
                .preferredPayment(PaymentMethod.CASH)
                .active(true)
                .createdAt(LocalDateTime.now())
                .roles(new HashSet<>(Set.of(adminRole)))
                .build());

        passengerUser = userRepository.save(User.builder()
                .name("Test Passenger")
                .email("passenger.it@rideease.com")
                .phone("01710000002")
                .passwordHash(passwordEncoder.encode("Passenger@123"))
                .preferredPayment(PaymentMethod.CASH)
                .active(true)
                .createdAt(LocalDateTime.now())
                .roles(new HashSet<>(Set.of(passengerRole)))
                .build());
    }

    @Test
    void registerPassengerAndLoginRedirectsToPassengerHome() throws Exception {
        PassengerRegistrationRequest reg = PassengerRegistrationRequest.builder()
                .name("Nadia Islam")
                .email("nadia@rideease.com")
                .phone("01712345678")
                .password("Secret123")
                .build();

        mockMvc.perform(post("/api/passengers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.email").value("nadia@rideease.com"));

        mockMvc.perform(formLogin("/login")
                        .user("email", "nadia@rideease.com")
                        .password("password", "Secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/passenger/home"));
    }

    @Test
    void pausedAccountCannotLoginAndRedirectsWithPausedFlag() throws Exception {
        passengerUser.setActive(false);
        userRepository.save(passengerUser);

        mockMvc.perform(formLogin("/login")
                        .user("email", passengerUser.getEmail())
                        .password("password", "Passenger@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?paused=true"));
    }

    @Test
    void passengerCannotOpenAdminDashboard() throws Exception {
        mockMvc.perform(get("/admin/dashboard")
                        .with(user(passengerUser.getEmail()).roles("PASSENGER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void driverCannotOpenPassengerPagesAndUnapprovedDriverRedirectedToPending() throws Exception {
        DriverRegistrationRequest driverReq = DriverRegistrationRequest.builder()
                .name("Pending Driver")
                .email("pending.driver@rideease.com")
                .phone("01755554444")
                .password("Driver@123")
                .licenseNumber("KHL-998877")
                .nationalId("199500112233")
                .vehicleModel("Honda CB Hornet")
                .plateNumber("KHL-HA-12-9988")
                .seatCount(1)
                .vehicleType(VehicleType.BIKE)
                .build();

        mockMvc.perform(post("/api/drivers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(driverReq)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/passenger/home")
                        .with(user("pending.driver@rideease.com").roles("DRIVER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/driver/home")
                        .with(user("pending.driver@rideease.com").roles("DRIVER")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/driver/pending"));
    }

    @Test
    void unauthenticatedRequestsRedirectForPagesAndReturn401ForApi() throws Exception {
        mockMvc.perform(get("/passenger/home"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(get("/api/rides"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/rides"));
    }

    @Test
    void createRideReturns201AndLocationHeader() throws Exception {
        RideDto.CreateRequest createReq = RideDto.CreateRequest.builder()
                .pickupPlaceId(1L)
                .dropoffPlaceId(6L)
                .vehicleType(VehicleType.CAR)
                .build();

        MvcResult result = mockMvc.perform(post("/api/rides")
                        .with(user(passengerUser.getEmail()).roles("PASSENGER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();

        assertThat(result.getResponse().getHeader("Location")).startsWith("/api/rides/");
    }

    @Test
    void adminApprovesDriverAndDriverAcceptsRide() throws Exception {
        Long driverProfileId = registerSampleDriver("approved.driver@rideease.com", "DL-APP-1", "NID-APP-1", "PLT-APP-1");

        DriverDto.ApprovalRequest approveReq = DriverDto.ApprovalRequest.builder()
                .status(ApprovalStatus.APPROVED)
                .build();

        mockMvc.perform(patch("/api/drivers/" + driverProfileId + "/approval")
                        .with(user(adminUser.getEmail()).roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(approveReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvalStatus").value("APPROVED"));

        Long rideId = createSampleRide();

        RideDto.StatusUpdateRequest acceptReq = RideDto.StatusUpdateRequest.builder()
                .status(RideStatus.ACCEPTED)
                .build();

        mockMvc.perform(patch("/api/rides/" + rideId + "/status")
                        .with(user("approved.driver@rideease.com").roles("DRIVER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(acceptReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));
    }

    @Test
    void invalidRideTransitionReturns409Conflict() throws Exception {
        Long driverProfileId = registerSampleDriver("driver.conflict@rideease.com", "DL-CNF-1", "NID-CNF-1", "PLT-CNF-1");
        mockMvc.perform(patch("/api/drivers/" + driverProfileId + "/approval")
                        .with(user(adminUser.getEmail()).roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isOk());

        Long rideId = createSampleRide();

        // Trying to mark PENDING directly as COMPLETED -> 409 Conflict
        mockMvc.perform(patch("/api/rides/" + rideId + "/status")
                        .with(user("driver.conflict@rideease.com").roles("DRIVER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void missingResourceReturns404JsonErrorBody() throws Exception {
        mockMvc.perform(get("/api/places/999999")
                        .with(user(passengerUser.getEmail()).roles("PASSENGER")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value("/api/places/999999"));
    }

    @Test
    void validationErrorReturns400AndIdenticalStopsReturn422() throws Exception {
        PassengerRegistrationRequest invalid = PassengerRegistrationRequest.builder()
                .name("")
                .email("not-an-email")
                .phone("12")
                .password("123")
                .build();

        mockMvc.perform(post("/api/passengers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        FareEstimateDto.Request sameStops = FareEstimateDto.Request.builder()
                .pickupPlaceId(1L)
                .dropoffPlaceId(1L)
                .vehicleType(VehicleType.BIKE)
                .build();

        mockMvc.perform(post("/api/fare-estimates")
                        .with(user(passengerUser.getEmail()).roles("PASSENGER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sameStops)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void csrfRequiredOnPostWithoutTokenReturns403() throws Exception {
        RideDto.CreateRequest createReq = RideDto.CreateRequest.builder()
                .pickupPlaceId(1L)
                .dropoffPlaceId(3L)
                .vehicleType(VehicleType.BIKE)
                .build();

        mockMvc.perform(post("/api/rides")
                        .with(user(passengerUser.getEmail()).roles("PASSENGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isForbidden());
    }

    @Test
    void fullRideFlowWithPaymentRatingComplaintAndAdminStatistics() throws Exception {
        Long driverProfileId = registerSampleDriver("full.driver@rideease.com", "DL-FULL-1", "NID-FULL-1", "PLT-FULL-1");

        mockMvc.perform(patch("/api/drivers/" + driverProfileId + "/approval")
                        .with(user(adminUser.getEmail()).roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isOk());

        Long rideId = createSampleRide();

        // Accept -> Start -> Complete
        for (String st : new String[]{"ACCEPTED", "IN_TRANSIT", "COMPLETED"}) {
            mockMvc.perform(patch("/api/rides/" + rideId + "/status")
                            .with(user("full.driver@rideease.com").roles("DRIVER"))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"" + st + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value(st));
        }

        // Passenger pays Cash
        mockMvc.perform(post("/api/rides/" + rideId + "/payment")
                        .with(user(passengerUser.getEmail()).roles("PASSENGER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"CASH\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PAID"));

        // Passenger rates 5 stars
        mockMvc.perform(post("/api/rides/" + rideId + "/rating")
                        .with(user(passengerUser.getEmail()).roles("PASSENGER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stars\":5,\"comment\":\"Very polite driver\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stars").value(5));

        // Passenger sends complaint & Admin resolves it
        MvcResult compRes = mockMvc.perform(post("/api/complaints")
                        .with(user(passengerUser.getEmail()).roles("PASSENGER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject\":\"Left umbrella\",\"message\":\"Left my black umbrella in the back seat\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long complaintId = objectMapper.readTree(compRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/api/complaints/" + complaintId)
                        .with(user(adminUser.getEmail()).roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"adminReply\":\"Driver found it!\",\"status\":\"RESOLVED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        // Admin checks statistics
        mockMvc.perform(get("/api/statistics")
                        .with(user(adminUser.getEmail()).roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedTrips").value(1));
    }

    @Test
    void placesAndFavoritesCrudOperationsWorkEndToEnd() throws Exception {
        PlaceDto.Request newPlace = PlaceDto.Request.builder()
                .name("Khulna University Gate")
                .area("Gollamari")
                .latitude(22.8021)
                .longitude(89.5339)
                .active(true)
                .build();

        MvcResult createdPlace = mockMvc.perform(post("/api/places")
                        .with(user(adminUser.getEmail()).roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newPlace)))
                .andExpect(status().isCreated())
                .andReturn();
        Long placeId = objectMapper.readTree(createdPlace.getResponse().getContentAsString()).get("id").asLong();

        // Passenger saves as favorite and removes it
        MvcResult favRes = mockMvc.perform(post("/api/users/" + passengerUser.getId() + "/favorite-locations")
                        .with(user(passengerUser.getEmail()).roles("PASSENGER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"placeId\":" + placeId + ",\"label\":\"University\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long favId = objectMapper.readTree(favRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete("/api/users/" + passengerUser.getId() + "/favorite-locations/" + favId)
                        .with(user(passengerUser.getEmail()).roles("PASSENGER"))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        // Admin updates and deletes the unused place
        newPlace.setArea("KU Campus");
        mockMvc.perform(put("/api/places/" + placeId)
                        .with(user(adminUser.getEmail()).roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newPlace)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.area").value("KU Campus"));

        mockMvc.perform(delete("/api/places/" + placeId)
                        .with(user(adminUser.getEmail()).roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    void passengerLoginRejectsWrongTypeAndSucceedsWithPassengerType() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", passengerUser.getEmail())
                        .param("password", "Passenger@123")
                        .param("loginType", "driver"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?type=driver&wrongType=driver"));

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", passengerUser.getEmail())
                        .param("password", "Passenger@123")
                        .param("loginType", "passenger"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/passenger/home"));
    }

    @Test
    void driverLoginRejectsWrongTypeAndSucceedsWithDriverType() throws Exception {
        Long driverProfileId = registerSampleDriver("type.driver@rideease.com", "DL-TYP-1", "NID-TYP-1", "PLT-TYP-1");
        mockMvc.perform(patch("/api/drivers/" + driverProfileId + "/approval")
                        .with(user(adminUser.getEmail()).roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "type.driver@rideease.com")
                        .param("password", "Driver@123")
                        .param("loginType", "passenger"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?type=passenger&wrongType=passenger"));

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "type.driver@rideease.com")
                        .param("password", "Driver@123")
                        .param("loginType", "driver"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/driver/home"));
    }

    @Test
    void adminLoginRejectsWrongTypeAndSucceedsWithAdminType() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", adminUser.getEmail())
                        .param("password", "Admin@123")
                        .param("loginType", "passenger"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?type=passenger&wrongType=passenger"));

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", adminUser.getEmail())
                        .param("password", "Admin@123")
                        .param("loginType", "admin"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));
    }

    private Long registerSampleDriver(String email, String license, String nid, String plate) throws Exception {
        DriverRegistrationRequest req = DriverRegistrationRequest.builder()
                .name("Sample Driver")
                .email(email)
                .phone("01788889999")
                .password("Driver@123")
                .licenseNumber(license)
                .nationalId(nid)
                .vehicleModel("Toyota Axio")
                .plateNumber(plate)
                .seatCount(4)
                .vehicleType(VehicleType.CAR)
                .build();

        MvcResult res = mockMvc.perform(post("/api/drivers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.get("id").asLong();
    }

    private Long createSampleRide() throws Exception {
        RideDto.CreateRequest req = RideDto.CreateRequest.builder()
                .pickupPlaceId(1L)
                .dropoffPlaceId(8L)
                .vehicleType(VehicleType.CAR)
                .build();

        MvcResult res = mockMvc.perform(post("/api/rides")
                        .with(user(passengerUser.getEmail()).roles("PASSENGER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }
}
