package com.flip7.controller;

import com.flip7.dto.GameDTOs.*;
import com.flip7.model.Game;
import com.flip7.model.RoundScore;
import com.flip7.service.GameService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/games")
@RequiredArgsConstructor
public class GameController {

    private final GameService gameService;


    @PostMapping
    public ResponseEntity<GameDTO> createGame(@Valid @RequestBody CreateGameRequest request) {
        Game game = gameService.createGame(request.getPlayerNames());
        return ResponseEntity.status(HttpStatus.CREATED).body(GameDTO.from(game));
    }


    @GetMapping
    public ResponseEntity<List<GameSummaryDTO>> getAllGames() {
        List<GameSummaryDTO> summaries = gameService.getAllGames()
                .stream()
                .map(GameSummaryDTO::from)
                .toList();
        return ResponseEntity.ok(summaries);
    }

    @GetMapping("/{gameId}")
    public ResponseEntity<GameDTO> getGame(@PathVariable String gameId) {
        return ResponseEntity.ok(GameDTO.from(gameService.getGame(gameId)));
    }


    @PostMapping("/{gameId}/draw")
    public ResponseEntity<GameDTO> drawCard(@PathVariable String gameId) {
        return ResponseEntity.ok(GameDTO.from(gameService.drawCard(gameId)));
    }


    @PostMapping("/{gameId}/stand")
    public ResponseEntity<GameDTO> stand(@PathVariable String gameId) {
        return ResponseEntity.ok(GameDTO.from(gameService.stand(gameId)));
    }

    @GetMapping("/{gameId}/history")
    public ResponseEntity<GameHistoryDTO> getHistory(@PathVariable String gameId) {
        Game game = gameService.getGame(gameId);
        List<RoundScore> scores = gameService.getHistory(gameId);
        return ResponseEntity.ok(GameHistoryDTO.from(game, scores));
    }


    @PostMapping("/{gameId}/auto")
    public ResponseEntity<GameDTO> autoPlay(@PathVariable String gameId) {
        return ResponseEntity.ok(GameDTO.from(gameService.getGame(gameId)));
    }
}
