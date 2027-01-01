/*
  Development-only sample data for catalog, template, FAQ, and article modules.
  Safe to rerun: inserts missing [SAMPLE] rows without deleting or replacing
  existing records. Direct inserts do not trigger app notifications or audit
  events. No bookings or tours are created by this script.
*/
SET NOCOUNT ON;
SET XACT_ABORT ON;
SET ANSI_NULLS ON;
SET ANSI_PADDING ON;
SET ANSI_WARNINGS ON;
SET ARITHABORT ON;
SET CONCAT_NULL_YIELDS_NULL ON;
SET QUOTED_IDENTIFIER ON;
SET NUMERIC_ROUNDABORT OFF;

DECLARE @adminId int = (
	SELECT MIN(userId)
	FROM dbo.UserAccount
	WHERE roleName = 'ADMIN' AND status = 'ACTIVE'
);
DECLARE @operatorId int = (
	SELECT MIN(userId)
	FROM dbo.UserAccount
	WHERE roleName = 'OPERATOR' AND status = 'ACTIVE'
);

IF @adminId IS NULL OR @operatorId IS NULL
BEGIN
	RAISERROR(N'Cần có ít nhất một tài khoản ADMIN và OPERATOR đang hoạt động.', 16, 1);
	RETURN;
END;

BEGIN TRANSACTION;

INSERT INTO dbo.DmPartner
	(partnerType, partnerName, phone, email, address, taxCode, priority, isHidden)
SELECT v.partnerType, v.partnerName, v.phone, v.email, v.address,
	v.taxCode, v.priority, v.isHidden
FROM (VALUES
	('VEHICLE', N'[SAMPLE] Nhà xe Mekong', '02920001101',
		'nha.xe.sample@example.com', N'12 Đường 30/4, Ninh Kiều, Cần Thơ',
		'9900001001', 5, 0),
	('HOTEL', N'[SAMPLE] Đối tác lưu trú Sông Hậu', '02920001102',
		'hotel.sample@example.com', N'25 Hai Bà Trưng, Ninh Kiều, Cần Thơ',
		'9900001002', 5, 0),
	('ATTRACTION', N'[SAMPLE] Du lịch Cồn Sơn', '02920001103',
		'attr.sample@example.com', N'Cồn Sơn, Bình Thủy, Cần Thơ',
		'9900001003', 4, 0),
	('VENUE', N'[SAMPLE] Trung tâm sự kiện Tây Đô', '02920001104',
		'venue.sample@example.com', N'88 Nguyễn Văn Cừ, Ninh Kiều, Cần Thơ',
		'9900001004', 3, 0)
) v (partnerType, partnerName, phone, email, address, taxCode, priority, isHidden)
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.DmPartner p WHERE p.partnerName = v.partnerName
);

DECLARE @vehiclePartnerId int = (
	SELECT partnerId FROM dbo.DmPartner
	WHERE partnerName = N'[SAMPLE] Nhà xe Mekong'
);
DECLARE @hotelPartnerId int = (
	SELECT partnerId FROM dbo.DmPartner
	WHERE partnerName = N'[SAMPLE] Đối tác lưu trú Sông Hậu'
);
DECLARE @attractionPartnerId int = (
	SELECT partnerId FROM dbo.DmPartner
	WHERE partnerName = N'[SAMPLE] Du lịch Cồn Sơn'
);
DECLARE @venuePartnerId int = (
	SELECT partnerId FROM dbo.DmPartner
	WHERE partnerName = N'[SAMPLE] Trung tâm sự kiện Tây Đô'
);

INSERT INTO dbo.DmVehicle
	(partnerId, vehicleName, plateNumber, seatCount, priority, isHidden)
SELECT @vehiclePartnerId, v.vehicleName, v.plateNumber,
	v.seatCount, v.priority, v.isHidden
