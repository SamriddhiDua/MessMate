package com.messmate.auth;

import com.messmate.auth.repository.UserRepository;
import com.messmate.auth.repository.RevokedTokenRepository;
import com.messmate.campus.entity.Campus;
import com.messmate.campus.entity.Hostel;
import com.messmate.campus.repository.CampusRepository;
import com.messmate.campus.repository.HostelRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import com.messmate.auth.security.JwtService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={
    "spring.datasource.url=jdbc:h2:mem:auth;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa","spring.datasource.password=",
    "spring.flyway.enabled=false","spring.jpa.hibernate.ddl-auto=create-drop",
    "app.security.revocation-cleanup.enabled=false",
    "app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="})
@AutoConfigureMockMvc
class AuthIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired CampusRepository campuses;
    @Autowired HostelRepository hostels;
    @Autowired JwtService jwt;
    @Autowired RevokedTokenRepository revokedTokens;
    private static final String CAMPUS="00000000-0000-0000-0000-000000000001";
    private String hostelId;
    @BeforeEach void clear(){users.deleteAll();hostels.deleteAll();campuses.deleteAll();Campus c=campuses.save(new Campus(java.util.UUID.fromString(CAMPUS),"CGC Landran","Sector 112, Landran, Mohali, Punjab 140307, India","USER_PROVIDED_INFORMATION","User brief; not independently verified"));hostelId=hostels.save(new Hostel(c,"Test configurable hostel",Hostel.Category.BOYS,"SIMULATED_DEMO_DATA","Test fixture only")).getId().toString();}
    private String registration(String email){return registration(email,hostelId);}
    private String registration(String email,String selectedHostel){return "{\"fullName\":\"Aarav Sharma\",\"email\":\""+email+"\",\"password\":\"correct horse battery\",\"campusId\":\""+CAMPUS+"\",\"hostelId\":\""+selectedHostel+"\",\"roomNumber\":\"B-214\",\"monthlyFoodBudgetInr\":7000.00,\"dietaryPreference\":\"VEGETARIAN\",\"foodLikes\":[\"Paneer\"],\"foodDislikes\":[\"Mushroom\"],\"mealNotificationsEnabled\":true}";}
    @Test void registrationNormalizesEmailAndStoresOnlyPasswordHash() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(registration("Aarav@Example.com")))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.user.email").value("aarav@example.com")).andExpect(jsonPath("$.user.campusName").value("CGC Landran")).andExpect(jsonPath("$.user.foodPreferences.likes[0]").value("Paneer"));
        var user=users.findByEmail("aarav@example.com").orElseThrow();
        assertNotEquals("correct horse battery",user.getPasswordHash());assertTrue(user.getPasswordHash().startsWith("$2"));
    }
    @Test void duplicateEmailRejectedCaseInsensitively() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(registration("aarav@example.com"))).andExpect(status().isCreated());
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(registration("AARAV@example.com"))).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EMAIL_EXISTS"));
    }
    @Test void loginRejectsBadPasswordAndValidCookieRetrievesProfile() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(registration("aarav@example.com"))).andExpect(status().isCreated());
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"aarav@example.com\",\"password\":\"bad-password\"}")).andExpect(status().isUnauthorized());
        String token=mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"AARAV@example.com\",\"password\":\"correct horse battery\"}"))
            .andExpect(status().isOk()).andReturn().getResponse().getCookie("messmate_session").getValue();
        assertNotNull(token);mvc.perform(get("/api/v1/auth/me").cookie(new Cookie("messmate_session",token))).andExpect(status().isOk()).andExpect(jsonPath("$.user.fullName").value("Aarav Sharma"));
    }
    @Test void profileRejectsMissingAndInvalidJwt() throws Exception {
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        mvc.perform(get("/api/v1/auth/me").cookie(new Cookie("messmate_session","invalid"))).andExpect(status().isUnauthorized());
    }
    @Test void campusChoicesArePublicAndStudentCanUpdateStructuredProfile() throws Exception {
        mvc.perform(get("/api/v1/campuses")).andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("CGC Landran"));
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(registration("aarav@example.com"))).andExpect(status().isCreated());
        String token=mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"aarav@example.com\",\"password\":\"correct horse battery\"}")).andReturn().getResponse().getCookie("messmate_session").getValue();
        mvc.perform(put("/api/v1/auth/me").cookie(new Cookie("messmate_session",token)).contentType(MediaType.APPLICATION_JSON).content("{\"campusId\":\""+CAMPUS+"\",\"hostelId\":\""+hostelId+"\",\"roomNumber\":\"C-10\",\"monthlyFoodBudgetInr\":8000,\"dietaryPreference\":\"VEGAN\",\"foodLikes\":[\"Lentils\"],\"foodDislikes\":[],\"mealNotificationsEnabled\":false}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.user.roomNumber").value("C-10")).andExpect(jsonPath("$.user.dietaryPreference").value("VEGAN"));
    }
    @Test void logoutRevokesCopiedTokenAndClearsCookie() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(registration("aarav@example.com"))).andExpect(status().isCreated());
        String token=mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"aarav@example.com\",\"password\":\"correct horse battery\"}")).andReturn().getResponse().getCookie("messmate_session").getValue();
        String otherToken=mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"aarav@example.com\",\"password\":\"correct horse battery\"}")).andReturn().getResponse().getCookie("messmate_session").getValue();
        assertNotEquals(token,otherToken);
        mvc.perform(get("/api/v1/auth/me").cookie(new Cookie("messmate_session",token))).andExpect(status().isOk());
        mvc.perform(post("/api/v1/auth/logout").cookie(new Cookie("messmate_session",token))).andExpect(status().isNoContent()).andExpect(header().string("Set-Cookie",org.hamcrest.Matchers.containsString("Max-Age=0")));
        String tokenHash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        var stored=revokedTokens.findByTokenSha256(tokenHash).orElseThrow();
        assertEquals(tokenHash,stored.getTokenSha256());
        assertNotEquals(token,stored.getTokenSha256());
        assertTrue(stored.getExpiresAt().isAfter(stored.getRevokedAt()));
        mvc.perform(get("/api/v1/auth/me").cookie(new Cookie("messmate_session",token))).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/me").cookie(new Cookie("messmate_session",otherToken))).andExpect(status().isOk());
    }
    @Test void expiredJwtIsRejected() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(registration("aarav@example.com"))).andExpect(status().isCreated());
        var key=Keys.hmacShaKeyFor(Base64.getDecoder().decode("MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="));
        String expired=Jwts.builder().subject("aarav@example.com").issuedAt(Date.from(Instant.now().minusSeconds(120))).expiration(Date.from(Instant.now().minusSeconds(60))).signWith(key).compact();
        assertNull(jwt.subject(expired));
        mvc.perform(get("/api/v1/auth/me").cookie(new Cookie("messmate_session",expired))).andExpect(status().isUnauthorized());
    }
    @Test void registrationRejectsUnknownInactiveAndWrongCampusHostels() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(registration("unknown@example.com","00000000-0000-0000-0000-000000000099"))).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_PROFILE"));
        Campus other=campuses.save(new Campus(java.util.UUID.randomUUID(),"Other test campus","Test address","SIMULATED_DEMO_DATA","Test fixture only"));
        Hostel wrongCampus=hostels.save(new Hostel(other,"Other test hostel",Hostel.Category.GIRLS,"SIMULATED_DEMO_DATA","Test fixture only"));
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(registration("wrong@example.com",wrongCampus.getId().toString()))).andExpect(status().isBadRequest());
        Hostel inactive=hostels.save(new Hostel(campuses.findById(java.util.UUID.fromString(CAMPUS)).orElseThrow(),"Inactive test hostel",Hostel.Category.OTHER,"SIMULATED_DEMO_DATA","Test fixture only",false));
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(registration("inactive@example.com",inactive.getId().toString()))).andExpect(status().isBadRequest());
    }
}

