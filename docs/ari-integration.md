# Booking and reporting integration

This branch combines the supplied team step folders through Step 13 so the booking and reporting features can run together. The prerequisite code comes from the team's supplied Step 3–6, 9–12 folders. Ari's assigned features are Steps 7, 8 and 13. No separate teammate commits or approvals are represented by this integration.

The application uses the schema in src/main/resources/db/schema.sql. The earlier db/schema.sql differs in column names and constraints. Use a fresh development database for this version, or plan and verify a migration before connecting an existing database. No existing database was modified during this integration.

Verification: Maven package and test passed. AriBookingReportTest checks check-in, full occupancy, a rejected second check-in, and checkout freeing the bed using H2 in MySQL mode. MySQL deployment and browser end-to-end testing remain to be checked.
