package com.messmate.menu;

import com.messmate.auth.entity.User;
import com.messmate.auth.repository.UserRepository;
import com.messmate.auth.security.JwtService;
import com.messmate.campus.entity.Campus;
import com.messmate.campus.entity.Hostel;
import com.messmate.campus.repository.CampusRepository;
import com.messmate.campus.repository.HostelRepository;
import com.messmate.menu.service.MenuExtractionService;
import jakarta.servlet.http.Cookie;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:menus;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=",
    "spring.flyway.enabled=false","spring.jpa.hibernate.ddl-auto=create-drop","spring.sql.init.mode=always",
    "spring.sql.init.schema-locations=classpath:menu-test-schema.sql","app.security.revocation-cleanup.enabled=false",
    "app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="})
@AutoConfigureMockMvc
class MenuIntegrationTest {
    @TempDir static java.nio.file.Path storage;
    @DynamicPropertySource static void properties(DynamicPropertyRegistry registry) { registry.add("app.menu.storage-directory",()->storage.toString()); }
    @Autowired MockMvc mvc; @Autowired JdbcTemplate db; @Autowired JwtService jwt;
    @Autowired CampusRepository campuses; @Autowired HostelRepository hostels; @Autowired UserRepository users;
    @MockitoBean MenuExtractionService extraction;
    UUID campus; Cookie student, other, admin;

