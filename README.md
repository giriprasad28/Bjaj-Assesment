# Quiz Leaderboard System

## Project Description

This project is a Core Java application that:

- Calls the quiz messages API 10 times using `poll` values from `0` to `9`
- Waits 5 seconds between each API call
- Collects quiz events containing `roundId`, `participant`, and `score`
- Removes duplicates using the combination of `roundId + participant`
- Calculates the total score for each participant
- Sorts the results in descending order to form the leaderboard
- Submits the final leaderboard once to the submission API

The application uses:

- Java `HttpClient` for API calls
- Dependency-free Core Java logic for parsing and submission payload generation
- Clean object-oriented design with separate classes for models, API logic, and leaderboard processing

## Project Structure

```text
src
`-- main
    `-- java
        `-- com
            `-- bajaj
                `-- quiz
                    |-- Main.java
                    |-- model
                    |   |-- Event.java
                    |   |-- LeaderboardEntry.java
                    |   `-- SubmissionRequest.java
                    `-- service
                        |-- ApiService.java
                        `-- LeaderboardProcessor.java
```

## Steps to Run

### Prerequisites

- Java 17 or later

### Compile

```bash
javac -d out src/main/java/com/bajaj/quiz/Main.java src/main/java/com/bajaj/quiz/model/*.java src/main/java/com/bajaj/quiz/service/*.java
```

### Run

```bash
java -cp out com.bajaj.quiz.Main
```

You can also pass a different registration number:

```bash
java -cp out com.bajaj.quiz.Main <YOUR_REG_NO>
```

## Logic Explanation

1. `Main` starts the process and loops from `poll=0` to `poll=9`.
2. `ApiService` sends a GET request for each poll and parses the response into `Event` objects.
3. A 5-second delay is maintained between API calls.
4. `LeaderboardProcessor` removes duplicates by storing events in a map using `roundId + participant` as the unique key.
5. The processor sums scores per participant using a map.
6. The final list is sorted by `totalScore` in descending order.
7. `ApiService` sends a single POST request to `/quiz/submit` with the final leaderboard.

## Notes

- Detailed logs are printed for API calls, deduplication, score calculation, leaderboard generation, and final submission.
- The parser is written using plain Java so the project can compile without external libraries in a minimal environment.
- Submission is performed only once after all polls are processed and the leaderboard is ready.
