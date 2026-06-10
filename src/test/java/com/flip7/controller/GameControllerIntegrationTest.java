package com.flip7.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flip7.dto.GameDTOs.CreateGameRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@DisplayName("GameController Integration Tests")
class GameControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;


    @Test
    @DisplayName("POST /games — creates game → 201")
    void createGameReturns201() throws Exception {
        mockMvc.perform(post("/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Alice", "Bob", "Carlos", "Diana")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.currentRound").value(1))
                .andExpect(jsonPath("$.targetScore").value(200))
                .andExpect(jsonPath("$.players", hasSize(4)))
                .andExpect(jsonPath("$.currentPlayerId").isNotEmpty())
                .andExpect(jsonPath("$.remainingCards").isNumber());
    }

    @Test
    @DisplayName("POST /games — with bots — creates game with bot players")
    void createGameWithBots() throws Exception {
        mockMvc.perform(post("/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Alice", "BOT:Bot1", "BOT:Bot2", "BOT:Bot3")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.players[0].bot").value(false))
                .andExpect(jsonPath("$.players[1].bot").value(true));
    }

    @Test
    @DisplayName("POST /games — 3 players → 400")
    void createGameTooFewPlayers() throws Exception {
        mockMvc.perform(post("/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Alice", "Bob", "Carlos")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    @DisplayName("POST /games — players have correct initial state")
    void createGameInitialPlayerState() throws Exception {
        mockMvc.perform(post("/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Alice", "Bob", "Carlos", "Diana")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.players[0].totalScore").value(0))
                .andExpect(jsonPath("$.players[0].roundScore").value(0))
                .andExpect(jsonPath("$.players[0].status").value("PLAYING"))
                .andExpect(jsonPath("$.players[0].cards").isEmpty())
                .andExpect(jsonPath("$.players[0].hasSecondChance").value(false));
    }


    @Test
    @DisplayName("GET /games — returns list of games → 200")
    void getAllGamesReturns200() throws Exception {
        createGame();
        mockMvc.perform(get("/games"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    @DisplayName("GET /games — empty list returns 200 with empty array")
    void getAllGamesEmptyList() throws Exception {
        mockMvc.perform(get("/games"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }


    @Test
    @DisplayName("GET /games/{id} — returns game → 200")
    void getGameReturns200() throws Exception {
        String id = createGame();
        mockMvc.perform(get("/games/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.players", hasSize(4)));
    }

    @Test
    @DisplayName("GET /games/{id} — non-existent → 404")
    void getGameNotFound() throws Exception {
        mockMvc.perform(get("/games/{id}", "no-such-id"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").exists());
    }


    @Test
    @DisplayName("POST /games/{id}/draw — current player draws → 200")
    void drawCardReturns200() throws Exception {
        String id = createGame();
        mockMvc.perform(post("/games/{id}/draw", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));
    }

    @Test
    @DisplayName("POST /games/{id}/draw — remaining cards decreases")
    void drawCardDecreasesRemainingCards() throws Exception {
        String id = createGame();
        MvcResult before = mockMvc.perform(get("/games/{id}", id)).andReturn();
        int remainingBefore = objectMapper.readTree(before.getResponse().getContentAsString())
                .get("remainingCards").asInt();

        mockMvc.perform(post("/games/{id}/draw", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.remainingCards").value(lessThan(remainingBefore)));
    }

    @Test
    @DisplayName("POST /games/{id}/draw — non-existent game → 404")
    void drawCardNotFound() throws Exception {
        mockMvc.perform(post("/games/{id}/draw", "bad-id"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /games/{id}/draw — response contains lastEffect field")
    void drawCardHasLastEffect() throws Exception {
        String id = createGame();
        mockMvc.perform(post("/games/{id}/draw", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastEffect").exists());
    }


    @Test
    @DisplayName("POST /games/{id}/stand — without drawing → 400")
    void standWithoutDrawing400() throws Exception {
        String id = createGame();
        // Only if first player is human and hasn't drawn
        MvcResult state = mockMvc.perform(get("/games/{id}", id)).andReturn();
        JsonNode json = objectMapper.readTree(state.getResponse().getContentAsString());
        boolean currentIsBot = json.get("players").elements().next().get("bot").asBoolean();

        if (!currentIsBot) {
            mockMvc.perform(post("/games/{id}/stand", id))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").exists());
        }
    }

    @Test
    @DisplayName("POST /games/{id}/stand — non-existent game → 404")
    void standGameNotFound() throws Exception {
        mockMvc.perform(post("/games/{id}/stand", "bad-id"))
                .andExpect(status().isNotFound());
    }


    @Test
    @DisplayName("GET /games/{id}/history — returns history → 200")
    void getHistoryReturns200() throws Exception {
        String id = createGame();
        mockMvc.perform(get("/games/{id}/history", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.rounds").isArray())
                .andExpect(jsonPath("$.roundsPlayed").isNumber())
                .andExpect(jsonPath("$.outcome").isString());
    }

    @Test
    @DisplayName("GET /games/{id}/history — non-existent game → 404")
    void getHistoryNotFound() throws Exception {
        mockMvc.perform(get("/games/{id}/history", "bad-id"))
                .andExpect(status().isNotFound());
    }


    @Test
    @DisplayName("Scenario: all human players draw at least once")
    void scenarioNormalRound() throws Exception {
        String id = createGame();

        for (int i = 0; i < 4; i++) {
            MvcResult state = mockMvc.perform(get("/games/{id}", id)).andReturn();
            String status = objectMapper.readTree(state.getResponse().getContentAsString())
                    .get("status").asText();
            if ("FINISHED".equals(status)) break;

            mockMvc.perform(post("/games/{id}/draw", id))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(get("/games/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));
    }

    @Test
    @DisplayName("Scenario: game with all bots runs to completion or remains in progress")
    void scenarioAllBots() throws Exception {
        mockMvc.perform(post("/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("BOT:A", "BOT:B", "BOT:C", "BOT:D")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").exists());
    }

    @Test
    @DisplayName("Scenario: play until all players draw, game handles it")
    void scenarioMultipleDraws() throws Exception {
        String id = createGame();

        for (int i = 0; i < 20; i++) {
            MvcResult state = mockMvc.perform(get("/games/{id}", id)).andReturn();
            String status = objectMapper.readTree(state.getResponse().getContentAsString())
                    .get("status").asText();
            if ("FINISHED".equals(status)) break;

            mockMvc.perform(post("/games/{id}/draw", id))
                    .andExpect(status().isOk());
        }
    }


    private String createGame() throws Exception {
        MvcResult result = mockMvc.perform(post("/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Alice", "Bob", "Carlos", "Diana")))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }

    private String body(String... names) throws Exception {
        CreateGameRequest req = new CreateGameRequest();
        req.setPlayerNames(List.of(names));
        return objectMapper.writeValueAsString(req);
    }
}
