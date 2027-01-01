SET XACT_ABORT ON;
SET NOCOUNT ON;
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;

BEGIN TRANSACTION;

DECLARE @CustomerOne int = (
	SELECT userId FROM dbo.UserAccount
	WHERE email = 'test.customer1@example.com'
		AND roleName = 'CUSTOMER' AND status = 'ACTIVE'
);
DECLARE @CustomerTwo int = (
	SELECT userId FROM dbo.UserAccount
	WHERE email = 'test.customer2@example.com'
		AND roleName = 'CUSTOMER' AND status = 'ACTIVE'
);
DECLARE @GuideOne int = (
	SELECT userId FROM dbo.UserAccount
	WHERE email = 'test.guide1@example.com'
		AND roleName = 'GUIDE' AND status = 'ACTIVE'
);
DECLARE @GuideTwo int = (
	SELECT userId FROM dbo.UserAccount
	WHERE email = 'test.guide3@example.com'
		AND roleName = 'GUIDE' AND status = 'ACTIVE'
);

IF @CustomerOne IS NULL OR @CustomerTwo IS NULL
	OR @GuideOne IS NULL OR @GuideTwo IS NULL
	THROW 50001, 'Required active demo customer/guide accounts were not found.', 1;

DECLARE @Posts TABLE (
	title nvarchar(500) NOT NULL,
	articleId int PRIMARY KEY
);

INSERT INTO dbo.Article (
	articleType, authorId, title, content, status, viewCount, createdAt
)
OUTPUT inserted.title, inserted.articleId
	INTO @Posts (title, articleId)
SELECT 'COMMUNITY', demo.authorId, demo.title, demo.content, 'APPROVED', 0,
	DATEADD(MINUTE, -demo.minutesAgo, SYSDATETIME())
FROM (VALUES
	(@CustomerOne, N'COMMUNITY-DEMO: Bình minh ở chợ nổi Cái Răng',
		N'Đi chợ nổi Cái Răng lúc bình minh là trải nghiệm mình nhớ nhất trong chuyến đi miền Tây. Không khí trên sông rất nhộn nhịp, đồ ăn sáng trên ghe cũng ngon. Mọi người thích đi chợ nổi hay khám phá miệt vườn hơn?<p><img src="resources/article-images/etienne-girardet-nd9jQ8FXMPM-unsplash.jpg" alt="Trải nghiệm chợ nổi miền Tây"></p>', 6),
	(@GuideOne, N'COMMUNITY-DEMO: Một lưu ý nhỏ khi đi miền Tây',
		N'Chia sẻ nhanh cho những ai sắp đi miền Tây: nên chuẩn bị nón, kem chống nắng và áo khoác mỏng nếu khởi hành từ sáng sớm. Lịch trình bắt đầu sớm thường giúp mình có thêm thời gian trải nghiệm ở mỗi điểm.', 18),
	(@CustomerTwo, N'COMMUNITY-DEMO: Chuyến đi cuối tuần',
		N'Cuối tuần vừa rồi mình có một chuyến đi thật thư giãn. Điều mình thích nhất là được đi chậm, ngắm cảnh và thử những món ăn địa phương. Nếu chỉ chọn một điểm để quay lại, mọi người sẽ chọn nơi nào?', 33),
	(@GuideTwo, N'COMMUNITY-DEMO: Góc ảnh đẹp trên hành trình',
		N'Một khoảnh khắc đẹp trong hành trình không nhất thiết phải ở điểm check-in nổi tiếng. Đôi khi chỉ cần dừng lại đúng lúc, ngắm cảnh và để cả đoàn tận hưởng không khí nơi đó. Mọi người thường lưu lại kỷ niệm bằng ảnh hay video?', 49)
) AS demo(authorId, title, content, minutesAgo)
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.Article existing WHERE existing.title = demo.title
);

