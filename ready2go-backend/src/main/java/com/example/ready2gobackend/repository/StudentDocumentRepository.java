package com.example.ready2gobackend.repository;

import com.example.ready2gobackend.model.StudentDocument;
import com.example.ready2gobackend.model.enumerations.StudentDocStatus;
import com.example.ready2gobackend.model.enumerations.TicketStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentDocumentRepository extends JpaRepository<StudentDocument, Long> {

    //Profile page: all uploads of a user, newest first
    List<StudentDocument> findByUser_IdOrderBySubmittedAtDesc(Long userId);

    //Lates upload (to show current verification status)
    Optional<StudentDocument> findFirstByUser_IdOrderBySubmittedAtDesc(Long userId);

    //Stops a user from spamming a second upload while one is still waiting
    boolean existsByUser_IdAndStatus(Long userId, StudentDocStatus status);

    //Admin review queue (oldest first); loads the user in the same quary
    @EntityGraph(attributePaths = "user")
    List<StudentDocument> findByStatusOrderBySubmittedAtAsc(StudentDocStatus status);
}