FROM (VALUES
	(N'[SAMPLE] Xe giường nằm 40 chỗ', '65ASAMPLE001', 40, 5, 0),
	(N'[SAMPLE] Limousine 16 chỗ', '65BSAMPLE002', 16, 5, 0),
	(N'[SAMPLE] Xe 29 chỗ đang bảo trì', '65CSAMPLE003', 29, 2, 1)
) v (vehicleName, plateNumber, seatCount, priority, isHidden)
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.DmVehicle x WHERE x.plateNumber = v.plateNumber
);

INSERT INTO dbo.DmPlace
	(partnerId, placeType, placeName, province, country, address,
	 latitude, longitude, capacity, phone, priority, isHidden)
SELECT p.partnerId, v.placeType, v.placeName, N'Cần Thơ', N'Việt Nam',
	v.address, v.latitude, v.longitude, v.capacity, v.phone,
	v.priority, v.isHidden
FROM (VALUES
	('HOTEL', N'[SAMPLE] Khách sạn Sông Hậu', N'[SAMPLE] Đối tác lưu trú Sông Hậu',
		N'25 Hai Bà Trưng, Ninh Kiều', CAST(10.034500 AS decimal(9,6)),
		CAST(105.787100 AS decimal(9,6)), 60, '02920001102', 5, 0),
	('HOTEL', N'[SAMPLE] Khu nghỉ dưỡng đang sửa chữa', N'[SAMPLE] Đối tác lưu trú Sông Hậu',
		N'Đường ven sông, Cái Răng', CAST(10.005100 AS decimal(9,6)),
		CAST(105.790200 AS decimal(9,6)), 32, '02920001102', 2, 1),
	('ATTRACTION', N'[SAMPLE] Bến Ninh Kiều', N'[SAMPLE] Du lịch Cồn Sơn',
		N'Đường Hai Bà Trưng, Ninh Kiều', CAST(10.034000 AS decimal(9,6)),
		CAST(105.787000 AS decimal(9,6)), 500, '02920001103', 5, 0),
	('ATTRACTION', N'[SAMPLE] Vườn trái cây Cồn Sơn', N'[SAMPLE] Du lịch Cồn Sơn',
		N'Cồn Sơn, Bình Thủy', CAST(10.080600 AS decimal(9,6)),
		CAST(105.745700 AS decimal(9,6)), 120, '02920001103', 4, 0),
	('ATTRACTION', N'[SAMPLE] Điểm tham quan tạm đóng', N'[SAMPLE] Du lịch Cồn Sơn',
		N'Bình Thủy', CAST(10.072000 AS decimal(9,6)),
		CAST(105.750000 AS decimal(9,6)), 80, '02920001103', 1, 1),
	('VENUE', N'[SAMPLE] Trung tâm sự kiện Tây Đô', N'[SAMPLE] Trung tâm sự kiện Tây Đô',
		N'88 Nguyễn Văn Cừ, Ninh Kiều', CAST(10.030500 AS decimal(9,6)),
		CAST(105.770200 AS decimal(9,6)), 300, '02920001104', 4, 0)
) v (placeType, placeName, partnerName, address, latitude, longitude,
	capacity, phone, priority, isHidden)
JOIN dbo.DmPartner p ON p.partnerName = v.partnerName
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.DmPlace x
	WHERE x.placeType = v.placeType
		AND x.placeName = v.placeName
		AND x.province = N'Cần Thơ'
);

INSERT INTO dbo.FormTemplate
	(templateType, templateName, subject, content, isActive)
SELECT v.templateType, v.templateName, v.subject, v.content,
	CASE WHEN EXISTS (
		SELECT 1 FROM dbo.FormTemplate activeTemplate
		WHERE activeTemplate.templateType = v.templateType
			AND activeTemplate.isActive = 1
	) THEN 0 ELSE 1 END
