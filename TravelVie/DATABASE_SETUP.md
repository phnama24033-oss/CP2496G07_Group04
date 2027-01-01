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

## Cẩm nang and Community schema

Before deploying the separated Cẩm nang and Cộng đồng flows, run
`add_article_type.sql` against `TourManagement`. It adds the `articleType`
discriminator to `Article` and classifies existing CUSTOMER/GUIDE-authored
articles as `COMMUNITY`; other existing articles default to `GUIDE`. It does
not add sample posts or other sample data.

`add_article_events.sql` is optional and is only needed if the Cẩm nang editor
uses its separate EventPlan-linking feature. The Community flow does not use
`ArticleEvent`; Community operator posts support tour tags and published
`EventPackage` tags through `ArticlePackage`.

Before deploying Community or Cẩm nang event-package tags, run `add_article_package.sql`.
The script creates `dbo.ArticlePackage` idempotently and does not add sample
data. The package must be `APPROVED` and published before it can be selected.
The same existing link table is reused for Cẩm nang; no additional database
table or migration is needed for Cẩm nang package links. Promotional WebM
videos are stored on the application server filesystem, not in SQL Server.
Configure JVM property `travelvie.article.videos.dir` for a persistent
deployment volume and include that directory in backup/restore procedures.

If SQL Server reports `Invalid column name 'publishedAt'`, run
`fix_event_package_database.sql`. It is a combined idempotent database fix:
it adds `EventPackage.publishedAt`, ensures `Article.articleType`, and creates
`dbo.ArticlePackage` plus its index. No sample data is inserted.

For local testing only, run `seed_event_packages.sql` after the event-package
schema and `publishedAt` migration are ready. It creates four already-approved
and published `[SAMPLE]` packages using active OPERATOR/ADMIN accounts, and is
safe to run repeatedly. Do not run it on production.

## Tour and event reviews

Before deploying shared post-tour/post-event reviews, run
`add_event_review_support.sql` against `TourManagement` after the base
`TourReview`, `Booking`, `EventPlan`, `EventCustomerAccess`, and `UserAccount`
tables exist. It alters the existing `TourReview` table; it does not create a
new table. Existing reviews remain tour reviews, while new event reviews are
linked to an event and its customer representative. Back up the database
before running it because the script replaces `TourReview`'s booking-based
primary key with a review identifier while retaining one review per booking.

## Hotel capacity

Hotel capacity is stored in the existing `dbo.DmPlace.capacity` column and is
edited in the place catalog. No hotel room-type table or database migration is
required.

## Gemini for guide text drafts

Set `GEMINI_API_KEY` or GlassFish JVM property `antravel.gemini.apiKey`.
The guide text-draft module accepts a comma-separated fallback list through
`antravel.guide.gemini.textModels`; it defaults to
`gemini-2.5-flash-lite,gemini-2.5-flash,gemini-2.0-flash`.
The legacy JVM property `antravel.guide.gemini.model` remains supported for
a single model. Only users with `OPERATOR` or `ADMIN` role may call the
text-draft endpoint. The guide AI flow creates title and content only.

## Local sample data

For development only, first run the schema migrations above, then
`seed_feature_sample_data.sql` and
`seed_tour_test_data.sql` after creating the test accounts expected by the
tour seed script. Finally run `seed_event_finance_support.sql` to add event,
finance, booking-document, and customer-support examples. The latter script
requires the test accounts, sample venue/partners, and tour bookings; it is
idempotent and only inserts rows marked `[SAMPLE]`. Do not run sample-data
scripts against production.
