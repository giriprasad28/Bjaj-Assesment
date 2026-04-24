package com.bajaj.quiz.model;

import java.util.List;

public class QuizPollResponse {

    private final String regNo;
    private final String setId;
    private final int pollIndex;
    private final List<Event> events;

    public QuizPollResponse(String regNo, String setId, int pollIndex, List<Event> events) {
        this.regNo = regNo;
        this.setId = setId;
        this.pollIndex = pollIndex;
        this.events = events;
    }

    public String getRegNo() {
        return regNo;
    }

    public String getSetId() {
        return setId;
    }

    public int getPollIndex() {
        return pollIndex;
    }

    public List<Event> getEvents() {
        return events;
    }

    public String toDisplayJson() {
        StringBuilder builder = new StringBuilder();
        builder.append("Response:\n");
        builder.append("{\n");
        builder.append("  \"regNo\": \"").append(escapeJson(regNo)).append("\",\n");
        builder.append("  \"setId\": \"").append(escapeJson(setId)).append("\",\n");
        builder.append("  \"pollIndex\": ").append(pollIndex).append(",\n");
        builder.append("  \"events\": [\n");

        for (int index = 0; index < events.size(); index++) {
            Event event = events.get(index);
            builder.append("    { \"roundId\": \"")
                    .append(escapeJson(event.getRoundId()))
                    .append("\", \"participant\": \"")
                    .append(escapeJson(event.getParticipant()))
                    .append("\", \"score\": ")
                    .append(event.getScore())
                    .append(" }");

            if (index < events.size() - 1) {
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
}
