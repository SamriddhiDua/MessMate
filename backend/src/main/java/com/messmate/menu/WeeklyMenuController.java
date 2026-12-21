package com.messmate.menu;

import com.messmate.auth.repository.UserRepository;
import com.messmate.menu.MenuDtos.*;
import com.messmate.menu.service.WeeklyMenuService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/menus")
public class WeeklyMenuController {
    private final WeeklyMenuService menus;
    private final UserRepository users;
    public WeeklyMenuController(WeeklyMenuService menus, UserRepository users) { this.menus=menus; this.users=users; }
    @GetMapping public List<WeeklyMenu> published(Authentication auth, @RequestParam(defaultValue="false") boolean history, @RequestParam(required=false) LocalDate date) {
        var user=users.findByEmail(auth.getName()).orElseThrow();
        if(user.getCampus()==null) return List.of();
        return menus.published(user.getCampus().getId(),user.getHostel()==null?null:user.getHostel().getId(),date==null?LocalDate.now(ZoneId.of("Asia/Kolkata")):date,history);
    }
    @GetMapping("/admin") @PreAuthorize("hasRole('ADMIN')") public List<WeeklyMenu> all(@RequestParam UUID campusId) { return menus.all(campusId); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('ADMIN')") public WeeklyMenu create(@Valid @RequestBody MenuInput input,Authentication auth) { return menus.create(input,users.findByEmail(auth.getName()).orElseThrow().getId()); }
    @PutMapping("/{id}") @PreAuthorize("hasRole('ADMIN')") public WeeklyMenu update(@PathVariable UUID id,@Valid @RequestBody MenuInput input) { return menus.update(id,input); }
    @PostMapping("/{id}/publish") @PreAuthorize("hasRole('ADMIN')") public WeeklyMenu publish(@PathVariable UUID id) { return menus.publish(id); }
    @PostMapping("/{id}/archive") @PreAuthorize("hasRole('ADMIN')") public WeeklyMenu archive(@PathVariable UUID id) { return menus.archive(id); }
}
