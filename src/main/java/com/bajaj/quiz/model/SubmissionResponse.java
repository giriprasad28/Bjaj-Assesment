package com.bajaj.quiz.model;

public class SubmissionResponse {

    private final boolean isCorrect;
    private final boolean isIdempotent;
    private final int submittedTotal;
    private final int expectedTotal;
    private final String message;

    public SubmissionResponse(boolean isCorrect, boolean isIdempotent, int submittedTotal, int expectedTotal, String message) {
        this.isCorrect = isCorrect;
        this.isIdempotent = isIdempotent;
        this.submittedTotal = submittedTotal;
        this.expectedTotal = expectedTotal;
        this.message = message;
    }

    public String toDisplayJson() {
        StringBuilder builder = new StringBuilder();
        builder.append("Response:\n");
        builder.append("{\n");
        builder.append("  \"isCorrect\": ").append(isCorrect).append(",\n");
        builder.append("  \"isIdempotent\": ").append(isIdempotent).append(",\n");
        builder.append("  \"submittedTotal\": ").append(submittedTotal).append(",\n");
        builder.append("  \"expectedTotal\": ").append(expectedTotal).append(",\n");
        builder.append("  \"message\": \"").append(escapeJson(message)).append("\"\n");
        builder.append("}");
        return builder.toString();
    }

    private String escapeJson(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }
}
