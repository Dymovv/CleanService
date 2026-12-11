package com.drycleaning.repository;
import com.drycleaning.entity.CleaningService;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface CleaningServiceRepository extends JpaRepository<CleaningService,Long> {
    Optional<CleaningService> findByNameIgnoreCase(String name);
}
