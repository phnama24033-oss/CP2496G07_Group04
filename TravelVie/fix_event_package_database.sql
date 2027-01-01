/*
* [LOAN] Migration sửa lỗi database của gói sự kiện và bài cộng đồng.
* Chạy được nhiều lần; không thêm dữ liệu mẫu.
*/
USE [TourManagement];
GO

IF OBJECT_ID(N'dbo.EventPackage', N'U') IS NULL
BEGIN
	THROW 50001, N'Bảng dbo.EventPackage chưa tồn tại. Hãy chạy bộ migration tạo EventPackage trước.', 1;
END;
GO

IF COL_LENGTH(N'dbo.EventPackage', N'publishedAt') IS NULL
BEGIN
	ALTER TABLE dbo.EventPackage
		ADD publishedAt DATETIME2(0) NULL;
END;
GO

IF OBJECT_ID(N'dbo.Article', N'U') IS NULL
BEGIN
	THROW 50002, N'Bảng dbo.Article chưa tồn tại.', 1;
END;
GO

IF COL_LENGTH(N'dbo.Article', N'articleType') IS NULL
BEGIN
	ALTER TABLE dbo.Article
		ADD articleType VARCHAR(20) NULL;

	UPDATE dbo.Article
	SET articleType = 'COMMUNITY'
	WHERE articleType IS NULL
	  AND authorId IN (
		SELECT u.userId
		FROM dbo.UserAccount u
		WHERE u.roleName IN ('CUSTOMER', 'GUIDE')
	  );

	UPDATE dbo.Article
	SET articleType = 'GUIDE'
	WHERE articleType IS NULL;

	ALTER TABLE dbo.Article
		ALTER COLUMN articleType VARCHAR(20) NOT NULL;
END;
GO

IF NOT EXISTS (
	SELECT 1
	FROM sys.default_constraints
	WHERE parent_object_id = OBJECT_ID(N'dbo.Article')
	  AND name = 'DF_Article_articleType'
)
BEGIN
	ALTER TABLE dbo.Article
		ADD CONSTRAINT DF_Article_articleType
		DEFAULT 'GUIDE' FOR articleType;
END;
GO

IF OBJECT_ID(N'dbo.ArticlePackage', N'U') IS NULL
BEGIN
	CREATE TABLE dbo.ArticlePackage (
		articleId INT NOT NULL,
		packageId INT NOT NULL,
		CONSTRAINT PK_ArticlePackage PRIMARY KEY (articleId, packageId),
		CONSTRAINT FK_ArticlePackage_Article FOREIGN KEY (articleId)
			REFERENCES dbo.Article(articleId) ON DELETE CASCADE,
		CONSTRAINT FK_ArticlePackage_EventPackage FOREIGN KEY (packageId)
			REFERENCES dbo.EventPackage(packageId) ON DELETE CASCADE
	);
END;
GO

IF NOT EXISTS (
	SELECT 1
	FROM sys.indexes
	WHERE name = 'IX_ArticlePackage_packageId'
	  AND object_id = OBJECT_ID(N'dbo.ArticlePackage')
)
BEGIN
	CREATE INDEX IX_ArticlePackage_packageId
		ON dbo.ArticlePackage(packageId);
END;
GO

PRINT N'Database fix completed: publishedAt, articleType and ArticlePackage are ready.';
