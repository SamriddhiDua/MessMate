package com.messmate.auth.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import java.math.BigDecimal;
import com.messmate.campus.entity.Campus;
import com.messmate.campus.entity.Hostel;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(name = "uq_users_email", columnNames = "email"))
public class User {
    public enum Role { STUDENT, RESTAURANT_PARTNER, ADMIN }
    public enum Status { ACTIVE, DISABLED }
    @Id private UUID id;
    @Column(name="full_name", nullable=false, length=120) private String fullName;
    @Column(nullable=false, length=320) private String email;
    @Column(name="password_hash", nullable=false, length=100) private String passwordHash;
    @Column(name="hostel_name", nullable=false, length=160) private String hostelName;
    @Column(name="room_number", length=40) private String roomNumber;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="campus_id") private Campus campus;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="hostel_id") private Hostel hostel;
    @Column(name="monthly_food_budget_inr",precision=12,scale=2) private BigDecimal monthlyFoodBudgetInr;
    @Column(name="dietary_preference",length=32) private String dietaryPreference;
    @Column(name="meal_notifications_enabled",nullable=false) private boolean mealNotificationsEnabled;
    @OneToMany(mappedBy="user",cascade=CascadeType.ALL,orphanRemoval=true,fetch=FetchType.LAZY) private List<StudentFoodPreference> foodPreferences=new ArrayList<>();
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=32) private Role role;
    @Enumerated(EnumType.STRING) @Column(name="account_status", nullable=false, length=24) private Status status;
    @Column(name="created_at", nullable=false, updatable=false) private Instant createdAt;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;
    protected User() {}
    public User(String fullName,String email,String passwordHash,String hostelName,String roomNumber){this.id=UUID.randomUUID();this.fullName=fullName.trim();this.email=email;this.passwordHash=passwordHash;this.hostelName=hostelName.trim();this.roomNumber=roomNumber==null||roomNumber.isBlank()?null:roomNumber.trim();this.role=Role.STUDENT;this.status=Status.ACTIVE;}
    public User(String fullName,String email,String passwordHash,Campus campus,Hostel hostel,String roomNumber,BigDecimal budget,String dietary,boolean notifications,List<String> likes,List<String> dislikes){this(fullName,email,passwordHash,hostel.getName(),roomNumber);this.campus=campus;this.hostel=hostel;this.monthlyFoodBudgetInr=budget;this.dietaryPreference=dietary;this.mealNotificationsEnabled=notifications;if(likes!=null)likes.stream().map(String::trim).filter(s->!s.isBlank()).distinct().forEach(s->foodPreferences.add(new StudentFoodPreference(this,"LIKE",s)));if(dislikes!=null)dislikes.stream().map(String::trim).filter(s->!s.isBlank()).distinct().forEach(s->foodPreferences.add(new StudentFoodPreference(this,"DISLIKE",s)));}
    @PrePersist void created(){Instant now=Instant.now();createdAt=now;updatedAt=now;}
    @PreUpdate void updated(){updatedAt=Instant.now();}
    public UUID getId(){return id;} public String getFullName(){return fullName;} public String getEmail(){return email;} public String getPasswordHash(){return passwordHash;} public String getHostelName(){return hostelName;} public String getRoomNumber(){return roomNumber;} public Role getRole(){return role;} public Status getStatus(){return status;} public Instant getCreatedAt(){return createdAt;}
    public Campus getCampus(){return campus;} public Hostel getHostel(){return hostel;} public BigDecimal getMonthlyFoodBudgetInr(){return monthlyFoodBudgetInr;} public String getDietaryPreference(){return dietaryPreference;} public boolean isMealNotificationsEnabled(){return mealNotificationsEnabled;} public List<StudentFoodPreference> getFoodPreferences(){return List.copyOf(foodPreferences);}
    public void updateProfile(Campus campus,Hostel hostel,String room,BigDecimal budget,String dietary,boolean notifications,List<String> likes,List<String> dislikes){this.campus=campus;this.hostel=hostel;this.hostelName=hostel.getName();this.roomNumber=room==null||room.isBlank()?null:room.trim();this.monthlyFoodBudgetInr=budget;this.dietaryPreference=dietary;this.mealNotificationsEnabled=notifications;this.foodPreferences.clear();if(likes!=null)likes.stream().map(String::trim).filter(s->!s.isBlank()).distinct().forEach(s->foodPreferences.add(new StudentFoodPreference(this,"LIKE",s)));if(dislikes!=null)dislikes.stream().map(String::trim).filter(s->!s.isBlank()).distinct().forEach(s->foodPreferences.add(new StudentFoodPreference(this,"DISLIKE",s)));}
}
