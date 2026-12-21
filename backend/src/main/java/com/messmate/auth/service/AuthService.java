package com.messmate.auth.service;
import com.messmate.auth.dto.AuthDtos.*;
import com.messmate.auth.entity.User;
import com.messmate.auth.repository.UserRepository;
import com.messmate.auth.security.JwtService;
import com.messmate.campus.repository.CampusRepository;
import com.messmate.campus.repository.HostelRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class AuthService {
 private final UserRepository users;private final PasswordEncoder passwords;private final JwtService jwt;private final CampusRepository campuses;private final HostelRepository hostels;
 public AuthService(UserRepository users,PasswordEncoder passwords,JwtService jwt,CampusRepository campuses,HostelRepository hostels){this.users=users;this.passwords=passwords;this.jwt=jwt;this.campuses=campuses;this.hostels=hostels;}
 @Transactional public User register(RegisterRequest r){if(r.password().getBytes(StandardCharsets.UTF_8).length>72)throw new PasswordRejectedException();String email=normalize(r.email());if(users.existsByEmail(email))throw new DuplicateEmailException();var campus=campuses.findById(r.campusId()).orElseThrow(InvalidProfileException::new);var hostel=hostels.findByIdAndCampusIdAndActiveTrue(r.hostelId(),r.campusId()).orElseThrow(InvalidProfileException::new);return users.saveAndFlush(new User(r.fullName(),email,passwords.encode(r.password()),campus,hostel,r.roomNumber(),r.monthlyFoodBudgetInr(),r.dietaryPreference(),r.mealNotificationsEnabled(),r.foodLikes(),r.foodDislikes()));}
 public User login(LoginRequest r){if(r.password().getBytes(StandardCharsets.UTF_8).length>72)throw new InvalidCredentialsException();return users.findByEmail(normalize(r.email())).filter(u->u.getStatus()==User.Status.ACTIVE&&passwords.matches(r.password(),u.getPasswordHash())).orElseThrow(InvalidCredentialsException::new);}
 @Transactional(readOnly=true) public User current(String email){return users.findByEmail(email).filter(u->u.getStatus()==User.Status.ACTIVE).orElseThrow(InvalidCredentialsException::new);}
 @Transactional public User updateProfile(String email,ProfileUpdateRequest r){User u=current(email);var campus=campuses.findById(r.campusId()).orElseThrow(InvalidProfileException::new);var hostel=hostels.findByIdAndCampusIdAndActiveTrue(r.hostelId(),r.campusId()).orElseThrow(InvalidProfileException::new);u.updateProfile(campus,hostel,r.roomNumber(),r.monthlyFoodBudgetInr(),r.dietaryPreference(),r.mealNotificationsEnabled(),r.foodLikes(),r.foodDislikes());return users.save(u);}
 public String token(User user){return jwt.issue(user.getEmail());}
 private String normalize(String email){return email.trim().toLowerCase(Locale.ROOT);}
 public static class DuplicateEmailException extends RuntimeException{}
 public static class InvalidCredentialsException extends RuntimeException{}
 public static class PasswordRejectedException extends RuntimeException{}
 public static class InvalidProfileException extends RuntimeException{}
}