FROM (VALUES
	('CONTRACT', N'[SAMPLE] Hợp đồng tour cơ bản', NULL,
		N'HỢP ĐỒNG DỊCH VỤ DU LỊCH'
		+ NCHAR(13) + NCHAR(10) + N'Khách hàng: {{customerName}}'
		+ NCHAR(13) + NCHAR(10) + N'Tour: {{tourName}}'
		+ NCHAR(13) + NCHAR(10) + N'Ngày khởi hành: {{startDate}}'
		+ NCHAR(13) + NCHAR(10) + N'Tổng thanh toán: {{amount}}'),
	('CONFIRM_MAIL', N'[SAMPLE] Xác nhận đặt tour', N'Xác nhận đặt tour {{tourName}}',
		N'Xin chào {{customerName}}, đơn đặt tour {{tourName}} khởi hành ngày {{startDate}} đã được xác nhận. Tổng thanh toán: {{amount}}.'),
	('REMIND_MAIL', N'[SAMPLE] Nhắc lịch khởi hành', N'Nhắc lịch: {{tourName}}',
		N'Xin chào {{customerName}}, tour {{tourName}} sẽ khởi hành ngày {{startDate}}. Tổng thanh toán: {{amount}}.'),
	('CANCEL_MAIL', N'[SAMPLE] Thông báo hủy tour', N'Thông báo hủy tour {{tourName}}',
		N'Xin chào {{customerName}}, đơn tour {{tourName}} khởi hành ngày {{startDate}} đã được cập nhật trạng thái hủy. Giá trị đơn: {{amount}}.'),
	('REFUND_MAIL', N'[SAMPLE] Xác nhận hoàn tiền', N'Xác nhận hoàn tiền - {{tourName}}',
		N'Xin chào {{customerName}}, yêu cầu hoàn tiền cho tour {{tourName}} ngày {{startDate}} đã được ghi nhận. Số tiền: {{amount}}.'),
	('EVENT_CONTRACT', N'[SAMPLE] Dự thảo hợp đồng gói sự kiện', NULL,
		N'BẢN DỰ THẢO XÁC NHẬN DỊCH VỤ SỰ KIỆN'
		+ NCHAR(13) + NCHAR(10) + N'Mã yêu cầu: {{requestCode}}'
		+ NCHAR(13) + NCHAR(10) + N'Khách hàng: {{customerName}}'
		+ NCHAR(13) + NCHAR(10) + N'Email: {{customerEmail}}'
		+ NCHAR(13) + NCHAR(10) + N'Điện thoại: {{customerPhone}}'
		+ NCHAR(13) + NCHAR(10) + N'Gói: {{packageName}} ({{eventType}})'
		+ NCHAR(13) + NCHAR(10) + N'Thời gian: {{eventDate}}'
		+ NCHAR(13) + NCHAR(10) + N'Số khách: {{guestCount}}'
		+ NCHAR(13) + NCHAR(10) + N'Địa điểm: {{locationName}}'
		+ NCHAR(13) + NCHAR(10) + N'Giá niêm yết tham khảo: {{basePrice}}'
		+ NCHAR(13) + NCHAR(10) + N'{{priceDisclaimer}}'
		+ NCHAR(13) + NCHAR(10) + N'Ghi chú khách: {{customerNote}}'
		+ NCHAR(13) + NCHAR(10) + N'Ngày tạo bản xem trước: {{generatedAt}}'),
	('EVENT_RECEIVED_MAIL', N'[SAMPLE] Tiếp nhận yêu cầu sự kiện',
		N'Đã tiếp nhận yêu cầu {{requestCode}} - {{packageName}}',
		N'Xin chào {{customerName}}, TravelVie đã tiếp nhận yêu cầu {{requestCode}} cho gói {{packageName}} vào {{eventDate}} với {{guestCount}} khách. Trạng thái: {{statusLabel}}. Giá niêm yết tham khảo: {{basePrice}}. {{priceDisclaimer}}'),
	('EVENT_STATUS_MAIL', N'[SAMPLE] Cập nhật yêu cầu sự kiện',
		N'Cập nhật yêu cầu {{requestCode}} - {{statusLabel}}',
		N'Xin chào {{customerName}}, yêu cầu {{requestCode}} cho gói {{packageName}} đã chuyển sang trạng thái: {{statusLabel}}. Ngày tổ chức: {{eventDate}}; số khách: {{guestCount}}. Đây là thông báo trạng thái, không xác nhận giá thương lượng hoặc điều khoản thanh toán.')
) v (templateType, templateName, subject, content)
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.FormTemplate t
	WHERE t.templateType = v.templateType
		AND t.templateName = v.templateName
);

