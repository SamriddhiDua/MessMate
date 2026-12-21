package com.messmate.campus.entity;
import jakarta.persistence.*;
import java.util.UUID;
@Entity @Table(name="campuses") public class Campus {
 @Id private UUID id; @Column(nullable=false,unique=true,length=180) private String name; @Column(nullable=false,length=320) private String address;
 @Column(nullable=false,length=40) private String provenance; @Column(name="source_description",nullable=false,length=500) private String sourceDescription;
 protected Campus(){} public Campus(UUID id,String name,String address,String provenance,String sourceDescription){this.id=id;this.name=name;this.address=address;this.provenance=provenance;this.sourceDescription=sourceDescription;} public UUID getId(){return id;} public String getName(){return name;} public String getAddress(){return address;} public String getProvenance(){return provenance;} public String getSourceDescription(){return sourceDescription;}
}
