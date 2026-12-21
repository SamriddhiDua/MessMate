package com.messmate.campus.repository;
import com.messmate.campus.entity.Hostel; import java.util.*; import org.springframework.data.jpa.repository.JpaRepository;
public interface HostelRepository extends JpaRepository<Hostel,UUID> { List<Hostel> findByCampusIdAndActiveTrueOrderByName(UUID campusId); Optional<Hostel> findByIdAndCampusIdAndActiveTrue(UUID id,UUID campusId); }
