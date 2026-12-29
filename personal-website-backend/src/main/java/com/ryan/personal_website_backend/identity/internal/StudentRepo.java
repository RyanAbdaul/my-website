package com.ryan.personal_website_backend.identity.internal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.sql.Timestamp;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface StudentRepo extends JpaRepository<Student, UUID> {

    @EntityGraph(attributePaths = "user")
    Optional<Student> findByUser_Email(String email);

    @EntityGraph(attributePaths = "user")
    Optional<Student> findByUser_EmailIgnoreCase(String email);

    @EntityGraph(attributePaths = "user")
    Optional<Student> findWithUserById(UUID id);

    @EntityGraph(attributePaths = "user")
    List<Student> findWithUserByIdIn(Collection<UUID> ids);

    @EntityGraph(attributePaths = "user")
    @Query("""
            SELECT s FROM Student s
            WHERE :query = ''
               OR LOWER(s.name) LIKE CONCAT('%', :query, '%')
               OR LOWER(s.user.email) LIKE CONCAT('%', :query, '%')
            ORDER BY s.createTime DESC
            """)
    Page<Student> search(@Param("query") String lowerCaseQuery, Pageable pageable);

    long countByCreateTimeAfter(Timestamp since);
}