INSERT INTO dbo.FormTemplate (templateType, templateName, subject, content, isActive)
SELECT 'CONTRACT', N'[SAMPLE] Hợp đồng tour dự phòng', NULL,
	N'Mẫu dự phòng chưa áp dụng. Khách hàng: {{customerName}}; tour: {{tourName}}.',
	0
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.FormTemplate
	WHERE templateType = 'CONTRACT'
		AND templateName = N'[SAMPLE] Hợp đồng tour dự phòng'
);

INSERT INTO dbo.Faq (question, keywords, answer, isActive)
SELECT v.question, v.keywords, v.answer, v.isActive
FROM (VALUES
	(N'[SAMPLE] Tôi cần chuẩn bị hành lý gì?',
		N'hành lý,vali,đồ cá nhân',
		N'Bạn nên chuẩn bị giấy tờ tùy thân, quần áo phù hợp thời tiết, thuốc cá nhân và vật dụng cần thiết theo lịch trình.',
		CAST(1 AS bit)),
	(N'[SAMPLE] Chính sách hủy và hoàn tiền như thế nào?',
		N'hủy tour,hoàn tiền,đổi lịch',
		N'Chính sách áp dụng theo điều khoản của tour và thời điểm gửi yêu cầu. Vui lòng xem chi tiết đơn đặt tour hoặc liên hệ bộ phận hỗ trợ.',
		CAST(1 AS bit)),
	(N'[SAMPLE] Tour có bao gồm bữa ăn không?',
		N'bữa ăn,ăn uống,thực đơn',
		N'Thông tin bữa ăn được ghi trong lịch trình và phần dịch vụ bao gồm của từng tour.',
		CAST(0 AS bit))
) v (question, keywords, answer, isActive)
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.Faq f WHERE f.question = v.question
);

INSERT INTO dbo.BannedWord (word)
SELECT v.word
FROM (VALUES (N'spam'), (N'quangcao')) v (word)
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.BannedWord b WHERE b.word = v.word
);

INSERT INTO dbo.Article
	(articleType, authorId, title, content, status, reviewerId, reviewNote,
		viewCount, createdAt)
SELECT 'GUIDE', @operatorId, v.title, v.content, v.status,
	CASE WHEN v.status IN ('APPROVED', 'REJECTED') THEN @adminId END,
	v.reviewNote, v.viewCount, SYSDATETIME()
