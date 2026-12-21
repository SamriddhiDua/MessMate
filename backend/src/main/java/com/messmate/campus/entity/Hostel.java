package com.messmate.campus.entity;
import jakarta.persistence.*;
import java.util.UUID;
@Entity @Table(name="hostels",uniqueConstraints=@UniqueConstraint(name="uq_hostel_campus_name",columnNames={"campus_id","name"})) public class Hostel {
 public enum Category { BOYS,GIRLS,COED,OTHER,UNKNOWN }
 @Id private UUID id; @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="campus_id",nullable=false) private Campus campus;
 @Column(nullable=false,length=160) private String name; @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private Category category;
 @Column(nullable=false) private boolean active; @Column(nullable=false,length=40) private String provenance; @Column(name="source_description",nullable=false,length=500) private String sourceDescription;
 protected Hostel(){} public Hostel(Campus campus,String name,Category category,String provenance,String sourceDescription){this(campus,name,category,provenance,sourceDescription,true);} public Hostel(Campus campus,String name,Category category,String provenance,String sourceDescription,boolean active){this.id=UUID.randomUUID();this.campus=campus;this.name=name;this.category=category;this.active=active;this.provenance=provenance;this.sourceDescription=sourceDescription;} public UUID getId(){return id;} public Campus getCampus(){return campus;} public String getName(){return name;} public Category getCategory(){return category;} public boolean isActive(){return active;} public String getProvenance(){return provenance;}
}
