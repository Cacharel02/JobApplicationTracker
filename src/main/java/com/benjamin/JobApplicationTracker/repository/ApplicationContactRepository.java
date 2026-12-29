package com.benjamin.JobApplicationTracker.repository;

import com.benjamin.JobApplicationTracker.entity.ApplicationContact;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;

@Repository
public interface ApplicationContactRepository extends JpaRepository<ApplicationContact, Long> {

    @Query("""
            SELECT ac.contact.id FROM ApplicationContact ac
            WHERE ac.application.id = :applicationId
            """)
    Set<Long> findContactIdsByApplicationId(@Param("applicationId") Long applicationId);

    @Query("""
            SELECT ac FROM ApplicationContact ac
            JOIN FETCH ac.contact c
            JOIN FETCH c.company
            WHERE ac.application.id = :applicationId
            ORDER BY c.company.name ASC, c.name ASC
            """)
    List<ApplicationContact> findAllByApplicationId(@Param("applicationId") Long applicationId);
}
