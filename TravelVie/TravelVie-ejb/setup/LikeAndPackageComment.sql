-- Tha tim bai viet, goi su kien va binh luan goi su kien.
-- Chay tren CSDL TourManagement (chay lai nhieu lan khong sao).
USE TourManagement;
GO
IF OBJECT_ID(N'dbo.ArticleLike', N'U') IS NULL
CREATE TABLE dbo.ArticleLike (
	articleId	INT NOT NULL
		REFERENCES dbo.Article(articleId) ON DELETE CASCADE,
	userId		INT NOT NULL REFERENCES dbo.UserAccount(userId),
	createdAt	DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
	PRIMARY KEY (articleId, userId)
);
GO
IF OBJECT_ID(N'dbo.EventPackageLike', N'U') IS NULL
CREATE TABLE dbo.EventPackageLike (
	packageId	INT NOT NULL
		REFERENCES dbo.EventPackage(packageId) ON DELETE CASCADE,
	userId		INT NOT NULL REFERENCES dbo.UserAccount(userId),
	createdAt	DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
	PRIMARY KEY (packageId, userId)
);
GO
IF OBJECT_ID(N'dbo.EventPackageComment', N'U') IS NULL
CREATE TABLE dbo.EventPackageComment (
	commentId	INT IDENTITY PRIMARY KEY,
	packageId	INT NOT NULL
		REFERENCES dbo.EventPackage(packageId) ON DELETE CASCADE,
	userId		INT NOT NULL REFERENCES dbo.UserAccount(userId),
	content		NVARCHAR(1000) NOT NULL,
	createdAt	DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
	INDEX IX_EventPackageComment_package (packageId, createdAt)
);
GO
