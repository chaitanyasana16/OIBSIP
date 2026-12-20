package com.library.repository;

import com.library.domain.LibraryQuery;
import com.library.domain.QueryStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LibraryQueryRepository extends JpaRepository<LibraryQuery, Long> {

    long countByStatus(QueryStatus status);

    List<LibraryQuery> findAllByOrderByCreatedAtDesc();

    List<LibraryQuery> findByMemberIdOrderByCreatedAtDesc(Long memberId);
}
