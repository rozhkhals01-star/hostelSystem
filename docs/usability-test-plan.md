# Usability and check-in time test plan (NFR-02, NFR-06, objective O1)

**NFR-02:** at least 4 out of 5 new receptionists complete a guest check-in without help after less than 1 hour of training.
**NFR-06 / O1:** the median time to complete a check-in, from selecting the booking to the confirmation, is under 2 minutes.

## Participants
5 people who have not used the system before (for example students from another course).

## Preparation
1. Fresh database; a manager adds rooms 101 (4 beds) and 102 (2 beds).
2. Create 5 bookings for today (one per participant) with `/bookings/new`.
3. Give each participant a training session of at most 45 minutes (login, dashboard, check-in, booking page).

## Task for each participant
"A guest called *[name on the booking]* has arrived. Check the guest in and tell the guest the bed number."

The observer starts the stopwatch when the participant clicks the booking on the dashboard and stops it
when the confirmation message with the bed number is shown. The observer does not help. If the participant
asks for help, record "help needed".

## Results (fill in)

| Participant | Training (min) | Completed without help? | Time (mm:ss) | Notes |
|---|---|---|---|---|
| P1 | | | | |
| P2 | | | | |
| P3 | | | | |
| P4 | | | | |
| P5 | | | | |

- NFR-02 passed if at least 4 of 5 are "yes".
- NFR-06 passed if the median (3rd fastest) time is under 2:00.