FROM (VALUES
	(N'[SAMPLE] Cẩm nang Cần Thơ cuối tuần',
		N'Gợi ý lịch trình hai ngày tại Cần Thơ: dạo bến Ninh Kiều, ghé chợ nổi buổi sớm và dành thời gian trải nghiệm vườn trái cây. Hãy chuẩn bị nón, nước uống và xác nhận giờ đón trước chuyến đi.',
		'APPROVED', CAST(NULL AS nvarchar(1000)), 128),
	(N'[SAMPLE] Một ngày khám phá chợ nổi Cái Răng',
		N'Chợ nổi nhộn nhịp nhất vào buổi sáng sớm. Bạn nên khởi hành từ bến trước bình minh, chuẩn bị áo khoác nhẹ và hỏi giá thuyền trước khi đi. Hãy giữ gìn vệ sinh và tôn trọng nhịp sinh hoạt của người dân địa phương.',
		'APPROVED', CAST(NULL AS nvarchar(1000)), 86),
	(N'[SAMPLE] Trải nghiệm miệt vườn Cồn Sơn',
		N'Dành một ngày ghé Cồn Sơn để tìm hiểu đời sống miệt vườn, thưởng thức trái cây theo mùa và tham gia hoạt động cùng người dân. Nên kiểm tra giờ tàu, mang giày dễ di chuyển và hỏi trước về lịch hoạt động.',
		'APPROVED', CAST(NULL AS nvarchar(1000)), 54),
	(N'[SAMPLE] Kinh nghiệm chuẩn bị cho chuyến đi miền Tây',
		N'Bài mẫu đang chờ quản trị viên xem xét. Nội dung giới thiệu các điểm tham quan, phương tiện và lưu ý về thời tiết.',
		'PENDING', CAST(NULL AS nvarchar(1000)), 17),
	(N'[SAMPLE] Lịch trình tham quan mẫu cần chỉnh sửa',
		N'Bài mẫu bị từ chối để kiểm tra trạng thái và ghi chú phản hồi của quản trị viên.',
		'REJECTED', N'Vui lòng bổ sung thông tin nguồn và cập nhật lịch trình chi tiết hơn.', 4),
	(N'[SAMPLE] Bản nháp cẩm nang du lịch',
		N'Bản nháp mẫu để kiểm tra danh sách bài viết chưa gửi duyệt.',
		'DRAFT', CAST(NULL AS nvarchar(1000)), 0)
) v (title, content, status, reviewNote, viewCount)
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.Article a WHERE a.title = v.title
);

DECLARE @approvedArticleId int = (
	SELECT articleId FROM dbo.Article
	WHERE title = N'[SAMPLE] Cẩm nang Cần Thơ cuối tuần'
);
DECLARE @faqAnswer nvarchar(max) = (
	SELECT answer FROM dbo.Faq
	WHERE question = N'[SAMPLE] Tôi cần chuẩn bị hành lý gì?'
);

