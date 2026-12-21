package com.messmate.auth;
import com.messmate.auth.dto.AuthDtos.*;
import com.messmate.auth.entity.User;
import com.messmate.auth.security.JwtService;
import com.messmate.auth.service.AuthService;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.messmate.auth.service.TokenRevocationService;
import org.springframework.transaction.annotation.Transactional;
@RestController @RequestMapping("/api/v1/auth")
public class AuthController {
 private final AuthService auth;private final JwtService jwt;private final TokenRevocationService revocations;private final boolean secureCookie;
 public AuthController(AuthService auth,JwtService jwt,TokenRevocationService revocations,@Value("${app.jwt.cookie-secure:false}") boolean secureCookie){this.auth=auth;this.jwt=jwt;this.revocations=revocations;this.secureCookie=secureCookie;}
 @PostMapping("/register") @Transactional public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest body){User u=auth.register(body);return ResponseEntity.status(201).header(HttpHeaders.SET_COOKIE,cookie(auth.token(u),jwt.expirySeconds()).toString()).body(new AuthResponse(response(u)));}
 @PostMapping("/login") @Transactional(readOnly=true) public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest body){User u=auth.login(body);return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE,cookie(auth.token(u),jwt.expirySeconds()).toString()).body(new AuthResponse(response(u)));}
 @GetMapping("/me") @Transactional(readOnly=true) public AuthResponse me(Authentication authentication){return new AuthResponse(response(auth.current(authentication.getName())));}
 @PutMapping("/me") @Transactional public AuthResponse update(@Valid @RequestBody ProfileUpdateRequest body,Authentication authentication){return new AuthResponse(response(auth.updateProfile(authentication.getName(),body)));}
 @PostMapping("/logout") public ResponseEntity<Void> logout(@CookieValue(name=JwtService.COOKIE,required=false) String token){if(token!=null&&jwt.subject(token)!=null)revocations.revokeIfValid(token);return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE,cookie("",0).toString()).build();}
 private ResponseCookie cookie(String value,long age){return ResponseCookie.from(JwtService.COOKIE,value).httpOnly(true).secure(secureCookie).sameSite("Strict").path("/").maxAge(Duration.ofSeconds(age)).build();}
 private UserResponse response(User u){var likes=u.getFoodPreferences().stream().filter(p->p.getKind().equals("LIKE")).map(com.messmate.auth.entity.StudentFoodPreference::getFoodName).toList();var dislikes=u.getFoodPreferences().stream().filter(p->p.getKind().equals("DISLIKE")).map(com.messmate.auth.entity.StudentFoodPreference::getFoodName).toList();var c=u.getCampus();var h=u.getHostel();return new UserResponse(u.getId().toString(),u.getFullName(),u.getEmail(),u.getHostelName(),u.getRoomNumber(),u.getRole().name(),u.getCreatedAt().toString(),c==null?null:c.getId(),c==null?null:c.getName(),c==null?null:c.getAddress(),c==null?null:c.getProvenance(),h==null?null:h.getId(),h==null?null:h.getCategory().name(),u.getMonthlyFoodBudgetInr(),u.getDietaryPreference(),new FoodPreferenceResponse(likes,dislikes),u.isMealNotificationsEnabled());}
}