INSERT INTO @Posts (title, articleId)
SELECT existing.title, existing.articleId
FROM dbo.Article existing
WHERE existing.title LIKE N'COMMUNITY-DEMO:%'
	AND NOT EXISTS (
		SELECT 1 FROM @Posts seeded WHERE seeded.articleId = existing.articleId
	);

DECLARE @Likes TABLE (
	title nvarchar(500) NOT NULL,
	userId int NOT NULL
);
INSERT INTO @Likes (title, userId) VALUES
	(N'COMMUNITY-DEMO: Bình minh ở chợ nổi Cái Răng', @CustomerTwo),
	(N'COMMUNITY-DEMO: Bình minh ở chợ nổi Cái Răng', @GuideOne),
	(N'COMMUNITY-DEMO: Bình minh ở chợ nổi Cái Răng', @GuideTwo),
	(N'COMMUNITY-DEMO: Một lưu ý nhỏ khi đi miền Tây', @CustomerOne),
	(N'COMMUNITY-DEMO: Một lưu ý nhỏ khi đi miền Tây', @CustomerTwo),
	(N'COMMUNITY-DEMO: Chuyến đi cuối tuần', @GuideOne),
	(N'COMMUNITY-DEMO: Góc ảnh đẹp trên hành trình', @CustomerOne);

INSERT INTO dbo.ArticleComment (articleId, userId, content, status)
SELECT posts.articleId, likes.userId, N'#', 'VISIBLE'
FROM @Likes likes
JOIN @Posts posts ON posts.title = likes.title
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.ArticleComment existing
	WHERE existing.articleId = posts.articleId
		AND existing.userId = likes.userId
		AND existing.content = N'#'
);

DECLARE @Comments TABLE (
	title nvarchar(500) NOT NULL,
	userId int NOT NULL,
	content nvarchar(1000) NOT NULL
);
INSERT INTO @Comments (title, userId, content) VALUES
	(N'COMMUNITY-DEMO: Bình minh ở chợ nổi Cái Răng', @GuideOne,
		N'Ảnh đẹp quá! Đi sớm như vậy có cần đặt thuyền trước không?'),
	(N'COMMUNITY-DEMO: Bình minh ở chợ nổi Cái Răng', @CustomerTwo,
		N'Mình cũng thích trải nghiệm ăn sáng trên ghe, rất đáng thử.'),
	(N'COMMUNITY-DEMO: Một lưu ý nhỏ khi đi miền Tây', @CustomerOne,
		N'Cảm ơn bạn đã chia sẻ, mình sẽ chuẩn bị áo khoác cho chuyến đi.'),
	(N'COMMUNITY-DEMO: Chuyến đi cuối tuần', @GuideTwo,
		N'Đi chậm và tận hưởng là cách hay để cảm nhận điểm đến.'),
	(N'COMMUNITY-DEMO: Góc ảnh đẹp trên hành trình', @CustomerTwo,
		N'Mình thích chụp ảnh, nhưng video ngắn cũng lưu được nhiều khoảnh khắc.');

INSERT INTO dbo.ArticleComment (articleId, userId, content, status)
SELECT posts.articleId, comments.userId, comments.content, 'VISIBLE'
FROM @Comments comments
JOIN @Posts posts ON posts.title = comments.title
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.ArticleComment existing
	WHERE existing.articleId = posts.articleId
		AND existing.userId = comments.userId
		AND existing.content = comments.content
);

COMMIT TRANSACTION;

SELECT a.articleId, a.title, u.fullName, a.status, a.viewCount,
	(SELECT COUNT(*) FROM dbo.ArticleComment c
		WHERE c.articleId = a.articleId AND c.content = N'#') AS likeCount,
	(SELECT COUNT(*) FROM dbo.ArticleComment c
		WHERE c.articleId = a.articleId AND c.status = 'VISIBLE'
			AND c.content <> N'#') AS commentCount
FROM dbo.Article a
JOIN dbo.UserAccount u ON u.userId = a.authorId
WHERE a.title LIKE N'COMMUNITY-DEMO:%'
ORDER BY a.createdAt DESC, a.articleId DESC;
