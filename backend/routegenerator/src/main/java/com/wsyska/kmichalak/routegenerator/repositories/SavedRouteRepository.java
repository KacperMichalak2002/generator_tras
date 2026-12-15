package com.wsyska.kmichalak.routegenerator.repositories;

import com.wsyska.kmichalak.routegenerator.dto.SavedRouteSummary;
import com.wsyska.kmichalak.routegenerator.entities.SavedRoute;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SavedRouteRepository extends JpaRepository<SavedRoute, Long> {

    List<SavedRouteSummary> findAllByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<SavedRoute> findByIdAndUserId(Long id, Long userId);
}
