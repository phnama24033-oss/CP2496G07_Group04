SET XACT_ABORT ON;
SET NOCOUNT ON;

BEGIN TRANSACTION;

IF COL_LENGTH(N'dbo.Article', N'articleType') IS NULL
BEGIN
    ALTER TABLE dbo.Article
        ADD articleType varchar(20) NOT NULL
            CONSTRAINT DF_Article_articleType DEFAULT ('GUIDE')
            WITH VALUES;

    EXEC sp_executesql N'
        UPDATE article
        SET article.articleType = ''COMMUNITY''
        FROM dbo.Article article
        JOIN dbo.UserAccount author ON author.userId = article.authorId
        WHERE author.roleName IN (''CUSTOMER'', ''GUIDE'');
    ';
END;

COMMIT TRANSACTION;
