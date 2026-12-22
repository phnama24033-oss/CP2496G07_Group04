USE TourManagement;
GO

SET XACT_ABORT ON;

BEGIN TRY
	BEGIN TRANSACTION;

	IF OBJECT_ID(N'dbo.EventCustomerAccess', N'U') IS NULL
	BEGIN
		CREATE TABLE dbo.EventCustomerAccess (
			accessId		INT IDENTITY(1,1) NOT NULL,
			eventId			INT NOT NULL,
			userId			INT NOT NULL,
			accessRole		VARCHAR(10) NOT NULL
				CONSTRAINT DF_EventCustomerAccess_accessRole
				DEFAULT ('VIEWER'),
			accessStatus	VARCHAR(10) NOT NULL
				CONSTRAINT DF_EventCustomerAccess_accessStatus
				DEFAULT ('INVITED'),
			invitedBy		INT NULL,
			invitedAt		DATETIME2(0) NOT NULL
				CONSTRAINT DF_EventCustomerAccess_invitedAt
				DEFAULT (SYSDATETIME()),
			acceptedAt		DATETIME2(0) NULL,
			revokedAt		DATETIME2(0) NULL,
			CONSTRAINT PK_EventCustomerAccess
				PRIMARY KEY (accessId),
			CONSTRAINT UQ_EventCustomerAccess_event_user
				UNIQUE (eventId, userId),
			CONSTRAINT CK_EventCustomerAccess_accessRole
				CHECK (accessRole IN ('OWNER', 'VIEWER')),
			CONSTRAINT CK_EventCustomerAccess_accessStatus
				CHECK (accessStatus IN ('INVITED', 'ACTIVE', 'REVOKED')),
			CONSTRAINT FK_EventCustomerAccess_EventPlan
				FOREIGN KEY (eventId) REFERENCES dbo.EventPlan(eventId)
				ON DELETE CASCADE,
			CONSTRAINT FK_EventCustomerAccess_UserAccount
				FOREIGN KEY (userId) REFERENCES dbo.UserAccount(userId),
			CONSTRAINT FK_EventCustomerAccess_InvitedBy
				FOREIGN KEY (invitedBy) REFERENCES dbo.UserAccount(userId)
		);
	END;

	IF COL_LENGTH(N'dbo.EventPlan', N'customerPublishedAt') IS NULL
	BEGIN
		ALTER TABLE dbo.EventPlan
			ADD customerPublishedAt DATETIME2(0) NULL;
	END;

	IF NOT EXISTS (
		SELECT 1
		FROM sys.indexes
		WHERE object_id = OBJECT_ID(N'dbo.EventCustomerAccess')
			AND name = N'IX_EventCustomerAccess_user_status'
	)
	BEGIN
		CREATE INDEX IX_EventCustomerAccess_user_status
			ON dbo.EventCustomerAccess(userId, accessStatus, eventId)
			INCLUDE (accessRole);
	END;

	IF NOT EXISTS (
		SELECT 1
		FROM sys.indexes
		WHERE object_id = OBJECT_ID(N'dbo.EventCustomerAccess')
			AND name = N'UX_EventCustomerAccess_active_owner'
	)
	BEGIN
		CREATE UNIQUE INDEX UX_EventCustomerAccess_active_owner
			ON dbo.EventCustomerAccess(eventId)
			WHERE accessRole = 'OWNER' AND accessStatus = 'ACTIVE';
	END;

	COMMIT TRANSACTION;
END TRY
BEGIN CATCH
	IF @@TRANCOUNT > 0
		ROLLBACK TRANSACTION;
	THROW;
END CATCH;
GO
