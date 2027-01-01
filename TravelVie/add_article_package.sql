-- [LOAN] Migration liên kết bài cộng đồng với gói sự kiện đã công khai.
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

	CREATE INDEX IX_ArticlePackage_packageId
		ON dbo.ArticlePackage(packageId);
END;
GO
