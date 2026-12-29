IF OBJECT_ID(N'dbo.ArticleEvent', N'U') IS NULL
BEGIN
	CREATE TABLE dbo.ArticleEvent (
		articleId INT NOT NULL,
		eventId INT NOT NULL,
		CONSTRAINT PK_ArticleEvent PRIMARY KEY (articleId, eventId),
		CONSTRAINT FK_ArticleEvent_Article FOREIGN KEY (articleId)
			REFERENCES dbo.Article(articleId) ON DELETE CASCADE,
		CONSTRAINT FK_ArticleEvent_EventPlan FOREIGN KEY (eventId)
			REFERENCES dbo.EventPlan(eventId) ON DELETE CASCADE
	);

	CREATE INDEX IX_ArticleEvent_eventId
		ON dbo.ArticleEvent(eventId);
END;
