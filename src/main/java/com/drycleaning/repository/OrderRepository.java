package com.drycleaning.repository;
import com.drycleaning.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Sort;
import java.util.*;
public interface OrderRepository extends JpaRepository<CleaningOrder,Long> {
    List<CleaningOrder> findByClientId(Long clientId,Sort sort);
    boolean existsByClientId(Long id);
    boolean existsByServiceId(Long id);
}
