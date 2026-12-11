package com.putoi.backend.repository;

import com.putoi.backend.models.Visit;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface VisitRepository extends JpaRepository<Visit, Long> {

    interface CountryCount {
        String getCountryCode();
        Long getTotal();
    }

    boolean existsByVisitorHash(String visitorHash);

    @Query("select v.countryCode as countryCode, count(v) as total from Visit v "
            + "group by v.countryCode order by count(v) desc")
    List<CountryCount> topCountries(Pageable pageable);
}
