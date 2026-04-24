package com.bajaj.quiz.service;

import com.bajaj.quiz.model.Event;
import com.bajaj.quiz.model.LeaderboardEntry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

public class LeaderboardProcessor {

    private static final Logger LOGGER = Logger.getLogger(LeaderboardProcessor.class.getName());

    public List<Event> deduplicateEvents(List<Event> events) {
        Map<String, Event> uniqueEvents = new LinkedHashMap<>();

        for (Event event : events) {
            String uniqueKey = event.uniqueKey();
            if (uniqueEvents.containsKey(uniqueKey)) {
                LOGGER.info("Duplicate ignored: " + event);
                continue;
            }
            uniqueEvents.put(uniqueKey, event);
        }

        return new ArrayList<>(uniqueEvents.values());
    }

    public List<LeaderboardEntry> buildLeaderboard(List<Event> events) {
        Map<String, Integer> totalScores = new LinkedHashMap<>();

        for (Event event : events) {
            totalScores.merge(event.getParticipant(), event.getScore(), Integer::sum);
            LOGGER.info("Added score " + event.getScore() + " for participant " + event.getParticipant());
        }

        List<LeaderboardEntry> leaderboard = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : totalScores.entrySet()) {
            leaderboard.add(new LeaderboardEntry(entry.getKey(), entry.getValue()));
        }

        leaderboard.sort(Comparator
                .comparingInt(LeaderboardEntry::getTotalScore)
                .reversed()
                .thenComparing(LeaderboardEntry::getParticipant));

        return leaderboard;
    }
}
