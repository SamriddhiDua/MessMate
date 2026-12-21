package com.messmate.prototype;

import com.messmate.prototype.PrototypeDtos.*;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.ResponseEntity;
import java.util.Map;

@RestController @RequestMapping("/api/v1")
public class PrototypeController {
    private final PrototypeService service;
    public PrototypeController(PrototypeService service) { this.service=service; }
    @GetMapping("/radar") public Radar radar(Authentication auth,@RequestParam(required=false) LocalDate date) { return service.radar(auth.getName(),date); }
    @PutMapping("/radar/meals/{id}/feedback") public void feedback(Authentication auth,@PathVariable UUID id,@RequestParam(required=false) LocalDate date,@Valid @RequestBody Feedback input) { service.feedback(auth.getName(),id,input.signal(),date); }
    @GetMapping("/catalogue/restaurants") public List<Restaurant> restaurants(Authentication auth) { return service.restaurants(auth.getName()); }
    @GetMapping("/group-orders") public List<GroupSummary> groups(Authentication auth) { return service.groups(auth.getName()); }
    @PostMapping("/group-orders") public Group create(Authentication auth,@Valid @RequestBody GroupInput input) { return service.createGroup(auth.getName(),input); }
    @PostMapping("/group-orders/join") public Group join(Authentication auth,@Valid @RequestBody JoinInput input) { return service.join(auth.getName(),input.code()); }
    @GetMapping("/group-orders/{id}") public Group group(Authentication auth,@PathVariable UUID id) { return service.group(auth.getName(),id); }
    @PutMapping("/group-orders/{id}/cart") public Group cart(Authentication auth,@PathVariable UUID id,@Valid @RequestBody CartInput input) { return service.cart(auth.getName(),id,input); }
    @PostMapping("/group-orders/{id}/checkout") public Group checkout(Authentication auth,@PathVariable UUID id) { return service.checkout(auth.getName(),id); }
    @PostMapping("/group-orders/{id}/cancel") public Group cancel(Authentication auth,@PathVariable UUID id) { return service.cancel(auth.getName(),id); }
    @GetMapping("/budgets/me") public Budget budget(Authentication auth,@RequestParam(required=false) LocalDate date) { return service.budget(auth.getName(),date); }
    @PutMapping("/budgets/me") public Budget setBudget(Authentication auth,@Valid @RequestBody BudgetInput input) { return service.setBudget(auth.getName(),input); }
    @GetMapping("/mess-wars") public Wars wars(Authentication auth) { return service.wars(auth.getName()); }
    @ExceptionHandler(ResponseStatusException.class) ResponseEntity<Map<String,String>> error(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of("message",ex.getReason()==null?"Request failed.":ex.getReason()));
    }
}