IF @approvedArticleId IS NOT NULL
BEGIN
	IF NOT EXISTS (
		SELECT 1 FROM dbo.ArticleComment
		WHERE articleId = @approvedArticleId
			AND parentId IS NULL
			AND content = N'[SAMPLE] Tôi cần chuẩn bị hành lý gì cho chuyến đi?'
	)
		INSERT INTO dbo.ArticleComment
			(articleId, parentId, userId, rating, content, status, createdAt)
		VALUES
			(@approvedArticleId, NULL, @operatorId, NULL,
			 N'[SAMPLE] Tôi cần chuẩn bị hành lý gì cho chuyến đi?',
			 'VISIBLE', SYSDATETIME());

	DECLARE @faqCommentId int = (
		SELECT TOP (1) commentId FROM dbo.ArticleComment
		WHERE articleId = @approvedArticleId
			AND parentId IS NULL
			AND content = N'[SAMPLE] Tôi cần chuẩn bị hành lý gì cho chuyến đi?'
		ORDER BY commentId
	);
	IF @faqCommentId IS NOT NULL AND @faqAnswer IS NOT NULL
		AND NOT EXISTS (
			SELECT 1 FROM dbo.ArticleComment
			WHERE parentId = @faqCommentId AND userId IS NULL
		)
		INSERT INTO dbo.ArticleComment
			(articleId, parentId, userId, rating, content, status, createdAt)
		VALUES
			(@approvedArticleId, @faqCommentId, NULL, NULL,
			 @faqAnswer, 'VISIBLE', SYSDATETIME());

	IF NOT EXISTS (
		SELECT 1 FROM dbo.ArticleComment
		WHERE articleId = @approvedArticleId
			AND parentId IS NULL
			AND content = N'[SAMPLE] Bài viết rất hữu ích, lịch trình rõ ràng.'
	)
		INSERT INTO dbo.ArticleComment
			(articleId, parentId, userId, rating, content, status, createdAt)
		VALUES
			(@approvedArticleId, NULL, @operatorId, 5,
			 N'[SAMPLE] Bài viết rất hữu ích, lịch trình rõ ràng.',
			 'VISIBLE', SYSDATETIME());

	IF NOT EXISTS (
		SELECT 1 FROM dbo.ArticleComment
		WHERE articleId = @approvedArticleId
			AND parentId IS NULL
			AND content = N'[SAMPLE] Nội dung spam quảng cáo để kiểm tra bộ lọc.'
	)
		INSERT INTO dbo.ArticleComment
			(articleId, parentId, userId, rating, content, status, createdAt)
		VALUES
			(@approvedArticleId, NULL, @operatorId, NULL,
			 N'[SAMPLE] Nội dung spam quảng cáo để kiểm tra bộ lọc.',
			 'FLAGGED', SYSDATETIME());

	IF NOT EXISTS (
		SELECT 1 FROM dbo.ArticleComment
		WHERE articleId = @approvedArticleId
			AND parentId IS NULL
			AND content = N'[SAMPLE] Bình luận đã được ẩn khi kiểm duyệt.'
	)
		INSERT INTO dbo.ArticleComment
			(articleId, parentId, userId, rating, content, status, createdAt)
		VALUES
			(@approvedArticleId, NULL, @operatorId, NULL,
			 N'[SAMPLE] Bình luận đã được ẩn khi kiểm duyệt.',
			 'HIDDEN', SYSDATETIME());

	IF NOT EXISTS (
		SELECT 1 FROM dbo.ArticleComment
		WHERE articleId = @approvedArticleId
			AND parentId IS NULL
			AND content = N'[SAMPLE] Có điểm đón tại bến xe không?'
	)
		INSERT INTO dbo.ArticleComment
			(articleId, parentId, userId, rating, content, status, createdAt)
		VALUES
			(@approvedArticleId, NULL, @operatorId, NULL,
			 N'[SAMPLE] Có điểm đón tại bến xe không?',
			 'VISIBLE', SYSDATETIME());

	DECLARE @manualQuestionId int = (
		SELECT TOP (1) commentId FROM dbo.ArticleComment
		WHERE articleId = @approvedArticleId
			AND parentId IS NULL
			AND content = N'[SAMPLE] Có điểm đón tại bến xe không?'
		ORDER BY commentId
	);
	IF @manualQuestionId IS NOT NULL AND NOT EXISTS (
		SELECT 1 FROM dbo.ArticleComment
		WHERE parentId = @manualQuestionId AND userId IS NOT NULL
	)
		INSERT INTO dbo.ArticleComment
			(articleId, parentId, userId, rating, content, status, createdAt)
		VALUES
			(@approvedArticleId, @manualQuestionId, @operatorId, NULL,
			 N'[SAMPLE] Điểm đón cụ thể được ghi trong thông tin khởi hành của từng tour.',
			 'VISIBLE', SYSDATETIME());
END;

COMMIT TRANSACTION;

SELECT N'DmPartner' AS entity, COUNT(*) AS sample_rows
FROM dbo.DmPartner WHERE LEFT(partnerName, 8) = N'[SAMPLE]'
UNION ALL
SELECT N'DmVehicle', COUNT(*)
FROM dbo.DmVehicle WHERE LEFT(vehicleName, 8) = N'[SAMPLE]'
UNION ALL
SELECT N'DmPlace', COUNT(*)
FROM dbo.DmPlace WHERE LEFT(placeName, 8) = N'[SAMPLE]'
UNION ALL
SELECT N'FormTemplate', COUNT(*)
FROM dbo.FormTemplate WHERE LEFT(templateName, 8) = N'[SAMPLE]'
UNION ALL
SELECT N'Faq', COUNT(*)
FROM dbo.Faq WHERE LEFT(question, 8) = N'[SAMPLE]'
UNION ALL
SELECT N'Article', COUNT(*)
FROM dbo.Article WHERE LEFT(title, 8) = N'[SAMPLE]'
UNION ALL
SELECT N'ArticleComment', COUNT(*)
FROM dbo.ArticleComment WHERE articleId = @approvedArticleId;
