package com.messmate.campus.repository;
import com.messmate.campus.entity.Campus; import java.util.*; import org.springframework.data.jpa.repository.JpaRepository;
public interface CampusRepository extends JpaRepository<Campus,UUID> {}
