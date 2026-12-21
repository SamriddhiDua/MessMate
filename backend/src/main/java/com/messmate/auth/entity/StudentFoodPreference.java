package com.messmate.auth.entity;
import jakarta.persistence.*; import java.time.Instant; import java.util.UUID;
@Entity @Table(name="student_food_preferences",uniqueConstraints=@UniqueConstraint(name="uq_student_food_preference",columnNames={"user_id","preference_kind","food_name"})) public class StudentFoodPreference {
 @Id private UUID id; @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false) private User user;
 @Column(name="preference_kind",nullable=false,length=8) private String kind; @Column(name="food_name",nullable=false,length=120) private String foodName; @Column(name="created_at",nullable=false) private Instant createdAt;
 protected StudentFoodPreference(){} public StudentFoodPreference(User user,String kind,String foodName){this.id=UUID.randomUUID();this.user=user;this.kind=kind;this.foodName=foodName;this.createdAt=Instant.now();} public String getKind(){return kind;} public String getFoodName(){return foodName;}
}
