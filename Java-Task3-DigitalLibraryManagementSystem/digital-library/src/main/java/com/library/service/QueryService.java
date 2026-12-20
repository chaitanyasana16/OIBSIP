package com.library.service;

import com.library.domain.LibraryQuery;
import com.library.domain.QueryStatus;
import com.library.domain.User;
import com.library.exception.NotFoundException;
import com.library.repository.LibraryQueryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Business logic for member contact queries and admin resolution notes.
 */
@Service
public class QueryService {

    private final LibraryQueryRepository queryRepository;
    private final Clock clock;

    public QueryService(LibraryQueryRepository queryRepository, Clock clock) {
        this.queryRepository = queryRepository;
        this.clock = clock;
    }

    @Transactional
    public LibraryQuery submitQuery(User member, String subject, String message) {
        LibraryQuery query = new LibraryQuery(
                member,
                subject.trim(),
                message.trim(),
                QueryStatus.OPEN,
                Instant.now(clock)
        );
        return queryRepository.save(query);
    }

    public List<LibraryQuery> getMemberQueries(Long memberId) {
        return queryRepository.findByMemberIdOrderByCreatedAtDesc(memberId);
    }

    public List<LibraryQuery> getAllQueriesNewestFirst() {
        return queryRepository.findAllByOrderByCreatedAtDesc();
    }

    public LibraryQuery getById(Long id) {
        return queryRepository.findById(Objects.requireNonNull(id, "id must not be null"))
                .orElseThrow(() -> new NotFoundException("Query not found: " + id));
    }

    @Transactional
    public LibraryQuery resolveQuery(Long id, String adminNote) {
        LibraryQuery query = getById(id);
        query.setStatus(QueryStatus.RESOLVED);
        query.setAdminNote(adminNote == null ? "" : adminNote.trim());
        return queryRepository.save(query);
    }
}
