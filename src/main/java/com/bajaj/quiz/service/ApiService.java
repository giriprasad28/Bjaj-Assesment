package com.bajaj.quiz.service;

import com.bajaj.quiz.model.Event;
import com.bajaj.quiz.model.LeaderboardEntry;
import com.bajaj.quiz.model.QuizPollResponse;
import com.bajaj.quiz.model.SubmissionRequest;
import com.bajaj.quiz.model.SubmissionResponse;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ApiService {

    private static final Logger LOGGER = Logger.getLogger(ApiService.class.getName());
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);
    private static final Pattern OBJECT_PATTERN = Pattern.compile("\\{[^{}]*}");
    private static final Pattern ROUND_ID_PATTERN = Pattern.compile("\"roundId\"\\s*:\\s*(\"([^\"]*)\"|(-?\\d+))");
    private static final Pattern PARTICIPANT_PATTERN = Pattern.compile("\"participant\"\\s*:\\s*\"([^\"]*)\"");
    private static final Pattern SCORE_PATTERN = Pattern.compile("\"score\"\\s*:\\s*(\"(-?\\d+)\"|(-?\\d+))");
    private static final Pattern SUBMITTED_TOTAL_PATTERN = Pattern.compile("\"submittedTotal\"\\s*:\\s*(-?\\d+)");
    private static final Pattern IDEMPOTENT_PATTERN = Pattern.compile("\"isIdempotent\"\\s*:\\s*(true|false)");
    private static final Pattern CORRECT_PATTERN = Pattern.compile("\"isCorrect\"\\s*:\\s*(true|false)");
    private static final Pattern MESSAGE_PATTERN = Pattern.compile("\"message\"\\s*:\\s*\"([^\"]*)\"");

    private final String baseUrl;
    private final HttpClient httpClient;

    public ApiService(String baseUrl) {
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(REQUEST_TIMEOUT)
                .build();
    }

    public QuizPollResponse fetchPollResponse(String regNo, int poll) throws IOException, InterruptedException {
        String requestUrl = String.format(
                "%s/quiz/messages?regNo=%s&poll=%d",
                baseUrl,
                urlEncode(regNo),
                poll
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(requestUrl))
                .timeout(REQUEST_TIMEOUT)
                .GET()
                .build();

        LOGGER.info("GET " + requestUrl);
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        validateSuccessResponse(response, "fetch quiz events");

        List<Event> events = parseEvents(response.body());
        return new QuizPollResponse(regNo, buildSetId(poll), poll, events);
    }

    public SubmissionResponse submitLeaderboard(String regNo, List<LeaderboardEntry> leaderboard) throws IOException, InterruptedException {
        SubmissionRequest requestBody = new SubmissionRequest(regNo, leaderboard);
        String jsonPayload = buildSubmissionJson(requestBody);
        int expectedTotal = calculateExpectedTotal(leaderboard);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/quiz/submit"))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                .build();

        LOGGER.info("POST " + baseUrl + "/quiz/submit");
        LOGGER.info("Submission payload: " + jsonPayload);

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        validateSuccessResponse(response, "submit leaderboard");
        LOGGER.info("Submission API response: " + response.body());
        return buildSubmissionResponse(response.body(), expectedTotal);
    }

    private List<Event> parseEvents(String json) throws IOException {
        List<Event> events = new ArrayList<>();
        // Keep the project dependency-free by extracting flat event objects directly from the response text.
        Matcher objectMatcher = OBJECT_PATTERN.matcher(json);

        while (objectMatcher.find()) {
            String objectJson = objectMatcher.group();
            Event event = extractEvent(objectJson);
            if (event != null) {
                events.add(event);
            }
        }

        if (events.isEmpty()) {
            throw new IOException("Unable to find event data in API response: " + json);
        }

        return events;
    }

    private void validateSuccessResponse(HttpResponse<String> response, String action) throws IOException {
        int statusCode = response.statusCode();
        if (statusCode < 200 || statusCode >= 300) {
            throw new IOException("Failed to " + action + ". HTTP " + statusCode + " - " + response.body());
        }
    }

    private String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private Event extractEvent(String objectJson) {
        String roundId = extractRoundId(objectJson);
        String participant = extractStringField(PARTICIPANT_PATTERN, objectJson, 1);
        Integer score = extractScore(objectJson);

        if (roundId == null || participant == null || score == null) {
            return null;
        }

        return new Event(roundId, participant, score);
    }

    private String extractRoundId(String objectJson) {
        Matcher matcher = ROUND_ID_PATTERN.matcher(objectJson);
        if (!matcher.find()) {
            return null;
        }

        String stringValue = matcher.group(2);
        if (stringValue != null) {
            return stringValue;
        }

        return matcher.group(3);
    }

    private Integer extractScore(String objectJson) {
        Matcher matcher = SCORE_PATTERN.matcher(objectJson);
        if (!matcher.find()) {
            return null;
        }

        String scoreValue = matcher.group(2) != null ? matcher.group(2) : matcher.group(3);
        return Integer.parseInt(scoreValue);
    }

    private String extractStringField(Pattern pattern, String objectJson, int groupIndex) {
        Matcher matcher = pattern.matcher(objectJson);
        if (!matcher.find()) {
            return null;
        }
        return matcher.group(groupIndex);
    }

    private String buildSubmissionJson(SubmissionRequest requestBody) {
        StringBuilder builder = new StringBuilder();
        builder.append("{\n");
        builder.append("  \"regNo\": \"").append(escapeJson(requestBody.getRegNo())).append("\",\n");
        builder.append("  \"leaderboard\": [\n");

        List<LeaderboardEntry> leaderboard = requestBody.getLeaderboard();
        for (int index = 0; index < leaderboard.size(); index++) {
            LeaderboardEntry entry = leaderboard.get(index);
            builder.append("    { \"participant\": \"")
                    .append(escapeJson(entry.getParticipant()))
                    .append("\", \"totalScore\": ")
                    .append(entry.getTotalScore())
                    .append(" }");

            if (index < leaderboard.size() - 1) {
                builder.append(",");
            }
            builder.append("\n");
        }

        builder.append("  ]\n");
        builder.append("}");
        return builder.toString();
    }

    private String escapeJson(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }

    private String buildSetId(int poll) {
        return "SET_" + (poll + 1);
    }

    private int calculateExpectedTotal(List<LeaderboardEntry> leaderboard) {
        int total = 0;
        for (LeaderboardEntry entry : leaderboard) {
            total += entry.getTotalScore();
        }
        return total;
    }

    private SubmissionResponse buildSubmissionResponse(String responseBody, int expectedTotal) {
        Integer submittedTotal = extractIntegerField(SUBMITTED_TOTAL_PATTERN, responseBody);
        Boolean isCorrect = extractBooleanField(CORRECT_PATTERN, responseBody);
        Boolean isIdempotent = extractBooleanField(IDEMPOTENT_PATTERN, responseBody);
        String message = extractStringField(MESSAGE_PATTERN, responseBody, 1);

        int resolvedSubmittedTotal = submittedTotal != null ? submittedTotal : expectedTotal;
        boolean resolvedCorrect = isCorrect != null ? isCorrect : resolvedSubmittedTotal == expectedTotal;
        boolean resolvedIdempotent = isIdempotent != null ? isIdempotent : true;
        String resolvedMessage = message != null
                ? message
                : (resolvedCorrect ? "Correct!" : "Submitted, but total mismatch.");

        return new SubmissionResponse(
                resolvedCorrect,
                resolvedIdempotent,
                resolvedSubmittedTotal,
                expectedTotal,
                resolvedMessage
        );
    }

    private Integer extractIntegerField(Pattern pattern, String json) {
        Matcher matcher = pattern.matcher(json);
        if (!matcher.find()) {
            return null;
        }
        return Integer.parseInt(matcher.group(1));
    }

    private Boolean extractBooleanField(Pattern pattern, String json) {
        Matcher matcher = pattern.matcher(json);
        if (!matcher.find()) {
            return null;
        }
        return Boolean.parseBoolean(matcher.group(1));
    }
}
