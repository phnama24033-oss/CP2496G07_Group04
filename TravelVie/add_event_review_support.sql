USE TourManagement;
GO

-- [BỔ SUNG CỦA LOAN] Gộp đánh giá sự kiện vào TourReview hiện có.
SET ANSI_NULLS ON;
SET ANSI_PADDING ON;
SET ANSI_WARNINGS ON;
SET ARITHABORT ON;
SET CONCAT_NULL_YIELDS_NULL ON;
SET QUOTED_IDENTIFIER ON;
SET NUMERIC_ROUNDABORT OFF;
SET XACT_ABORT ON;

BEGIN TRY
	BEGIN TRANSACTION;

	IF OBJECT_ID(N'dbo.TourReview', N'U') IS NULL
		THROW 50001, 'TourReview table was not found.', 1;

	IF COL_LENGTH(N'dbo.TourReview', N'reviewId') IS NULL
		EXEC sys.sp_executesql
			N'ALTER TABLE dbo.TourReview
				ADD reviewId INT IDENTITY(1,1) NOT NULL;';

	IF COL_LENGTH(N'dbo.TourReview', N'reviewType') IS NULL
		EXEC sys.sp_executesql
			N'ALTER TABLE dbo.TourReview
				ADD reviewType VARCHAR(10) NOT NULL
					CONSTRAINT DF_TourReview_reviewType DEFAULT (''TOUR'')
					WITH VALUES;';

	IF COL_LENGTH(N'dbo.TourReview', N'eventId') IS NULL
		EXEC sys.sp_executesql
			N'ALTER TABLE dbo.TourReview ADD eventId INT NULL;';

	IF COL_LENGTH(N'dbo.TourReview', N'customerId') IS NULL
		EXEC sys.sp_executesql
			N'ALTER TABLE dbo.TourReview ADD customerId INT NULL;';

	IF NOT EXISTS (
		SELECT 1 FROM sys.default_constraints
		WHERE parent_object_id = OBJECT_ID(N'dbo.TourReview')
			AND parent_column_id = COLUMNPROPERTY(
				OBJECT_ID(N'dbo.TourReview'), N'reviewType', 'ColumnId')
	)
		EXEC sys.sp_executesql
			N'ALTER TABLE dbo.TourReview
				ADD CONSTRAINT DF_TourReview_reviewType
					DEFAULT (''TOUR'') FOR reviewType;';

	EXEC sys.sp_executesql
		N'UPDATE dbo.TourReview
			SET reviewType = ''TOUR''
			WHERE reviewType IS NULL;';

	EXEC sys.sp_executesql
		N'UPDATE r
			SET customerId = b.customerId
			FROM dbo.TourReview r
			JOIN dbo.Booking b ON b.bookingId = r.bookingId
			WHERE r.customerId IS NULL;';

	DECLARE @primaryKeyName SYSNAME;
	DECLARE @dropPrimaryKeySql NVARCHAR(4000);
	SELECT @primaryKeyName = kc.name
	FROM sys.key_constraints kc
	WHERE kc.parent_object_id = OBJECT_ID(N'dbo.TourReview')
		AND kc.type = 'PK'
		AND NOT EXISTS (
			SELECT 1
			FROM sys.index_columns ic
			JOIN sys.columns c ON c.object_id = ic.object_id
				AND c.column_id = ic.column_id
			WHERE ic.object_id = kc.parent_object_id
				AND ic.index_id = kc.unique_index_id
				AND c.name = N'reviewId'
		);

	IF @primaryKeyName IS NOT NULL
	BEGIN
		SET @dropPrimaryKeySql = N'ALTER TABLE dbo.TourReview DROP CONSTRAINT '
			+ QUOTENAME(@primaryKeyName);
		EXEC sys.sp_executesql @dropPrimaryKeySql;
	END

	IF EXISTS (
		SELECT 1 FROM sys.columns
		WHERE object_id = OBJECT_ID(N'dbo.TourReview')
			AND name = N'bookingId' AND is_nullable = 0
	)
		ALTER TABLE dbo.TourReview ALTER COLUMN bookingId INT NULL;

	IF NOT EXISTS (
		SELECT 1 FROM sys.key_constraints kc
		JOIN sys.index_columns ic ON ic.object_id = kc.parent_object_id
			AND ic.index_id = kc.unique_index_id
		JOIN sys.columns c ON c.object_id = ic.object_id
			AND c.column_id = ic.column_id
		WHERE kc.parent_object_id = OBJECT_ID(N'dbo.TourReview')
			AND kc.type = 'PK' AND c.name = N'reviewId'
	)
		EXEC sys.sp_executesql
			N'ALTER TABLE dbo.TourReview
				ADD CONSTRAINT PK_TourReview
					PRIMARY KEY CLUSTERED (reviewId);';

	IF NOT EXISTS (
		SELECT 1 FROM sys.check_constraints
		WHERE parent_object_id = OBJECT_ID(N'dbo.TourReview')
			AND name = N'CK_TourReview_context'
	)
		EXEC sys.sp_executesql
			N'ALTER TABLE dbo.TourReview
				ADD CONSTRAINT CK_TourReview_context CHECK (
					(reviewType = ''TOUR'' AND bookingId IS NOT NULL
						AND eventId IS NULL)
					OR (reviewType = ''EVENT'' AND bookingId IS NULL
						AND eventId IS NOT NULL AND customerId IS NOT NULL)
				);';

	IF NOT EXISTS (
		SELECT 1 FROM sys.indexes
		WHERE object_id = OBJECT_ID(N'dbo.TourReview')
			AND name = N'UX_TourReview_bookingId'
	)
		EXEC sys.sp_executesql
			N'CREATE UNIQUE INDEX UX_TourReview_bookingId
				ON dbo.TourReview(bookingId)
				WHERE reviewType = ''TOUR'' AND bookingId IS NOT NULL;';

	IF NOT EXISTS (
		SELECT 1 FROM sys.indexes
		WHERE object_id = OBJECT_ID(N'dbo.TourReview')
			AND name = N'UX_TourReview_eventId_customerId'
	)
		EXEC sys.sp_executesql
			N'CREATE UNIQUE INDEX UX_TourReview_eventId_customerId
				ON dbo.TourReview(eventId, customerId)
				WHERE reviewType = ''EVENT'' AND eventId IS NOT NULL;';

	IF NOT EXISTS (
		SELECT 1 FROM sys.foreign_keys
		WHERE name = N'FK_TourReview_EventPlan'
			AND parent_object_id = OBJECT_ID(N'dbo.TourReview')
	)
		EXEC sys.sp_executesql
			N'ALTER TABLE dbo.TourReview
				ADD CONSTRAINT FK_TourReview_EventPlan
					FOREIGN KEY (eventId) REFERENCES dbo.EventPlan(eventId);';

	IF NOT EXISTS (
		SELECT 1 FROM sys.foreign_keys
		WHERE name = N'FK_TourReview_UserAccount'
			AND parent_object_id = OBJECT_ID(N'dbo.TourReview')
	)
		EXEC sys.sp_executesql
			N'ALTER TABLE dbo.TourReview
				ADD CONSTRAINT FK_TourReview_UserAccount
					FOREIGN KEY (customerId) REFERENCES dbo.UserAccount(userId);';

	COMMIT TRANSACTION;
END TRY
BEGIN CATCH
	IF @@TRANCOUNT > 0
		ROLLBACK TRANSACTION;
	THROW;
END CATCH;
