package com.bajaj.quiz.model;

import java.util.List;

public class SubmissionRequest {

    private String regNo;
    private List<LeaderboardEntry> leaderboard;

    public SubmissionRequest(String regNo, List<LeaderboardEntry> leaderboard) {
        this.regNo = regNo;
        this.leaderboard = leaderboard;
    }

    public String getRegNo() {
        return regNo;
    }

    public List<LeaderboardEntry> getLeaderboard() {
        return leaderboard;
    }
}
