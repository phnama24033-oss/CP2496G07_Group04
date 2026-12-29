# SQL Server / GlassFish datasource setup

The application uses the GlassFish JDBC resource `jdbc/CP2596G07/G4`. Its
connection pool points to `localhost:1433`, database `TourManagement`. Update
the URL in both `TravelVie-ejb/setup/glassfish-resources.xml` and
`TravelVie-ejb/src/conf/META-INF/glassfish-resources.xml` if SQL Server is
running on another host, port, or database.

The resource definitions use GlassFish system properties so database
credentials are not stored in source control:

- `DB_USER`: SQL Server login name (for example, `sa`)
- `DB_PASSWORD`: that login's current SQL Server password

Before deploying, add both properties to the GlassFish domain used by the
application (Admin Console: **Configurations > server-config > JVM Settings >
System Properties**), then restart the domain. Do not commit the password or
put it in a shared script or ticket.

For `Login failed for user 'sa'`, check that the configured password matches
the current SQL Server password, that SQL Server authentication (Mixed Mode)
is enabled, and that the `sa` login is enabled and unlocked. If using another
SQL Server login, set `DB_USER` and `DB_PASSWORD` to that login and ensure it
has access to `TourManagement`.

Click **Ping** for the pool (or run
`asadmin ping-connection-pool CP2596G07/G4/connectionPool`). If the ping still
fails, verify SQL Server is listening on the configured TCP port and that the
datasource URL points to the correct server.

## Travel-guide comment photos

Before deploying the comment-photo feature, run
`add_article_comment_images.sql` against `TourManagement`. The script adds the
attachment metadata table; it does not change existing comments.

Photo files are stored outside the deployed web application in
`%USERPROFILE%\TravelVie\private-comment-images` by default. To choose another
private directory, set the GlassFish JVM system property
`travelvie.comment.images.dir` to that directory and ensure the GlassFish
process account can read and write it. Back up this directory along with the
database. Do not place it under the public `web` directory.

## Article-event links

Before deploying article-to-event associations, run
`add_article_events.sql` against `TourManagement`. Linked events are kept for
editorial use only and are not exposed on public guide pages.

## Local sample data

For development only, run `seed_feature_sample_data.sql` and then
`seed_tour_test_data.sql` after creating the test accounts expected by the
tour seed script. Finally run `seed_event_finance_support.sql` to add event,
finance, booking-document, and customer-support examples. The latter script
requires the test accounts, sample venue/partners, and tour bookings; it is
idempotent and only inserts rows marked `[SAMPLE]`. Do not run sample-data
scripts against production.