    @BeforeEach void fixtures() {
        db.update("DELETE FROM menu_extraction_entry_tags"); db.update("DELETE FROM menu_extraction_entries");
        db.update("DELETE FROM menu_extraction_results"); db.update("DELETE FROM menu_uploads");
        db.update("DELETE FROM menu_item_dietary_tags"); db.update("DELETE FROM menu_items"); db.update("DELETE FROM menu_meals"); db.update("DELETE FROM weekly_menus");
        users.deleteAll(); hostels.deleteAll(); campuses.deleteAll();
        Campus c=campuses.save(new Campus(UUID.randomUUID(),"Test campus","Test address","SIMULATED_DEMO_DATA","Test fixture")); campus=c.getId();
        Hostel h=hostels.save(new Hostel(c,"Test hostel",Hostel.Category.OTHER,"SIMULATED_DEMO_DATA","Test fixture"));
        student=user(c,h,"student@example.com"); other=user(c,h,"other@example.com"); admin=user(c,h,"admin@example.com");
        db.update("UPDATE users SET role='ADMIN' WHERE email='admin@example.com'");
    }
    Cookie user(Campus c,Hostel h,String email) {
        users.saveAndFlush(new User("Test Student",email,"unused",c,h,null,new BigDecimal("7000"),"VEGETARIAN",false,List.of(),List.of()));
        return new Cookie(JwtService.COOKIE,jwt.issue(email));
    }
    @Test void draftPublishAndArchivePreserveVersions() throws Exception {
        String body="{\"campusId\":\""+campus+"\",\"weekStart\":\"2026-12-21\",\"provenance\":\"DEMO_DATA\",\"sourceDescription\":\"Test only\",\"meals\":[{\"dayOfWeek\":1,\"mealType\":\"BREAKFAST\",\"items\":[{\"name\":\"Demo item\",\"tags\":[\"VEGETARIAN\"]}]}]}";
        mvc.perform(post("/api/v1/menus").cookie(student).contentType("application/json").content(body)).andExpect(status().isForbidden());
        var result=mvc.perform(post("/api/v1/menus").cookie(admin).contentType("application/json").content(body)).andExpect(status().isCreated()).andReturn();
        String id=com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(),"$.id");
        mvc.perform(post("/api/v1/menus/"+id+"/publish").cookie(admin)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PUBLISHED"));
        mvc.perform(put("/api/v1/menus/"+id).cookie(admin).contentType("application/json").content(body)).andExpect(status().isConflict());
        mvc.perform(get("/api/v1/menus").param("date","2026-12-22").cookie(student)).andExpect(status().isOk()).andExpect(jsonPath("$[0].meals[0].items[0].name").value("Demo item"));
        var next=mvc.perform(post("/api/v1/menus").cookie(admin).contentType("application/json").content(body)).andExpect(status().isCreated()).andExpect(jsonPath("$.version").value(2)).andReturn();
        String nextId=com.jayway.jsonpath.JsonPath.read(next.getResponse().getContentAsString(),"$.id");
        mvc.perform(post("/api/v1/menus/"+nextId+"/publish").cookie(admin)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/menus").param("history","true").cookie(student)).andExpect(status().isOk()).andExpect(jsonPath("$[1].status").value("ARCHIVED"));
    }
    @Test void uploadCanBeReviewedOnlyByOwnerAndConfirmed() throws Exception {
        when(extraction.extract(any(),anyString())).thenReturn(new MenuExtractionService.ExtractionDocument("Monday Breakfast\nDemo", "TEST",List.of()));
        var image=new ByteArrayOutputStream(); ImageIO.write(new BufferedImage(2,2,BufferedImage.TYPE_INT_RGB),"png",image);
        var file=new MockMultipartFile("files","menu.png","image/png",image.toByteArray());
        var result=mvc.perform(multipart("/api/v1/menu-uploads").file(file).cookie(student)).andExpect(status().isCreated()).andExpect(jsonPath("$[0].status").value("READY")).andReturn();
        String id=com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(),"$[0].id");
        mvc.perform(get("/api/v1/menu-uploads/"+id).cookie(other)).andExpect(status().isNotFound());
        mvc.perform(put("/api/v1/menu-uploads/"+id+"/preview").cookie(student).contentType("application/json").content("{\"entries\":[{\"dayOfWeek\":1,\"mealType\":\"BREAKFAST\",\"itemName\":\"Corrected item\",\"uncertain\":true}]}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.entries[0].itemName").value("Corrected item")).andExpect(jsonPath("$.originalText").value("Monday Breakfast\nDemo"));
        mvc.perform(post("/api/v1/menu-uploads/"+id+"/confirm").cookie(student).contentType("application/json").content("{\"entries\":[{\"dayOfWeek\":1,\"mealType\":\"BREAKFAST\",\"itemName\":\"Corrected item\",\"uncertain\":true}]}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/menu-uploads/"+id+"/confirm").cookie(student).contentType("application/json").content("{\"entries\":[{\"dayOfWeek\":1,\"mealType\":\"BREAKFAST\",\"itemName\":\"Demo item\",\"uncertain\":false,\"tags\":[]}]}")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));
    }
    @Test void invalidFileAndExtractionFailureAreReported() throws Exception {
        mvc.perform(multipart("/api/v1/menu-uploads").file(new MockMultipartFile("files","fake.pdf","application/pdf",new byte[]{1,2,3})).cookie(student)).andExpect(status().isBadRequest());
        when(extraction.extract(any(),anyString())).thenThrow(new IllegalStateException("Local OCR unavailable"));
        var image=new ByteArrayOutputStream(); ImageIO.write(new BufferedImage(2,2,BufferedImage.TYPE_INT_RGB),"png",image);
        mvc.perform(multipart("/api/v1/menu-uploads").file(new MockMultipartFile("files","menu.png","image/png",image.toByteArray())).cookie(student)).andExpect(status().isCreated()).andExpect(jsonPath("$[0].status").value("FAILED"));
    }
    @Test void acceptsMultipleFilesAndRejectsOversizedFiles() throws Exception {
        when(extraction.extract(any(),anyString())).thenReturn(new MenuExtractionService.ExtractionDocument("Demo", "TEST",List.of()));
        var image=new ByteArrayOutputStream(); ImageIO.write(new BufferedImage(2,2,BufferedImage.TYPE_INT_RGB),"png",image);
        var first=new MockMultipartFile("files","first.png","image/png",image.toByteArray());
        var second=new MockMultipartFile("files","second.png","image/png",image.toByteArray());
        mvc.perform(multipart("/api/v1/menu-uploads").file(first).file(second).cookie(student))
            .andExpect(status().isCreated()).andExpect(jsonPath("$[0].originalFilename").value("first.png")).andExpect(jsonPath("$[1].originalFilename").value("second.png"));
        var oversized=new MockMultipartFile("files","large.png","image/png",new byte[10485761]);
        mvc.perform(multipart("/api/v1/menu-uploads").file(oversized).cookie(student)).andExpect(status().isBadRequest());
    }
}
