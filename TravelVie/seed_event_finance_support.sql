/*
  Development-only examples for event operations, finance, and support.
  Safe to rerun: inserts missing [SAMPLE] records and never deletes data.
  Requires the test accounts and [TEST] tour bookings created by
  seed_tour_test_data.sql.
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

DECLARE @now datetime2(0) = SYSDATETIME();
DECLARE @adminId int = (
	SELECT userId FROM dbo.UserAccount
	WHERE email = 'test.admin@example.com'
);
DECLARE @operatorId int = (
	SELECT userId FROM dbo.UserAccount
	WHERE email = 'test.operator@example.com'
);
DECLARE @customer1Id int = (
	SELECT userId FROM dbo.UserAccount
	WHERE email = 'test.customer1@example.com'
);
DECLARE @customer2Id int = (
	SELECT userId FROM dbo.UserAccount
	WHERE email = 'test.customer2@example.com'
);
DECLARE @guideId int = (
	SELECT userId FROM dbo.UserAccount
	WHERE email = 'test.guide1@example.com'
);
DECLARE @venueId int = (
	SELECT MIN(placeId) FROM dbo.DmPlace
	WHERE placeName = N'[SAMPLE] Trung tâm sự kiện Tây Đô'
		AND placeType = 'VENUE' AND isHidden = 0
);
DECLARE @venuePartnerId int = (
	SELECT MIN(partnerId) FROM dbo.DmPartner
	WHERE partnerType = 'VENUE' AND isHidden = 0
);
DECLARE @hotelPartnerId int = (
	SELECT MIN(partnerId) FROM dbo.DmPartner
	WHERE partnerType = 'HOTEL' AND isHidden = 0
);
DECLARE @paidBookingId int = (
	SELECT TOP (1) b.bookingId
	FROM dbo.Booking b
	JOIN dbo.Departure d ON d.departureId = b.departureId
	JOIN dbo.Tour t ON t.tourId = d.tourId
	WHERE b.customerId = @customer1Id
		AND b.status = 'CONFIRMED'
		AND t.tourName LIKE N'[[]TEST]%'
	ORDER BY b.bookingId
);
DECLARE @pendingBookingId int = (
	SELECT TOP (1) b.bookingId
	FROM dbo.Booking b
	JOIN dbo.Departure d ON d.departureId = b.departureId
	JOIN dbo.Tour t ON t.tourId = d.tourId
	WHERE b.customerId = @customer2Id
		AND b.status = 'PENDING'
		AND t.tourName LIKE N'[[]TEST]%'
	ORDER BY b.bookingId
);
DECLARE @cancelledBookingId int = (
	SELECT TOP (1) b.bookingId
	FROM dbo.Booking b
	JOIN dbo.Departure d ON d.departureId = b.departureId
	JOIN dbo.Tour t ON t.tourId = d.tourId
	WHERE b.customerId = @customer2Id
		AND b.status = 'CANCELLED'
		AND t.tourName LIKE N'[[]TEST]%'
	ORDER BY b.bookingId
);

IF @adminId IS NULL OR @operatorId IS NULL
	OR @customer1Id IS NULL OR @customer2Id IS NULL OR @guideId IS NULL
	OR @venueId IS NULL OR @venuePartnerId IS NULL
	OR @hotelPartnerId IS NULL OR @paidBookingId IS NULL
	OR @pendingBookingId IS NULL OR @cancelledBookingId IS NULL
	THROW 50020, N'Cần chạy seed_tour_test_data.sql và có danh mục địa điểm/đối tác mẫu trước.', 1;

BEGIN TRANSACTION;

DECLARE @eventSeeds TABLE (
	code varchar(20) PRIMARY KEY,
	eventName nvarchar(200),
	eventType nvarchar(100),
	startAt datetime2(0),
	endAt datetime2(0),
	guestCount int,
	budgetLimit decimal(18,2),
	status varchar(20),
	reviewNote nvarchar(500),
	customerPublishedAt datetime2(0)
);

INSERT INTO @eventSeeds VALUES
	('DRAFT', N'[SAMPLE] Hội nghị khách hàng - bản nháp', N'Hội nghị',
		DATEADD(HOUR, 8, CAST(DATEADD(DAY, 30, CAST(@now AS date)) AS datetime2(0))),
		DATEADD(HOUR, 16, CAST(DATEADD(DAY, 30, CAST(@now AS date)) AS datetime2(0))),
		80, 45000000, 'DRAFT', NULL, NULL),
	('PENDING', N'[SAMPLE] Tiệc tất niên - chờ duyệt', N'Tiệc công ty',
		DATEADD(HOUR, 17, CAST(DATEADD(DAY, 35, CAST(@now AS date)) AS datetime2(0))),
		DATEADD(HOUR, 22, CAST(DATEADD(DAY, 35, CAST(@now AS date)) AS datetime2(0))),
		120, 80000000, 'PENDING', NULL, NULL),
	('REJECTED', N'[SAMPLE] Hội thảo cần chỉnh sửa', N'Hội thảo',
		DATEADD(HOUR, 8, CAST(DATEADD(DAY, 40, CAST(@now AS date)) AS datetime2(0))),
		DATEADD(HOUR, 16, CAST(DATEADD(DAY, 40, CAST(@now AS date)) AS datetime2(0))),
		60, 30000000, 'REJECTED', N'[SAMPLE] Cần cập nhật ngân sách và phương án dự phòng.', NULL),
	('APPROVED', N'[SAMPLE] Gặp mặt đối tác - đã duyệt', N'Gặp mặt',
		DATEADD(HOUR, 9, CAST(DATEADD(DAY, 45, CAST(@now AS date)) AS datetime2(0))),
		DATEADD(HOUR, 15, CAST(DATEADD(DAY, 45, CAST(@now AS date)) AS datetime2(0))),
		45, 25000000, 'APPROVED', NULL, @now),
	('PREPARING', N'[SAMPLE] Hội nghị miền Tây - đang chuẩn bị', N'Hội nghị',
		DATEADD(HOUR, 8, CAST(DATEADD(DAY, 7, CAST(@now AS date)) AS datetime2(0))),
		DATEADD(HOUR, 17, CAST(DATEADD(DAY, 7, CAST(@now AS date)) AS datetime2(0))),
		100, 65000000, 'PREPARING', NULL, @now),
	('RUNNING', N'[SAMPLE] Sự kiện đang diễn ra', N'Khai trương',
		DATEADD(HOUR, -1, @now), DATEADD(HOUR, 5, @now),
		35, 18000000, 'RUNNING', NULL, @now),
	('COMPLETED', N'[SAMPLE] Sự kiện đã hoàn thành', N'Teambuilding',
		DATEADD(HOUR, 8, CAST(DATEADD(DAY, -5, CAST(@now AS date)) AS datetime2(0))),
		DATEADD(HOUR, 17, CAST(DATEADD(DAY, -5, CAST(@now AS date)) AS datetime2(0))),
		70, 40000000, 'COMPLETED', NULL, DATEADD(DAY, -6, @now)),
	('CANCELLED', N'[SAMPLE] Sự kiện đã hủy', N'Gala',
		DATEADD(HOUR, 18, CAST(DATEADD(DAY, -10, CAST(@now AS date)) AS datetime2(0))),
		DATEADD(HOUR, 22, CAST(DATEADD(DAY, -10, CAST(@now AS date)) AS datetime2(0))),
		90, 50000000, 'CANCELLED', N'[SAMPLE] Hủy để kiểm tra bộ lọc trạng thái.', NULL);

INSERT INTO dbo.EventPlan
	(operatorId, placeId, eventName, eventType, startAt, endAt, guestCount,
	 budgetLimit, status, reviewerId, reviewNote, summaryNote,
	 customerPublishedAt)
SELECT @operatorId, @venueId, s.eventName, s.eventType, s.startAt, s.endAt,
	s.guestCount, s.budgetLimit, s.status,
	CASE WHEN s.status IN ('REJECTED', 'APPROVED', 'PREPARING',
		'RUNNING', 'COMPLETED', 'CANCELLED') THEN @adminId END,
	s.reviewNote, N'[SAMPLE] Bản ghi phục vụ kiểm thử luồng sự kiện.',
	s.customerPublishedAt
FROM @eventSeeds s
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.EventPlan e WHERE e.eventName = s.eventName
);

DECLARE @events TABLE (code varchar(20) PRIMARY KEY, eventId int);
INSERT INTO @events (code, eventId)
SELECT s.code, e.eventId
FROM @eventSeeds s
JOIN dbo.EventPlan e ON e.eventName = s.eventName;

DECLARE @preparingEventId int = (
	SELECT eventId FROM @events WHERE code = 'PREPARING'
);
DECLARE @approvedEventId int = (
	SELECT eventId FROM @events WHERE code = 'APPROVED'
);
DECLARE @runningEventId int = (
	SELECT eventId FROM @events WHERE code = 'RUNNING'
);
DECLARE @completedEventId int = (
	SELECT eventId FROM @events WHERE code = 'COMPLETED'
);

INSERT INTO dbo.EventCost
	(eventId, partnerId, placeId, itemName, amount, note, isSelected, confirmedAt)
SELECT @preparingEventId, @venuePartnerId, @venueId,
	N'[SAMPLE] Thuê hội trường', 18000000,
	N'[SAMPLE] Báo giá đã chọn, chờ xác nhận đối tác.', 1, NULL
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.EventCost
	WHERE eventId = @preparingEventId
		AND itemName = N'[SAMPLE] Thuê hội trường'
);

INSERT INTO dbo.EventCost
	(eventId, partnerId, placeId, itemName, amount, note, isSelected, confirmedAt)
SELECT @preparingEventId, @hotelPartnerId, NULL,
	N'[SAMPLE] Tiệc trà', 6500000,
	N'[SAMPLE] Báo giá chưa chọn để so sánh.', 0, NULL
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.EventCost
	WHERE eventId = @preparingEventId
		AND itemName = N'[SAMPLE] Tiệc trà'
);

INSERT INTO dbo.EventTask (eventId, assigneeId, title, startAt, endAt, status)
SELECT @preparingEventId, @guideId, N'[SAMPLE] Kiểm tra sơ đồ hội trường',
	DATEADD(HOUR, -3, (SELECT startAt FROM dbo.EventPlan WHERE eventId = @preparingEventId)),
	DATEADD(HOUR, -2, (SELECT startAt FROM dbo.EventPlan WHERE eventId = @preparingEventId)),
	'TODO'
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.EventTask
	WHERE eventId = @preparingEventId
		AND title = N'[SAMPLE] Kiểm tra sơ đồ hội trường'
);

INSERT INTO dbo.EventTask (eventId, assigneeId, title, startAt, endAt, status)
SELECT @preparingEventId, @operatorId, N'[SAMPLE] Xác nhận danh sách khách mời',
	DATEADD(HOUR, -2, (SELECT startAt FROM dbo.EventPlan WHERE eventId = @preparingEventId)),
	DATEADD(HOUR, -1, (SELECT startAt FROM dbo.EventPlan WHERE eventId = @preparingEventId)),
	'DOING'
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.EventTask
	WHERE eventId = @preparingEventId
		AND title = N'[SAMPLE] Xác nhận danh sách khách mời'
);

INSERT INTO dbo.EventTask (eventId, assigneeId, title, startAt, endAt, status)
SELECT @completedEventId, @guideId, N'[SAMPLE] Thu dọn sau sự kiện',
	DATEADD(HOUR, 17, CAST(DATEADD(DAY, -5, CAST(@now AS date)) AS datetime2(0))),
	DATEADD(HOUR, 18, CAST(DATEADD(DAY, -5, CAST(@now AS date)) AS datetime2(0))),
	'DONE'
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.EventTask
	WHERE eventId = @completedEventId
		AND title = N'[SAMPLE] Thu dọn sau sự kiện'
);

INSERT INTO dbo.EventIncident
	(eventId, reporterId, description, resolution, createdAt)
SELECT @runningEventId, @operatorId,
	N'[SAMPLE] Máy chiếu mất kết nối trong lúc chạy chương trình.',
	NULL, @now
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.EventIncident
	WHERE eventId = @runningEventId
		AND description = N'[SAMPLE] Máy chiếu mất kết nối trong lúc chạy chương trình.'
);

INSERT INTO dbo.EventIncident
	(eventId, reporterId, description, resolution, createdAt)
SELECT @runningEventId, @operatorId,
	N'[SAMPLE] Thiếu bảng tên tại khu vực đón khách.',
	N'[SAMPLE] Đã in bổ sung và bố trí tại sảnh.',
	DATEADD(MINUTE, -20, @now)
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.EventIncident
	WHERE eventId = @runningEventId
		AND description = N'[SAMPLE] Thiếu bảng tên tại khu vực đón khách.'
);

INSERT INTO dbo.EventCustomerAccess
	(eventId, userId, accessRole, accessStatus, invitedBy, invitedAt, acceptedAt)
SELECT @approvedEventId, @customer1Id, 'VIEWER', 'ACTIVE',
	@operatorId, DATEADD(DAY, -1, @now), @now
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.EventCustomerAccess
	WHERE eventId = @approvedEventId AND userId = @customer1Id
);

INSERT INTO dbo.EventCustomerAccess
	(eventId, userId, accessRole, accessStatus, invitedBy, invitedAt)
SELECT @preparingEventId, @customer2Id, 'VIEWER', 'INVITED',
	@operatorId, @now
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.EventCustomerAccess
	WHERE eventId = @preparingEventId AND userId = @customer2Id
);

INSERT INTO dbo.PartnerDebt (partnerId, eventId, amount, dueDate, note)
SELECT @hotelPartnerId, @preparingEventId, 6500000,
	DATEADD(DAY, 14, CAST(@now AS date)),
	N'[SAMPLE] Công nợ đối tác sự kiện, chưa thanh toán.'
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.PartnerDebt
	WHERE eventId = @preparingEventId
		AND note = N'[SAMPLE] Công nợ đối tác sự kiện, chưa thanh toán.'
);

DECLARE @eventDebtId int = (
	SELECT TOP (1) debtId FROM dbo.PartnerDebt
	WHERE eventId = @preparingEventId
		AND note = N'[SAMPLE] Công nợ đối tác sự kiện, chưa thanh toán.'
	ORDER BY debtId
);

IF NOT EXISTS (SELECT 1 FROM dbo.TaxRate
	WHERE taxName = N'[SAMPLE] Thuế GTGT 8%')
	INSERT INTO dbo.TaxRate (taxName, rate, isActive)
	VALUES (N'[SAMPLE] Thuế GTGT 8%', 8, 0);

INSERT INTO dbo.CashEntry
	(direction, entryType, status, amount, taxRate, payMethod, referenceCode,
	 bookingId, createdBy, note, entryAt)
SELECT 'IN', 'BOOKING', 'PAID', 3780000, 8, 'BANK_TRANSFER',
	'SAMPLE-SEED-BOOKING-PAID', @paidBookingId, @adminId,
	N'[SAMPLE] Thanh toán booking đã xác nhận.', DATEADD(DAY, -1, @now)
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.CashEntry
	WHERE referenceCode = 'SAMPLE-SEED-BOOKING-PAID'
);

INSERT INTO dbo.CashEntry
	(direction, entryType, status, amount, taxRate, payMethod, referenceCode,
	 bookingId, createdBy, note, entryAt)
SELECT 'IN', 'BOOKING', 'PENDING', 1890000, 8, 'BANK_TRANSFER',
	'SAMPLE-SEED-BOOKING-PENDING', @pendingBookingId, @adminId,
	N'[SAMPLE] Chuyển khoản đang chờ đối soát.', DATEADD(HOUR, -36, @now)
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.CashEntry
	WHERE referenceCode = 'SAMPLE-SEED-BOOKING-PENDING'
);

INSERT INTO dbo.CashEntry
	(direction, entryType, status, amount, taxRate, payMethod, referenceCode,
	 bookingId, createdBy, note, entryAt)
SELECT 'IN', 'BOOKING', 'FAILED', 1890000, 8, 'BANK_TRANSFER',
	'SAMPLE-SEED-BOOKING-FAILED', @pendingBookingId, @adminId,
	N'[SAMPLE] Giao dịch thử thất bại.', DATEADD(HOUR, -2, @now)
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.CashEntry
	WHERE referenceCode = 'SAMPLE-SEED-BOOKING-FAILED'
);

INSERT INTO dbo.CashEntry
	(direction, entryType, status, amount, taxRate, payMethod, referenceCode,
	 bookingId, createdBy, note, entryAt)
SELECT 'OUT', 'REFUND', 'PAID', 950000, 0, 'BANK_TRANSFER',
	'SAMPLE-SEED-BOOKING-REFUND', @cancelledBookingId, @adminId,
	N'[SAMPLE] Hoàn tiền cho booking đã hủy.', DATEADD(DAY, -2, @now)
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.CashEntry
	WHERE referenceCode = 'SAMPLE-SEED-BOOKING-REFUND'
);

INSERT INTO dbo.CashEntry
	(direction, entryType, status, amount, taxRate, payMethod, referenceCode,
	 debtId, eventId, createdBy, note, entryAt)
SELECT 'OUT', 'PARTNER', 'PAID', 2500000, 8, 'BANK_TRANSFER',
	'SAMPLE-SEED-PARTNER-PAYMENT', @eventDebtId, @preparingEventId, @adminId,
	N'[SAMPLE] Thanh toán một phần công nợ đối tác.', DATEADD(DAY, -1, @now)
WHERE @eventDebtId IS NOT NULL AND NOT EXISTS (
	SELECT 1 FROM dbo.CashEntry
	WHERE referenceCode = 'SAMPLE-SEED-PARTNER-PAYMENT'
);

INSERT INTO dbo.CashEntry
	(direction, entryType, status, amount, taxRate, payMethod, referenceCode,
	 eventId, createdBy, note, entryAt)
SELECT 'OUT', 'EVENT', 'PAID', 3200000, 8, 'CASH',
	'SAMPLE-SEED-EVENT-EXPENSE', @preparingEventId, @adminId,
	N'[SAMPLE] Chi phí thực tế cho sự kiện.', @now
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.CashEntry
	WHERE referenceCode = 'SAMPLE-SEED-EVENT-EXPENSE'
);

INSERT INTO dbo.CashEntry
	(direction, entryType, status, amount, taxRate, payMethod, referenceCode,
	 createdBy, note, entryAt)
SELECT 'OUT', 'TAX', 'PAID', 204000, 0, 'BANK_TRANSFER',
	'SAMPLE-SEED-TAX-PAYMENT', @adminId,
	N'[SAMPLE] Nộp thuế cho kỳ trước.',
	DATEADD(DAY, -1, CAST(DATEFROMPARTS(YEAR(@now), MONTH(@now), 1) AS datetime2(0)))
WHERE NOT EXISTS (
	SELECT 1 FROM dbo.CashEntry
	WHERE referenceCode = 'SAMPLE-SEED-TAX-PAYMENT'
);

DECLARE @contractTemplateId int = (
	SELECT TOP (1) templateId FROM dbo.FormTemplate
	WHERE templateType = 'CONTRACT' AND isActive = 1
	ORDER BY templateId
);
IF @contractTemplateId IS NOT NULL
	AND NOT EXISTS (
		SELECT 1 FROM dbo.BookingDocument
		WHERE documentCode = 'SAMPLE-SEED-CONTRACT-001'
	)
	INSERT INTO dbo.BookingDocument
		(bookingId, templateId, documentType, documentCode, content, status, issuedAt)
	VALUES
		(@paidBookingId, @contractTemplateId, 'CONTRACT',
		 'SAMPLE-SEED-CONTRACT-001',
		 N'[SAMPLE] Hợp đồng đã phát hành. Nội dung được lưu cố định tại thời điểm lập.',
		 'ISSUED', @now);

DECLARE @thisMonth date = DATEFROMPARTS(YEAR(@now), MONTH(@now), 1);
DECLARE @lastMonth date = DATEADD(MONTH, -1, @thisMonth);
IF NOT EXISTS (SELECT 1 FROM dbo.TaxDeclaration WHERE periodMonth = @lastMonth)
	INSERT INTO dbo.TaxDeclaration
		(periodMonth, outputTax, inputTax, status, filedAt, createdBy)
	VALUES (@lastMonth, 280000, 76000, 'FILED',
		DATEADD(DAY, -1, CAST(@thisMonth AS datetime2(0))), @adminId);
IF NOT EXISTS (SELECT 1 FROM dbo.TaxDeclaration WHERE periodMonth = @thisMonth)
	INSERT INTO dbo.TaxDeclaration
		(periodMonth, outputTax, inputTax, status, createdBy)
	VALUES (@thisMonth, 0, 0, 'DRAFT', @adminId);

DECLARE @supportOpenId int;
IF NOT EXISTS (
	SELECT 1 FROM dbo.SupportMessage
	WHERE content = N'[SAMPLE] Tôi muốn hỏi về giờ tập trung của tour.'
)
BEGIN
	INSERT INTO dbo.SupportRequest
		(requestType, customerId, assigneeId, status, createdAt)
	VALUES ('CHAT', @customer1Id, @operatorId, 'OPEN', DATEADD(MINUTE, -15, @now));
	SET @supportOpenId = SCOPE_IDENTITY();
	INSERT INTO dbo.SupportMessage
		(requestId, senderId, messageType, content, sentAt)
	VALUES
		(@supportOpenId, @customer1Id, 'TEXT',
		 N'[SAMPLE] Tôi muốn hỏi về giờ tập trung của tour.', DATEADD(MINUTE, -15, @now)),
		(@supportOpenId, @operatorId, 'TEXT',
		 N'[SAMPLE] Bạn vui lòng xem giờ đón trong chi tiết chuyến đi.', DATEADD(MINUTE, -12, @now));
END;

DECLARE @supportInProgressId int;
IF NOT EXISTS (
	SELECT 1 FROM dbo.SupportMessage
	WHERE content = N'[SAMPLE] Tôi cần hỗ trợ đổi thông tin hành khách.'
)
BEGIN
	INSERT INTO dbo.SupportRequest
		(requestType, customerId, assigneeId, status, createdAt)
	VALUES ('CHAT', @customer2Id, @operatorId, 'IN_PROGRESS', DATEADD(HOUR, -2, @now));
	SET @supportInProgressId = SCOPE_IDENTITY();
	INSERT INTO dbo.SupportMessage
		(requestId, senderId, messageType, content, sentAt)
	VALUES (@supportInProgressId, @customer2Id, 'TEXT',
		N'[SAMPLE] Tôi cần hỗ trợ đổi thông tin hành khách.', DATEADD(HOUR, -2, @now));
END;

DECLARE @supportClosedId int;
IF NOT EXISTS (
	SELECT 1 FROM dbo.SupportMessage
	WHERE content = N'[SAMPLE] Cảm ơn, vấn đề của tôi đã được giải quyết.'
)
BEGIN
	INSERT INTO dbo.SupportRequest
		(requestType, customerId, assigneeId, status, createdAt)
	VALUES ('CHAT', @customer1Id, @operatorId, 'CLOSED', DATEADD(DAY, -3, @now));
	SET @supportClosedId = SCOPE_IDENTITY();
	INSERT INTO dbo.SupportMessage
		(requestId, senderId, messageType, content, sentAt)
	VALUES (@supportClosedId, @customer1Id, 'TEXT',
		N'[SAMPLE] Cảm ơn, vấn đề của tôi đã được giải quyết.', DATEADD(DAY, -3, @now));
END;

COMMIT TRANSACTION;

SELECT N'EventPlan' AS entity, COUNT(*) AS sample_rows
FROM dbo.EventPlan WHERE LEFT(eventName, 8) = N'[SAMPLE]'
UNION ALL SELECT N'EventTask', COUNT(*)
FROM dbo.EventTask WHERE LEFT(title, 8) = N'[SAMPLE]'
UNION ALL SELECT N'EventCost', COUNT(*)
FROM dbo.EventCost WHERE LEFT(itemName, 8) = N'[SAMPLE]'
UNION ALL SELECT N'EventIncident', COUNT(*)
FROM dbo.EventIncident WHERE LEFT(description, 8) = N'[SAMPLE]'
UNION ALL SELECT N'PartnerDebt', COUNT(*)
FROM dbo.PartnerDebt WHERE note LIKE N'[[]SAMPLE]%'
UNION ALL SELECT N'CashEntry', COUNT(*)
FROM dbo.CashEntry WHERE referenceCode LIKE 'SAMPLE-SEED-%'
UNION ALL SELECT N'SupportRequest', COUNT(*)
FROM dbo.SupportRequest r
WHERE EXISTS (SELECT 1 FROM dbo.SupportMessage m
	WHERE m.requestId = r.requestId AND m.content LIKE N'[[]SAMPLE]%')
UNION ALL SELECT N'BookingDocument', COUNT(*)
FROM dbo.BookingDocument WHERE documentCode LIKE 'SAMPLE-SEED-%'
UNION ALL SELECT N'TaxRate', COUNT(*)
FROM dbo.TaxRate WHERE taxName LIKE N'[[]SAMPLE]%'
UNION ALL SELECT N'TaxDeclaration', COUNT(*)
FROM dbo.TaxDeclaration WHERE createdBy = @adminId;
