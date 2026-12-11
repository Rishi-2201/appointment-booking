package com.example.booking.repository;

import com.example.booking.entity.Provider;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ProviderRepository extends JpaRepository<Provider, Long> {

    Optional<Provider> findByUserId(Long userId);

    /** SELECT ... FOR UPDATE: bookings for one provider are processed one at a time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Provider p where p.id = :id")
    Optional<Provider> lockById(@Param("id") Long id);

    @Query("""
            select distinct p from Provider p left join p.services s
            where (lower(p.user.name) like lower(concat('%', :q, '%'))
                   or lower(p.title) like lower(concat('%', :q, '%')))
              and (:serviceId is null or s.id = :serviceId)
            """)
    List<Provider> search(@Param("q") String q, @Param("serviceId") Long serviceId);
}
