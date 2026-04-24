package com.bajaj.quiz;

import com.bajaj.quiz.model.Event;
import com.bajaj.quiz.model.LeaderboardEntry;
import com.bajaj.quiz.model.QuizPollResponse;
import com.bajaj.quiz.model.SubmissionResponse;
import com.bajaj.quiz.service.ApiService;
import com.bajaj.quiz.service.LeaderboardProcessor;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Main {

    private static final Logger LOGGER = Logger.getLogger(Main.class.getName());
    private static final String DEFAULT_REG_NO = "RA2311008020009";
    private static final String BASE_URL = "https://devapigw.vidalhealthtpa.com/srm-quiz-task";
    private static final int TOTAL_POLLS = 10;
    private static final Duration API_DELAY = Duration.ofSeconds(5);

    public static void main(String[] args) {
        String regNo = args.length > 0 ? args[0] : DEFAULT_REG_NO;
        LOGGER.info(() -> "Starting Quiz Leaderboard System for regNo: " + regNo);

        ApiService apiService = new ApiService(BASE_URL);
        LeaderboardProcessor leaderboardProcessor = new LeaderboardProcessor();
        List<Event> allEvents = new ArrayList<>();

        try {
            for (int poll = 0; poll < TOTAL_POLLS; poll++) {
                // Fetch all events in the required poll order from 0 to 9.
                LOGGER.info("Fetching events for poll=" + poll);
                QuizPollResponse pollResponse = apiService.fetchPollResponse(regNo, poll);
                List<Event> events = pollResponse.getEvents();
                allEvents.addAll(events);
                LOGGER.info("\n" + pollResponse.toDisplayJson());
                LOGGER.info("Poll=" + poll + " returned " + events.size() + " event(s)");

                if (poll < TOTAL_POLLS - 1) {
                    LOGGER.info("Waiting " + API_DELAY.getSeconds() + " seconds before next API call");
                    Thread.sleep(API_DELAY.toMillis());
                }
            }

            LOGGER.info("Total fetched events before deduplication: " + allEvents.size());

            // Remove repeated round-participant entries before score aggregation.
            List<Event> uniqueEvents = leaderboardProcessor.deduplicateEvents(allEvents);
            LOGGER.info("Total unique events after deduplication: " + uniqueEvents.size());

            List<LeaderboardEntry> leaderboard = leaderboardProcessor.buildLeaderboard(uniqueEvents);
            printLeaderboard(leaderboard);

            LOGGER.info("Submitting leaderboard to API");
            SubmissionResponse submissionResponse = apiService.submitLeaderboard(regNo, leaderboard);
            LOGGER.info("\n" + submissionResponse.toDisplayJson());
            LOGGER.info("Leaderboard submission completed successfully");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            LOGGER.log(Level.SEVERE, "Execution interrupted while waiting between API calls", ex);
        } catch (IOException ex) {
            LOGGER.log(Level.SEVERE, "I/O error while calling quiz APIs", ex);
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Unexpected error while processing leaderboard", ex);
        }
    }

    private static void printLeaderboard(List<LeaderboardEntry> leaderboard) {
        LOGGER.info("Final leaderboard:");
        for (int index = 0; index < leaderboard.size(); index++) {
            LeaderboardEntry entry = leaderboard.get(index);
            int rank = index + 1;
            LOGGER.info(String.format("%d. %s - %d", rank, entry.getParticipant(), entry.getTotalScore()));
        }
    }
}
