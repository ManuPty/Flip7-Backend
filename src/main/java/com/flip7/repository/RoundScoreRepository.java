package com.flip7.repository;

import com.flip7.model.RoundScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoundScoreRepository extends JpaRepository<RoundScore, Long> {

    List<RoundScore> findByGameIdOrderByRoundNumberAscPlayerNameAsc(String gameId);
}
