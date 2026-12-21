package com.messmate.prototype;

import com.messmate.auth.entity.User;
import com.messmate.auth.repository.UserRepository;
import com.messmate.auth.security.JwtService;
import com.messmate.campus.entity.Campus;
import com.messmate.campus.entity.Hostel;
import com.messmate.campus.repository.CampusRepository;
import com.messmate.campus.repository.HostelRepository;
import com.messmate.prototype.PrototypeDtos.*;
import com.messmate.menu.MenuDtos;
import com.messmate.menu.service.WeeklyMenuService;
import jakarta.servlet.http.Cookie;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:prototype;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=",
    "spring.flyway.enabled=false","spring.jpa.hibernate.ddl-auto=create-drop","spring.sql.init.mode=always",
    "spring.sql.init.schema-locations=classpath:menu-test-schema.sql,classpath:prototype-test-schema.sql",
    "app.security.revocation-cleanup.enabled=false","app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="})
@AutoConfigureMockMvc
@Transactional
class PrototypeJourneyTest {
    @Autowired JdbcTemplate db;
    @Autowired CampusRepository campuses;
    @Autowired HostelRepository hostels;
    @Autowired UserRepository users;
    @Autowired PrototypeService service;
    @Autowired WeeklyMenuService menus;
    @Autowired JwtService jwt;
    @Autowired EntityManager entityManager;
    @Autowired MockMvc mvc;
    UUID campus, restaurant=UUID.randomUUID(), item=UUID.randomUUID(), meal=UUID.randomUUID();
    Cookie cookie;
    @BeforeEach void setup() {
        Campus c=campuses.save(new Campus(UUID.randomUUID(),"Test campus","Test address","DEMO_DATA","Test fixture"));
        campus=c.getId();
        Hostel h=hostels.save(new Hostel(c,"Test hostel",Hostel.Category.UNKNOWN,"DEMO_DATA","Test fixture"));
        users.saveAndFlush(new User("Student One","one@example.com","unused",c,h,null,new BigDecimal("6000"),"VEGETARIAN",false,List.of(),List.of()));
        users.saveAndFlush(new User("Student Two","two@example.com","unused",c,h,null,new BigDecimal("6000"),"VEGETARIAN",false,List.of(),List.of()));
        db.update("INSERT INTO demo_restaurants VALUES (?,?,?,?)",restaurant,campus,"Test demo kitchen","DEMO_DATA");
        db.update("INSERT INTO demo_restaurant_items VALUES (?,?,?,?,?)",item,restaurant,"Demo dal",new BigDecimal("90"),"VEGAN");
        UUID menu=UUID.randomUUID();
        LocalDate week=LocalDate.now(ZoneId.of("Asia/Kolkata")).with(java.time.DayOfWeek.MONDAY);
        db.update("INSERT INTO weekly_menus(id,campus_id,week_start,version,status,provenance) VALUES (?,?,?,1,'PUBLISHED','DEMO_DATA')",menu,campus,java.sql.Date.valueOf(week));
        db.update("INSERT INTO menu_meals(id,weekly_menu_id,day_of_week,meal_type) VALUES (?,?,1,'LUNCH')",meal,menu);
        db.update("INSERT INTO menu_items(id,meal_id,name,sort_order) VALUES (?,?,?,0)",UUID.randomUUID(),meal,"Demo lunch");
        cookie=new Cookie(JwtService.COOKIE,jwt.issue("one@example.com"));
    }
    @Test void radarPersistsSignalsAndExplainsSparseData() throws Exception {
        mvc.perform(get("/api/v1/radar").cookie(cookie)).andExpect(status().isOk())
            .andExpect(jsonPath("$.meals[0].items[0]").value("Demo lunch"))
            .andExpect(jsonPath("$.meals[0].explanation").value("Insufficient data for a reliable signal."))
            .andExpect(jsonPath("$.alternatives[0].provenance").value("DEMO_DATA"));
        service.feedback("one@example.com",meal,Signal.SKIP,null);
        service.feedback("one@example.com",meal,Signal.LIKE,null);
        var signal=service.radar("one@example.com",null).meals().getFirst();
        assertEquals(1,signal.responses());assertEquals(1,signal.likes());assertEquals("LIKE",signal.ownSignal());
        service.setBudget("one@example.com",new BudgetInput(new BigDecimal("1000")));
        assertTrue(service.radar("one@example.com",null).alternatives().isEmpty());
    }
    @Test void recurringMenuAppliesAcrossWeeksAndHostelsUntilDatedReplacement() throws Exception {
        UUID author=db.queryForObject("SELECT id FROM users WHERE email='one@example.com'",UUID.class);
        var mealInput=new MenuDtos.Meal(1,MenuDtos.MealType.BREAKFAST,null,null,
            List.of(new MenuDtos.Item("Aloo Paratha",null,List.of())));
        var template=menus.create(new MenuDtos.MenuInput(campus,null,null,MenuDtos.Provenance.USER_PROVIDED_INFORMATION,
            "User-provided recurring menu",List.of(mealInput),true,"Regular menu"),author);
        menus.publish(template.id());
        LocalDate future=LocalDate.now(ZoneId.of("Asia/Kolkata")).plusWeeks(20).with(java.time.DayOfWeek.MONDAY);
        var c=campuses.findById(campus).orElseThrow();
        for(String name:List.of("Kalpana Hostel","Sukhdev Hostel","Sukhmani Hostel","Sukhsagar Hostel","Basera Hostel")) {
            var h=hostels.save(new Hostel(c,name,Hostel.Category.UNKNOWN,"SIMULATED_DEMO_DATA","Test fixture"));
            assertEquals(template.id(),menus.published(campus,h.getId(),future,false).getFirst().id());
            String email=name.split(" ")[0].toLowerCase(Locale.ROOT)+"@example.com";
            users.saveAndFlush(new User("Test student",email,"unused",c,h,null,new BigDecimal("6000"),"OTHER",false,List.of(),List.of()));
            Cookie session=new Cookie(JwtService.COOKIE,jwt.issue(email));
            mvc.perform(get("/api/v1/menus").param("date",future.toString()).cookie(session))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(template.id().toString()));
            mvc.perform(get("/api/v1/radar").param("date",future.toString()).cookie(session))
                .andExpect(status().isOk()).andExpect(jsonPath("$.recurring").value(true));
        }
        assertEquals(template.id(),menus.published(campus,null,future,false).getFirst().id());
        users.saveAndFlush(new User("Unassigned student","unassigned@example.com","unused","Unassigned",null));
        db.update("UPDATE users SET campus_id=? WHERE email='unassigned@example.com'",campus);
        entityManager.clear();
        mvc.perform(get("/api/v1/menus").param("date",future.toString()).cookie(new Cookie(JwtService.COOKIE,jwt.issue("unassigned@example.com"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(template.id().toString()));
        assertEquals("Aloo Paratha",service.radar("one@example.com",future).meals().getFirst().items().getFirst());
        UUID templateMeal=db.queryForObject("SELECT id FROM menu_meals WHERE weekly_menu_id=?",UUID.class,template.id());
        service.feedback("one@example.com",templateMeal,Signal.SKIP,future);
        service.feedback("one@example.com",templateMeal,Signal.LIKE,future.plusWeeks(1));
        assertEquals("SKIP",service.radar("one@example.com",future).meals().getFirst().ownSignal());
        assertEquals("LIKE",service.radar("one@example.com",future.plusWeeks(1)).meals().getFirst().ownSignal());
        var replacement=menus.create(new MenuDtos.MenuInput(campus,null,future,MenuDtos.Provenance.DEMO_DATA,
            "Dated replacement",List.of(mealInput),false,null),author);
        menus.publish(replacement.id());
        assertEquals(replacement.id(),menus.published(campus,null,future,false).getFirst().id());
        assertEquals(template.id(),menus.published(campus,null,future.plusWeeks(1),false).getFirst().id());
        assertEquals("PUBLISHED",menus.get(template.id()).status());
        menus.archive(template.id());
        assertTrue(menus.published(campus,null,future.plusWeeks(1),false).isEmpty());
    }
    @Test void simulatedCheckoutUpdatesBudgetAndPointsOnce() throws Exception {
        var group=service.createGroup("one@example.com",new GroupInput("Lunch",restaurant,"Hostel lobby"));
        service.join("two@example.com",group.inviteCode());
        service.cart("one@example.com",group.id(),new CartInput(item,2));
        var cart=service.cart("two@example.com",group.id(),new CartInput(item,1));
        assertEquals(0,new BigDecimal("270").compareTo(cart.totalInr()));
        service.checkout("one@example.com",group.id());
        service.checkout("one@example.com",group.id());
        var budget=service.setBudget("one@example.com",new BudgetInput(new BigDecimal("5000")));
        assertEquals(0,new BigDecimal("180").compareTo(budget.spentInr()));
        assertEquals(0,new BigDecimal("4820").compareTo(budget.remainingInr()));
        assertEquals(1,budget.transactions().size());
        assertEquals(10,service.wars("one@example.com").personalPoints());
        assertEquals(10,service.wars("two@example.com").personalPoints());
        assertEquals(20,service.wars("one@example.com").leaderboard().getFirst().points());
        mvc.perform(get("/api/v1/budgets/me").cookie(cookie)).andExpect(status().isOk()).andExpect(jsonPath("$.transactions.length()").value(1));
    }
    @Test void cancelledOrdersDoNotSpendOrAwardPoints() {
        var group=service.createGroup("one@example.com",new GroupInput("Cancelled",restaurant,"Lobby"));
        service.cart("one@example.com",group.id(),new CartInput(item,1));
        service.cancel("one@example.com",group.id());
        assertTrue(service.budget("one@example.com",null).transactions().isEmpty());
        assertEquals(0,service.wars("one@example.com").personalPoints());
    }
}
