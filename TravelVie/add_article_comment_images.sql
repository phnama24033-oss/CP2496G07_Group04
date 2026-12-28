IF OBJECT_ID(N'dbo.ArticleCommentImage', N'U') IS NULL
BEGIN
	CREATE TABLE dbo.ArticleCommentImage (
		imageId INT IDENTITY(1,1) NOT NULL,
		commentId INT NOT NULL,
		fileName VARCHAR(80) NOT NULL,
		visibility VARCHAR(20) NOT NULL,
		createdAt DATETIME2 NOT NULL
			CONSTRAINT DF_ArticleCommentImage_createdAt DEFAULT SYSDATETIME(),
		reviewedByUserId INT NULL,
		reviewedAt DATETIME2 NULL,
		CONSTRAINT PK_ArticleCommentImage PRIMARY KEY (imageId),
		CONSTRAINT UQ_ArticleCommentImage_fileName UNIQUE (fileName),
		CONSTRAINT CK_ArticleCommentImage_visibility CHECK (
			visibility IN ('STAFF_ONLY', 'PENDING_REVIEW', 'APPROVED', 'REJECTED')
		),
		CONSTRAINT FK_ArticleCommentImage_ArticleComment FOREIGN KEY (commentId)
			REFERENCES dbo.ArticleComment(commentId) ON DELETE CASCADE,
		CONSTRAINT FK_ArticleCommentImage_Reviewer FOREIGN KEY (reviewedByUserId)
			REFERENCES dbo.UserAccount(userId)
	);

	CREATE INDEX IX_ArticleCommentImage_comment_visibility
		ON dbo.ArticleCommentImage(commentId, visibility);
END;
