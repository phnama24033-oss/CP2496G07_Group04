/* ============================================================================
   DỮ LIỆU KIỂM TRA MODULE TOUR - chỉ dùng cho máy phát triển

   - Mọi tour, xe, địa điểm được tạo có tiền tố [TEST].
   - Chạy lại lúc nào cũng được: script xóa toàn bộ dữ liệu [TEST] cũ (kể cả đơn,
     check-in... phát sinh trên các tour đó) rồi tạo lại với giờ mới. Các chuyến
     đang chạy tính giờ theo lúc chạy script nên cần chạy lại trước mỗi lần thử.
   - Chỉ muốn xóa: đặt @chiXoa = 1.
   - Cần các tài khoản test.*@example.com có sẵn.
   ============================================================================ */
SET NOCOUNT ON; SET XACT_ABORT ON; SET QUOTED_IDENTIFIER ON; SET ANSI_NULLS ON;
/* Dọn bảng tạm của lần chạy trước để chạy lại được trong cùng một cửa sổ SSMS */
DROP TABLE IF EXISTS #oldTour, #oldDep, #oldBook, #oldReq, #oldDebt, #P, #T, #TID, #D, #DID, #RS, #RS2, #G, #B, #BID;
GO
DECLARE @chiXoa bit = 0;
DECLARE @now datetime2(0) = DATEADD(MINUTE, DATEDIFF(MINUTE, '20260101', SYSDATETIME()), '20260101');
DECLARE @today date = @now;

DECLARE @opA int = (SELECT userId FROM dbo.UserAccount WHERE email = 'test.operator@example.com');
DECLARE @opB int = (SELECT userId FROM dbo.UserAccount WHERE email = 'test.creator@example.com');
DECLARE @admin int = (SELECT userId FROM dbo.UserAccount WHERE email = 'test.admin@example.com');
DECLARE @k1 int = (SELECT userId FROM dbo.UserAccount WHERE email = 'test.customer1@example.com');
DECLARE @k2 int = (SELECT userId FROM dbo.UserAccount WHERE email = 'test.customer2@example.com');
DECLARE @hash varchar(255) = (SELECT passwordHash FROM dbo.UserAccount WHERE email = 'test.guide1@example.com');
IF @opA IS NULL OR @opB IS NULL OR @admin IS NULL OR @k1 IS NULL OR @k2 IS NULL OR @hash IS NULL
	THROW 50010, N'Thiếu tài khoản test.*@example.com. Hãy tạo tài khoản kiểm tra trước.', 1;

BEGIN TRANSACTION;

/* ---------- 1. Xóa dữ liệu [TEST] cũ ---------- */
SELECT tourId INTO #oldTour FROM dbo.Tour WHERE tourName LIKE N'[[]TEST]%';
SELECT departureId INTO #oldDep FROM dbo.Departure WHERE tourId IN (SELECT tourId FROM #oldTour);
SELECT bookingId INTO #oldBook FROM dbo.Booking WHERE departureId IN (SELECT departureId FROM #oldDep);
SELECT requestId INTO #oldReq FROM dbo.SosAlert WHERE departureId IN (SELECT departureId FROM #oldDep);
SELECT debtId INTO #oldDebt FROM dbo.PartnerDebt WHERE departureId IN (SELECT departureId FROM #oldDep);
DELETE FROM dbo.Attendance WHERE passengerId IN (SELECT passengerId FROM dbo.Passenger WHERE bookingId IN (SELECT bookingId FROM #oldBook));
DELETE FROM dbo.TourReview WHERE bookingId IN (SELECT bookingId FROM #oldBook);
DELETE FROM dbo.BookingDocument WHERE bookingId IN (SELECT bookingId FROM #oldBook);
DELETE FROM dbo.CashEntry WHERE bookingId IN (SELECT bookingId FROM #oldBook)
	OR departureId IN (SELECT departureId FROM #oldDep) OR debtId IN (SELECT debtId FROM #oldDebt);
DELETE FROM dbo.PartnerDebt WHERE debtId IN (SELECT debtId FROM #oldDebt);
DELETE FROM dbo.Passenger WHERE bookingId IN (SELECT bookingId FROM #oldBook);
DELETE FROM dbo.Booking WHERE bookingId IN (SELECT bookingId FROM #oldBook);
DELETE FROM dbo.SosAlert WHERE departureId IN (SELECT departureId FROM #oldDep);
DELETE FROM dbo.SupportMessage WHERE requestId IN (SELECT requestId FROM #oldReq);
DELETE FROM dbo.SupportRequest WHERE requestId IN (SELECT requestId FROM #oldReq);
DELETE FROM dbo.ShareLink WHERE departureId IN (SELECT departureId FROM #oldDep);
DELETE FROM dbo.Notification WHERE departureId IN (SELECT departureId FROM #oldDep);
DELETE FROM dbo.StopCheckin WHERE departureId IN (SELECT departureId FROM #oldDep);
DELETE FROM dbo.TripLocation WHERE departureId IN (SELECT departureId FROM #oldDep);
DELETE FROM dbo.TripAssignment WHERE departureId IN (SELECT departureId FROM #oldDep);
DELETE FROM dbo.Departure WHERE departureId IN (SELECT departureId FROM #oldDep);
DELETE FROM dbo.CancelPolicy WHERE tourId IN (SELECT tourId FROM #oldTour);
DELETE FROM dbo.TourStop WHERE tourId IN (SELECT tourId FROM #oldTour);
DELETE FROM dbo.TourDay WHERE tourId IN (SELECT tourId FROM #oldTour);
DELETE FROM dbo.ArticleTour WHERE tourId IN (SELECT tourId FROM #oldTour);
DELETE FROM dbo.Tour WHERE tourId IN (SELECT tourId FROM #oldTour);
DELETE v FROM dbo.DmVehicle v WHERE v.vehicleName LIKE N'[[]TEST]%'
	AND NOT EXISTS (SELECT 1 FROM dbo.Departure d WHERE d.vehicleId = v.vehicleId);
DELETE p FROM dbo.DmPlace p WHERE p.placeName LIKE N'[[]TEST]%'
	AND NOT EXISTS (SELECT 1 FROM dbo.TourStop s WHERE s.placeId = p.placeId);

IF @chiXoa = 1
BEGIN
	COMMIT;
	PRINT N'Đã xóa dữ liệu [TEST].';
	RETURN;
END;

/* ---------- 2. Thêm hướng dẫn viên, xe, địa điểm ---------- */
INSERT INTO dbo.UserAccount (roleName, fullName, email, phone, passwordHash, failedCount, status, createdAt)
SELECT 'GUIDE', v.fullName, v.email, v.phone, @hash, 0, v.status, SYSDATETIME()
FROM (VALUES
	(N'Test Hướng Dẫn 3', 'test.guide3@example.com', '0900000013', 'ACTIVE'),
	(N'Test Hướng Dẫn 4', 'test.guide4@example.com', '0900000014', 'ACTIVE'),
	(N'Test Hướng Dẫn 5', 'test.guide5@example.com', '0900000015', 'ACTIVE'),
	(N'Test Hướng Dẫn 6', 'test.guide6@example.com', '0900000016', 'ACTIVE'),
	(N'Test Hướng Dẫn 7', 'test.guide7@example.com', '0900000017', 'ACTIVE'),
	(N'Test Hướng Dẫn 8', 'test.guide8@example.com', '0900000018', 'ACTIVE'),
	(N'Test Hướng Dẫn 9', 'test.guide9@example.com', '0900000019', 'ACTIVE'),
	(N'Test Hướng Dẫn 10 (bị khóa)', 'test.guide10@example.com', '0900000020', 'LOCKED')
) v (fullName, email, phone, status)
WHERE NOT EXISTS (SELECT 1 FROM dbo.UserAccount u WHERE u.email = v.email OR u.phone = v.phone);

DECLARE @partner int = (SELECT MIN(partnerId) FROM dbo.DmPartner WHERE partnerType = 'VEHICLE');
INSERT INTO dbo.DmVehicle (partnerId, vehicleName, plateNumber, seatCount, priority, isHidden)
SELECT @partner, N'[TEST] Xe ' + CAST(n AS nvarchar(2)) + CASE WHEN n = 11 THEN N' (đã ẩn)' ELSE N'' END,
	'TEST-' + RIGHT('0' + CAST(n AS varchar(2)), 2), CASE WHEN n % 2 = 0 THEN 29 ELSE 16 END, 3,
	CASE WHEN n = 11 THEN 1 ELSE 0 END
FROM (VALUES (1),(2),(3),(4),(5),(6),(7),(8),(9),(10),(11)) x (n)
WHERE NOT EXISTS (SELECT 1 FROM dbo.DmVehicle v WHERE v.plateNumber = 'TEST-' + RIGHT('0' + CAST(n AS varchar(2)), 2));

INSERT INTO dbo.DmPlace (placeType, placeName, province, country, address, latitude, longitude, priority, isHidden)
SELECT v.* FROM (VALUES ('ATTRACTION', N'[TEST] Địa điểm đã bị ẩn', N'Cần Thơ', N'Việt Nam', CAST(NULL AS nvarchar(255)), 10.020000, 105.760000, 3, 1),
	('ATTRACTION', N'[TEST] Chùa Dơi có tên rất dài để kiểm tra hiển thị trên bảng và trên điện thoại', N'Sóc Trăng', N'Việt Nam', N'Văn Ngọc Chính, Phường 3', 9.584000, 105.975000, 3, 0)) v (loai, ten, tinh, nuoc, diaChi, lat, lng, uuTien, an)
WHERE NOT EXISTS (SELECT 1 FROM dbo.DmPlace p WHERE p.placeName = v.ten);

SELECT ROW_NUMBER() OVER (ORDER BY placeId) no, placeId + 0 AS placeId, latitude lat, longitude lng INTO #P
FROM dbo.DmPlace WHERE placeName NOT LIKE N'[[]TEST]%' AND isHidden = 0;
IF (SELECT COUNT(*) FROM #P) < 5 THROW 50011, N'Cần ít nhất 5 địa điểm đang hiện.', 1;
INSERT INTO #P SELECT 90, placeId, latitude, longitude FROM dbo.DmPlace WHERE placeName = N'[TEST] Địa điểm đã bị ẩn';
INSERT INTO #P SELECT 91, placeId, latitude, longitude FROM dbo.DmPlace WHERE placeName LIKE N'[[]TEST] Chùa Dơi%';

/* ---------- 3. Tour đủ mọi trạng thái ---------- */
CREATE TABLE #T (code varchar(10) PRIMARY KEY, creatorId int, tourType varchar(10), tourName nvarchar(200),
	days int, price decimal(18,2), status varchar(20), pending varchar(10), note nvarchar(500), lich char(1));
/* lich: C = lịch trình chuẩn, H = có địa điểm bị ẩn, 0 = chưa có, R = theo giờ hiện tại */
INSERT INTO #T VALUES
	('T1', @opA, 'GROUP', N'[TEST] Miền Tây sông nước 2 ngày 1 đêm', 2, 1890000, 'APPROVED', NULL, NULL, 'C'),
	('T2', @opA, 'GROUP', N'[TEST] Nháp chưa có lịch trình', 1, 990000, 'DRAFT', NULL, NULL, '0'),
	('T3', @opA, 'GROUP', N'[TEST] Nháp đủ lịch trình, gửi duyệt được', 2, 1290000, 'DRAFT', NULL, NULL, 'C'),
	('T4', @opA, 'GROUP', N'[TEST] Đang chờ quản trị viên duyệt', 1, 850000, 'PENDING', NULL, NULL, 'C'),
	('T5', @opA, 'GROUP', N'[TEST] Bị từ chối, cần sửa', 2, 1590000, 'REJECTED', NULL, N'Lịch trình ngày 2 còn sơ sài, cần bổ sung giờ và địa điểm ăn trưa.', 'C'),
	('T6', @opA, 'GROUP', N'[TEST] Đang tạm dừng nhưng còn chuyến đã mở', 1, 790000, 'PAUSED', NULL, NULL, 'C'),
	('T7', @opA, 'GROUP', N'[TEST] Bị quản trị viên đình chỉ', 1, 790000, 'SUSPENDED', NULL, N'Bị phản ánh về chất lượng xe, tạm đình chỉ để kiểm tra.', 'C'),
	('T8', @opA, 'GROUP', N'[TEST] Có đơn, đang xin tạm dừng', 1, 950000, 'APPROVED', 'PAUSE', NULL, 'C'),
	('T9', @opA, 'GROUP', N'[TEST] Đang xin xóa', 1, 650000, 'APPROVED', 'DELETE', NULL, 'C'),
	('T10', @opA, 'GROUP', N'[TEST] Đã xóa mềm, không được hiện', 1, 650000, 'DELETED', NULL, NULL, 'C'),
	('T11', @opA, 'GROUP', N'[TEST] Khám phá Cần Thơ - Sóc Trăng - Bạc Liêu - Cà Mau mùa nước nổi dành cho gia đình có trẻ nhỏ và người cao tuổi khởi hành cuối tuần', 2, 123456789, 'APPROVED', NULL, NULL, 'C'),
	('T12', @opA, 'GROUP', N'[TEST] Có địa điểm vừa bị ẩn', 1, 890000, 'APPROVED', NULL, NULL, 'H'),
	('T13', @opA, 'FAMILY', N'[TEST] Tour gia đình chưa mở chuyến', 1, 2500000, 'APPROVED', NULL, NULL, 'C'),
	('TB', @opB, 'GROUP', N'[TEST] Tour của người tạo khác', 2, 1700000, 'APPROVED', NULL, NULL, 'C'),
	('R1', @opA, 'GROUP', N'[TEST] Đang chạy: đúng giờ, có GPS', 1, 900000, 'APPROVED', NULL, NULL, 'R'),
	('R2', @opA, 'GROUP', N'[TEST] Đang chạy: quá giờ 12 phút', 1, 900000, 'APPROVED', NULL, NULL, 'R'),
	('R3', @opA, 'GROUP', N'[TEST] Đang chạy: quá giờ 45 phút', 1, 900000, 'APPROVED', NULL, NULL, 'R'),
	('R4', @opA, 'GROUP', N'[TEST] Đang chạy: có điểm trễ, mất GPS 20 phút', 1, 900000, 'APPROVED', NULL, NULL, 'R'),
	('R5', @opB, 'GROUP', N'[TEST] Đang chạy: đã đi hết điểm, không có GPS', 1, 900000, 'APPROVED', NULL, NULL, 'R'),
	('R6', @opA, 'GROUP', N'[TEST] Đang chạy: điểm kế tiếp là ngày mai', 2, 900000, 'APPROVED', NULL, NULL, 'R'),
	('R7', @opA, 'GROUP', N'[TEST] Đang chạy: xe đứng yên', 1, 900000, 'APPROVED', NULL, NULL, 'R');

CREATE TABLE #TID (code varchar(10) PRIMARY KEY, tourId int);
DECLARE @category int = (SELECT MIN(categoryId) FROM dbo.DmCategory WHERE isHidden = 0);
MERGE dbo.Tour t USING #T s ON 1 = 0
WHEN NOT MATCHED THEN INSERT (tourType, categoryId, creatorId, tourName, description, durationDays, basePrice, status,
		pendingAction, reviewerId, reviewNote, reviewedAt, createdAt)
	VALUES (s.tourType, @category, s.creatorId, s.tourName, N'Dữ liệu kiểm tra. Tham quan chợ nổi, thưởng thức đặc sản và nghỉ tại trung tâm Cần Thơ.',
		s.days, s.price, s.status, s.pending,
		CASE WHEN s.status IN ('DRAFT', 'PENDING') THEN NULL ELSE @admin END, s.note,
		CASE WHEN s.status IN ('DRAFT', 'PENDING') THEN NULL ELSE DATEADD(DAY, -2, @now) END, DATEADD(DAY, -160, @now))
OUTPUT s.code, inserted.tourId INTO #TID;

/* Lịch trình chuẩn, 2 ngày hoặc chỉ lấy ngày 1 */
INSERT INTO dbo.TourDay (tourId, dayNumber, title, content)
SELECT i.tourId, d.n, N'Ngày ' + CAST(d.n AS nvarchar(2)) + CASE d.n WHEN 1 THEN N' - Trung tâm Cần Thơ' ELSE N' - Miệt vườn' END, N'Tham quan theo lịch trình.'
FROM #T t JOIN #TID i ON i.code = t.code JOIN (VALUES (1),(2)) d (n) ON d.n <= t.days WHERE t.lich IN ('C', 'H');
INSERT INTO dbo.TourStop (tourId, dayNumber, placeId, stopOrder, plannedTime, activity)
SELECT i.tourId, s.d, p.placeId, s.o, s.gio, s.viec
FROM #T t JOIN #TID i ON i.code = t.code
JOIN (VALUES (1, 1, '08:00', 1, N'Tập trung, tham quan'), (1, 2, '11:30', 5, N'Ăn trưa'), (1, 3, '15:00', 3, N'Nhận phòng'),
	(2, 1, '08:00', 2, N'Tham quan miệt vườn'), (2, 2, '11:00', 4, N'Tổng kết')) s (d, o, gio, cho, viec) ON s.d <= t.days
JOIN #P p ON p.no = CASE WHEN t.lich = 'H' AND s.o = 2 THEN 90 WHEN t.code = 'T11' AND s.o = 2 THEN 91 ELSE s.cho END
WHERE t.lich IN ('C', 'H');
INSERT INTO dbo.CancelPolicy (tourId, minDays, refundRate)
SELECT i.tourId, v.d, v.r FROM #TID i CROSS JOIN (VALUES (10, 100), (5, 50), (0, 0)) v (d, r) WHERE i.code = 'T1';

/* Lịch trình của chuyến đang chạy: số phút so với lúc chạy script */
CREATE TABLE #RS (code varchar(10), phut int, cho int, tre int NULL);	/* tre: số phút trễ khi check-in, NULL = chưa đến */
DECLARE @mai int = DATEDIFF(MINUTE, @now, DATEADD(HOUR, 8, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))));
INSERT INTO #RS VALUES
	('R1', -120, 1, 0), ('R1', -30, 5, 2), ('R1', 45, 2, NULL), ('R1', 150, 3, NULL),
	('R2', -120, 1, 3), ('R2', -12, 5, NULL), ('R2', 90, 2, NULL),
	('R3', -150, 1, 0), ('R3', -45, 5, NULL), ('R3', 60, 2, NULL),
	('R4', -160, 1, 5), ('R4', -60, 5, 25), ('R4', 40, 2, NULL),
	('R5', -150, 1, 0), ('R5', -90, 5, 4), ('R5', -30, 3, 12),
	('R6', -150, 1, 0), ('R6', -60, 5, 6), ('R6', @mai, 2, NULL), ('R6', @mai + 180, 4, NULL),
	('R7', -100, 1, 0), ('R7', 30, 91, NULL), ('R7', 120, 3, NULL);
DECLARE @batDau datetime2(0) = DATEADD(MINUTE, -180, @now);
SELECT code, phut, cho, tre, DATEADD(MINUTE, phut, @now) luc,
	DATEDIFF(DAY, @batDau, DATEADD(MINUTE, phut, @now)) + 1 ngay,
	ROW_NUMBER() OVER (PARTITION BY code, DATEDIFF(DAY, @batDau, DATEADD(MINUTE, phut, @now)) ORDER BY phut) thuTu
INTO #RS2 FROM #RS;
INSERT INTO dbo.TourDay (tourId, dayNumber, title, content)
SELECT DISTINCT i.tourId, d.n, N'Ngày ' + CAST(d.n AS nvarchar(2)), N'Lịch trình theo giờ chạy script.'
FROM #TID i JOIN (SELECT code, MAX(ngay) m FROM #RS2 GROUP BY code) r ON r.code = i.code
JOIN (VALUES (1),(2),(3)) d (n) ON d.n <= r.m;
INSERT INTO dbo.TourStop (tourId, dayNumber, placeId, stopOrder, plannedTime, activity)
SELECT i.tourId, r.ngay, p.placeId, r.thuTu, CAST(r.luc AS time(0)), N'Điểm dừng ' + CAST(r.thuTu AS nvarchar(2))
FROM #RS2 r JOIN #TID i ON i.code = r.code JOIN #P p ON p.no = r.cho;
UPDATE t SET durationDays = x.m FROM dbo.Tour t JOIN #TID i ON i.tourId = t.tourId
JOIN (SELECT code, MAX(ngay) m FROM #RS2 GROUP BY code) x ON x.code = i.code;

/* ---------- 4. Chuyến khởi hành ---------- */
CREATE TABLE #D (code varchar(10) PRIMARY KEY, tour varchar(10), xe int, startAt datetime2(0), endAt datetime2(0), ghe int,
	status varchar(20), finishedAt datetime2(0), lyDo nvarchar(500), hdv int, tre int);
INSERT INTO #D
SELECT 'D' + code, code, CAST(RIGHT(code, 1) AS int), @batDau,
	CASE code WHEN 'R6' THEN DATEADD(HOUR, 17, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))) ELSE DATEADD(HOUR, 8, @now) END,
	16, 'RUNNING', NULL, NULL, CASE code WHEN 'R1' THEN 3 WHEN 'R2' THEN 1 WHEN 'R3' THEN 2 ELSE CAST(RIGHT(code, 1) AS int) END, NULL
FROM #T WHERE lich = 'R';
/* Sắp tới: ngày bắt đầu tính từ hôm nay, khởi hành 07:00, về 17:00 */
INSERT INTO #D
SELECT v.code, v.tour, v.xe, DATEADD(HOUR, 7, CAST(DATEADD(DAY, v.ngay, @today) AS datetime2(0))),
	DATEADD(HOUR, 17, CAST(DATEADD(DAY, v.ngay + t.days - 1, @today) AS datetime2(0))), v.ghe, v.tt, NULL, v.lyDo, v.hdv, NULL
FROM (VALUES
	('S1', 'T1', 10, 3, 29, 'SCHEDULED', NULL, 1), ('S4', 'T1', 8, 4, 29, 'SCHEDULED', NULL, NULL),
	('SB', 'TB', 9, 4, 16, 'SCHEDULED', NULL, 3), ('S5', 'T1', 10, 8, 2, 'SCHEDULED', NULL, 2),
	('S6', 'T1', 8, 12, 29, 'SCHEDULED', NULL, 1), ('S7', 'T1', 10, 1, 16, 'SCHEDULED', NULL, 2),
	('S8', 'T1', 9, 35, 16, 'SCHEDULED', NULL, NULL), ('S9', 'T8', 8, 15, 16, 'SCHEDULED', NULL, 5),
	('S10', 'T6', 9, 18, 16, 'SCHEDULED', NULL, 6), ('S11', 'T11', 8, 25, 29, 'SCHEDULED', NULL, NULL),
	('C1', 'T1', 9, 6, 16, 'CANCELLED', N'Không đủ số khách tối thiểu để khởi hành.', 4)
) v (code, tour, xe, ngay, ghe, tt, lyDo, hdv) JOIN #T t ON t.code = v.tour;
INSERT INTO #D VALUES
	('S2', 'T8', 8, DATEADD(MINUTE, 90, @now), DATEADD(HOUR, 10, @now), 16, 'SCHEDULED', NULL, NULL, 8, NULL),
	('S3', 'T8', 9, DATEADD(MINUTE, -60, @now), DATEADD(HOUR, 9, @now), 16, 'SCHEDULED', NULL, NULL, 9, NULL);
/* Đã kết thúc: số ngày trước đây */
INSERT INTO #D
SELECT v.code, v.tour, 10, DATEADD(HOUR, 7, CAST(DATEADD(DAY, -v.truoc - 1, @today) AS datetime2(0))),
	DATEADD(HOUR, 17, CAST(DATEADD(DAY, -v.truoc, @today) AS datetime2(0))), 20, v.tt,
	CASE WHEN v.code IN ('F8', 'C2') THEN NULL ELSE DATEADD(DAY, -v.truoc, @now) END, v.lyDo, v.hdv, v.tre
FROM (VALUES
	('F1', 'T1', 3, 'FINISHED', NULL, 1, 15), ('F2', 'T1', 10, 'FINISHED', NULL, 2, 30),
	('F3', 'T1', 20, 'FINISHED', NULL, 2, 5), ('F9', 'TB', 55, 'FINISHED', NULL, 3, 8),
	('F4', 'T1', 89, 'FINISHED', NULL, 1, 4), ('F5', 'T1', 91, 'FINISHED', NULL, 1, 12),
	('F8', 'T1', 95, 'FINISHED', NULL, 4, 2), ('C2', 'T1', 100, 'CANCELLED', N'Dừng giữa chừng vì bão.', 4, 6),
	('F7', 'T1', 120, 'FINISHED', NULL, 5, 9), ('F10', 'T1', 150, 'FINISHED', NULL, 6, 20)
) v (code, tour, truoc, tt, lyDo, hdv, tre);

/* GPS chỉ ghi được khi chuyến RUNNING nên chuyến cũ tạm để RUNNING, đổi lại ở bước 6 */
CREATE TABLE #DID (code varchar(10) PRIMARY KEY, departureId int);
MERGE dbo.Departure t USING (SELECT d.*, i.tourId, x.vehicleId, tr.price FROM #D d JOIN #TID i ON i.code = d.tour JOIN #T tr ON tr.code = d.tour
	JOIN dbo.DmVehicle x ON x.plateNumber = 'TEST-' + RIGHT('0' + CAST(d.xe AS varchar(2)), 2)) s ON 1 = 0
WHEN NOT MATCHED THEN INSERT (tourId, vehicleId, startAt, endAt, adultPrice, childRate, seatCount, meetingPoint, driverName, driverPhone, status, cancelReason, startedAt)
	VALUES (s.tourId, s.vehicleId, s.startAt, s.endAt, s.price, 70, s.ghe, N'Công viên Lưu Hữu Phước, Cần Thơ',
		N'Tài xế Test ' + CAST(s.xe AS nvarchar(2)), '09010000' + RIGHT('0' + CAST(s.xe AS varchar(2)), 2),
		CASE WHEN s.tre IS NOT NULL THEN 'RUNNING' ELSE s.status END, s.lyDo,
		CASE WHEN s.status = 'RUNNING' OR s.tre IS NOT NULL THEN s.startAt END)
OUTPUT s.code, inserted.departureId INTO #DID;

INSERT INTO dbo.TripAssignment (departureId, userId, duty, commission)
SELECT i.departureId, u.userId, 'GUIDE', CASE WHEN d.status = 'FINISHED' THEN 300000 ELSE 0 END
FROM #D d JOIN #DID i ON i.code = d.code JOIN dbo.UserAccount u ON u.email = 'test.guide' + CAST(d.hdv AS varchar(2)) + '@example.com';
INSERT INTO dbo.TripAssignment (departureId, userId, duty, commission)
SELECT i.departureId, u.userId, v.duty, 0 FROM (VALUES ('S6', 'test.guide4@example.com', 'GUIDE'), ('S6', 'test.creator@example.com', 'STAFF')) v (code, email, duty)
JOIN #DID i ON i.code = v.code JOIN dbo.UserAccount u ON u.email = v.email;

/* ---------- 5. Đơn đặt và hành khách ---------- */
CREATE TABLE #B (code varchar(10) PRIMARY KEY, chuyen varchar(10), khach int, lon int, nho int, status varchar(20), ghiChu nvarchar(500));
INSERT INTO #B VALUES
	('B1', 'DR1', @k1, 2, 1, 'CONFIRMED', NULL), ('B2', 'DR1', @k2, 1, 0, 'CANCELLED', N'Khách bận việc riêng.'),
	('B3', 'DR2', @k1, 2, 0, 'CONFIRMED', NULL), ('B4', 'DR3', @k2, 3, 1, 'CONFIRMED', NULL),
	('B5', 'DR4', @k1, 2, 0, 'CONFIRMED', NULL), ('B6', 'DR5', @k2, 2, 0, 'CONFIRMED', NULL),
	('B7', 'DR6', @k2, 1, 1, 'CONFIRMED', NULL), ('B8', 'DR7', @k1, 1, 0, 'CONFIRMED', NULL),
	('B10', 'S1', @k1, 2, 1, 'CONFIRMED', NULL), ('B11', 'S1', @k2, 2, 0, 'HOLDING', NULL),
	('B12', 'S1', @k2, 1, 0, 'PENDING', NULL), ('B13', 'S1', @k1, 4, 0, 'REQUESTED', NULL),
	('B14', 'S1', @k2, 1, 0, 'REJECTED', N'Thông tin hành khách chưa đủ.'), ('B15', 'S1', @k1, 1, 0, 'EXPIRED', N'Hết hạn giữ chỗ'),
	('B16', 'S1', @k2, 2, 0, 'CANCELLED', N'Khách đổi lịch.'),
	('B17', 'S5', @k1, 2, 0, 'CONFIRMED', NULL), ('B18', 'S2', @k2, 2, 0, 'CONFIRMED', NULL),
	('B19', 'S3', @k1, 1, 0, 'CONFIRMED', NULL), ('B20', 'S9', @k1, 3, 0, 'CONFIRMED', NULL),
	('B21', 'SB', @k2, 5, 2, 'CONFIRMED', NULL), ('B22', 'S7', @k2, 2, 0, 'CONFIRMED', NULL),
	('B23', 'C1', @k1, 2, 0, 'CANCELLED', N'Chuyến bị hủy: không đủ số khách tối thiểu.'),
	('B30', 'F1', @k1, 2, 1, 'CONFIRMED', NULL), ('B31', 'F1', @k2, 3, 0, 'CONFIRMED', NULL),
	('B32', 'F2', @k1, 4, 2, 'CONFIRMED', NULL), ('B33', 'F3', @k2, 1, 0, 'CONFIRMED', NULL),
	('B34', 'F4', @k1, 6, 0, 'CONFIRMED', NULL), ('B35', 'F5', @k2, 2, 2, 'CONFIRMED', NULL),
	('B36', 'F7', @k1, 2, 0, 'CONFIRMED', NULL), ('B37', 'F9', @k2, 8, 1, 'CONFIRMED', NULL),
	('B38', 'F10', @k1, 3, 0, 'CONFIRMED', NULL), ('B39', 'C2', @k2, 2, 0, 'CANCELLED', N'Chuyến dừng vì bão.');
CREATE TABLE #BID (code varchar(10) PRIMARY KEY, bookingId int);
MERGE dbo.Booking t USING (SELECT b.*, i.departureId, d.startAt, tr.price, u.fullName, u.phone, u.email FROM #B b JOIN #DID i ON i.code = b.chuyen
	JOIN #D d ON d.code = b.chuyen JOIN #T tr ON tr.code = d.tour JOIN dbo.UserAccount u ON u.userId = b.khach) s ON 1 = 0
WHEN NOT MATCHED THEN INSERT (departureId, customerId, createdBy, contactName, contactPhone, contactEmail, adultCount, childCount,
		insuranceFee, totalAmount, status, priority, holdUntil, statusNote, cancelledAt, createdAt)
	VALUES (s.departureId, s.khach, s.khach, s.fullName, s.phone, s.email, s.lon, s.nho, 0, s.price * s.lon + s.price * 0.7 * s.nho, s.status, 3,
		CASE s.status WHEN 'HOLDING' THEN DATEADD(DAY, 7, @now) WHEN 'EXPIRED' THEN DATEADD(DAY, -1, @now) END, s.ghiChu,
		CASE s.status WHEN 'CANCELLED' THEN CASE WHEN s.startAt < @now THEN DATEADD(DAY, -1, s.startAt) ELSE DATEADD(HOUR, -5, @now) END END,
		CASE WHEN s.startAt < @now THEN DATEADD(DAY, -7, s.startAt) ELSE DATEADD(DAY, -2, @now) END)
OUTPUT s.code, inserted.bookingId INTO #BID;
INSERT INTO dbo.Passenger (bookingId, fullName, birthDate, phone)
SELECT i.bookingId, CASE WHEN n.n = 1 THEN u.fullName WHEN n.n > b.lon THEN N'Bé ' + CAST(n.n AS nvarchar(2)) + N' (' + b.code + N')'
		ELSE N'Hành khách ' + CAST(n.n AS nvarchar(2)) + N' (' + b.code + N')' END,
	CASE WHEN n.n > b.lon THEN '20180315' ELSE DATEFROMPARTS(1980 + n.n * 3, n.n, 10) END, CASE WHEN n.n = 1 THEN u.phone END
FROM #B b JOIN #BID i ON i.code = b.code JOIN dbo.UserAccount u ON u.userId = b.khach
JOIN (VALUES (1),(2),(3),(4),(5),(6),(7),(8),(9)) n (n) ON n.n <= b.lon + b.nho;

/* ---------- 6. GPS, check-in, điểm danh ---------- */
CREATE TABLE #G (code varchar(10), tu datetime2(0), soDiem int, buoc int, a int, b int, tyLe float);	/* đi từ a tới b, dừng ở tyLe quãng đường */
INSERT INTO #G VALUES
	('DR1', DATEADD(MINUTE, -30, @now), 31, 60, 5, 2, 0.6), ('DR2', DATEADD(MINUTE, -40, @now), 41, 60, 1, 5, 0.8),
	('DR3', DATEADD(MINUTE, -60, @now), 61, 60, 1, 5, 0.5), ('DR4', DATEADD(MINUTE, -80, @now), 31, 120, 1, 2, 0.7),
	('DR6', DATEADD(MINUTE, -90, @now), 46, 120, 1, 5, 1), ('DR7', DATEADD(MINUTE, -30, @now), 31, 60, 5, 5, 0);
/* F1: có đoạn mất GPS 12 phút (09:00-09:12) và nghỉ trưa 2 giờ 10 phút; F4: 700 điểm; F3: đúng 1 điểm; F2: không có GPS */
INSERT INTO #G SELECT 'F1', DATEADD(MINUTE, v.phut, CAST(CAST(d.startAt AS date) AS datetime2(0))), v.soDiem, v.buoc, v.a, v.b, 1
FROM #D d CROSS JOIN (VALUES (480, 31, 120, 1, 5), (552, 47, 180, 5, 3), (695, 32, 240, 3, 3), (820, 27, 180, 3, 2), (1920, 61, 180, 2, 4)) v (phut, soDiem, buoc, a, b)
WHERE d.code = 'F1';
INSERT INTO #G SELECT code, DATEADD(HOUR, 1, startAt), CASE code WHEN 'F3' THEN 1 WHEN 'F4' THEN 700 ELSE 40 END, CASE code WHEN 'F4' THEN 60 ELSE 300 END, 1, 2, 1
FROM #D WHERE code IN ('F3', 'F4', 'F5', 'F7', 'F8', 'F9', 'C2');
WITH so AS (SELECT TOP (700) ROW_NUMBER() OVER (ORDER BY (SELECT NULL)) - 1 n FROM sys.all_columns)
INSERT INTO dbo.TripLocation (departureId, latitude, longitude, recordedAt)
SELECT i.departureId, a.lat + (b.lat - a.lat) * g.tyLe * so.n / NULLIF(g.soDiem - 1, 0) + CASE WHEN g.a = g.b THEN 0 ELSE 0.0012 * SIN(so.n * 0.5) END,
	a.lng + (b.lng - a.lng) * g.tyLe * so.n / NULLIF(g.soDiem - 1, 0) + CASE WHEN g.a = g.b THEN 0 ELSE 0.0012 * COS(so.n * 0.4) END,
	DATEADD(SECOND, so.n * g.buoc, g.tu)
FROM #G g JOIN #DID i ON i.code = g.code JOIN #P a ON a.no = g.a JOIN #P b ON b.no = g.b JOIN so ON so.n < g.soDiem WHERE g.soDiem > 1
UNION ALL
SELECT i.departureId, a.lat, a.lng, g.tu FROM #G g JOIN #DID i ON i.code = g.code JOIN #P a ON a.no = g.a WHERE g.soDiem = 1;

INSERT INTO dbo.StopCheckin (departureId, stopId, checkedAt, latitude, longitude, delayMinutes, note)
SELECT i.departureId, s.stopId, DATEADD(MINUTE, r.tre, r.luc), p.lat, p.lng, r.tre, NULL
FROM #RS2 r JOIN #DID i ON i.code = 'D' + r.code JOIN #TID t ON t.code = r.code JOIN #P p ON p.no = r.cho
JOIN dbo.TourStop s ON s.tourId = t.tourId AND s.dayNumber = r.ngay AND s.stopOrder = r.thuTu WHERE r.tre IS NOT NULL;
/* Chuyến cũ: độ trễ thay đổi theo điểm; F3 bỏ qua điểm 2 của ngày 1; C2 chỉ đi được ngày 1 */
INSERT INTO dbo.StopCheckin (departureId, stopId, checkedAt, delayMinutes, note)
SELECT i.departureId, s.stopId, DATEADD(MINUTE, d.tre * (s.stopOrder % 3) + DATEDIFF(MINUTE, '00:00', s.plannedTime),
		CAST(DATEADD(DAY, s.dayNumber - 1, CAST(d.startAt AS date)) AS datetime2(0))), d.tre * (s.stopOrder % 3),
	CASE WHEN d.tre * (s.stopOrder % 3) > 10 THEN N'Kẹt xe trên đường đến điểm dừng.' END
FROM #D d JOIN #DID i ON i.code = d.code JOIN #TID t ON t.code = d.tour JOIN dbo.TourStop s ON s.tourId = t.tourId
WHERE d.tre IS NOT NULL AND NOT (d.code = 'F3' AND s.dayNumber = 1 AND s.stopOrder = 2) AND NOT (d.code = 'C2' AND s.dayNumber = 2);
UPDATE x SET status = d.status, finishedAt = d.finishedAt
FROM dbo.Departure x JOIN #DID i ON i.departureId = x.departureId JOIN #D d ON d.code = i.code WHERE d.tre IS NOT NULL;

/* Điểm danh: vắng 1 khách ở mỗi điểm sau; chuyến R3 chưa điểm danh */
INSERT INTO dbo.Attendance (passengerId, stopId, isPresent, checkedAt)
SELECT p.passengerId, c.stopId, CASE WHEN s.stopOrder > 1 AND p.fullName LIKE N'Hành khách 2%' THEN 0 ELSE 1 END, DATEADD(MINUTE, 3, c.checkedAt)
FROM #B b JOIN #BID bi ON bi.code = b.code JOIN dbo.Passenger p ON p.bookingId = bi.bookingId JOIN #DID i ON i.code = b.chuyen
JOIN dbo.StopCheckin c ON c.departureId = i.departureId JOIN dbo.TourStop s ON s.stopId = c.stopId
WHERE b.status = 'CONFIRMED' AND b.chuyen IN ('DR1', 'DR4', 'DR5', 'F1', 'F2');

/* ---------- 7. Thông báo, link chia sẻ, đánh giá, SOS ---------- */
INSERT INTO dbo.Notification (departureId, userId, senderId, noticeType, title, content, createdAt, readAt)
SELECT i.departureId, v.nhan, g.userId, v.loai, v.tieuDe, v.noiDung, DATEADD(MINUTE, v.phut, @now), CASE WHEN v.daDoc = 1 THEN DATEADD(MINUTE, v.phut + 2, @now) END
FROM (VALUES
	('DR1', @k1, 'GENERAL', N'Tour đã bắt đầu', N'Chuyến tour của bạn đã bắt đầu. Hãy theo dõi thông tin chuyến.', -178, 1),
	('DR1', @k1, 'WEATHER', N'Thông báo thời tiết', N'Chiều nay có thể mưa rào, quý khách nhớ mang theo áo mưa.', -20, 0),
	('DR4', @k1, 'DELAY', N'Thông báo trễ lịch trình', N'Đoàn trễ khoảng 25 phút do kẹt xe tại cầu Cần Thơ.', -40, 0),
	('DR4', @k1, 'SCHEDULE_CHANGE', N'Thông báo đổi lịch', N'Bữa trưa dời sang 12:15 tại nhà hàng khác cùng khu vực.', -35, 0),
	('DR3', @k2, 'GENERAL', N'Tour đã bắt đầu', N'Chuyến tour của bạn đã bắt đầu.', -178, 0),
	('C1', @k1, 'CANCEL', N'Chuyến khởi hành đã bị hủy', N'Lý do: Không đủ số khách tối thiểu để khởi hành.', -300, 0),
	('S1', @k1, 'BOOKING_INFO', N'Đơn đã được xác nhận', N'Đơn đặt tour của bạn đã được xác nhận.', -2000, 1),
	('F1', @k1, 'REVIEW_REMINDER', N'Mời bạn đánh giá chuyến đi', N'Chuyến đi đã kết thúc. Hãy chia sẻ cảm nhận của bạn.', -4300, 0)
) v (chuyen, nhan, loai, tieuDe, noiDung, phut, daDoc)
JOIN #DID i ON i.code = v.chuyen OUTER APPLY (SELECT MIN(a.userId) userId FROM dbo.TripAssignment a WHERE a.departureId = i.departureId AND a.duty = 'GUIDE') g;

INSERT INTO dbo.ShareLink (departureId, userId, recipientLabel, secretCode, expiresAt, revokedAt, createdAt)
SELECT i.departureId, v.chu, v.nhan, REPLACE(REPLACE(LEFT(CAST('' AS xml).value('xs:base64Binary(sql:column("r.bytes"))', 'varchar(60)'), 43), '+', '-'), '/', '_'),
	DATEADD(HOUR, v.han, @now), CASE WHEN v.thuHoi = 1 THEN DATEADD(HOUR, -1, @now) END, DATEADD(HOUR, -3, @now)
FROM (VALUES ('DR1', @k1, N'Gia đình (còn hạn)', 48, 0), ('DR1', @k1, N'Bạn bè (đã hết hạn)', -1, 0), ('DR1', @k1, N'Đồng nghiệp (đã thu hồi)', 48, 1),
	('DR3', @k2, N'Bố mẹ (còn hạn)', 48, 0)) v (chuyen, chu, nhan, han, thuHoi)
JOIN #DID i ON i.code = v.chuyen CROSS APPLY (SELECT CRYPT_GEN_RANDOM(32 + 0 * v.han) bytes) r;

INSERT INTO dbo.TourReview (bookingId, guideId, vehicleRating, hotelRating, programRating, guideRating, priceRating, content, reply, status, createdAt)
SELECT bi.bookingId, a.userId, v.xe, v.ks, v.ct, v.hdv, v.gia, v.noiDung, v.traLoi, 'VISIBLE', DATEADD(DAY, -2, @now)
FROM (VALUES ('B31', 5, 4, 5, 5, 4, N'Hướng dẫn viên nhiệt tình, lịch trình hợp lý.', N'Cảm ơn quý khách đã đồng hành.'),
	('B32', 2, 3, 2, 4, 3, N'Xe cũ và nhiều điểm bị trễ.', NULL)) v (don, xe, ks, ct, hdv, gia, noiDung, traLoi)
JOIN #B b ON b.code = v.don JOIN #BID bi ON bi.code = b.code JOIN #DID i ON i.code = b.chuyen
JOIN dbo.TripAssignment a ON a.departureId = i.departureId AND a.duty = 'GUIDE';

/* F7: chuyến kết thúc 120 ngày trước nhưng SOS chưa xử lý, GPS phải được giữ lại */
DECLARE @f7 int = (SELECT departureId FROM #DID WHERE code = 'F7'), @req int;
INSERT INTO dbo.SupportRequest (requestType, customerId, status, createdAt) VALUES ('SOS', @k1, 'OPEN', DATEADD(DAY, -121, @now));
SET @req = SCOPE_IDENTITY();
INSERT INTO dbo.SosAlert (departureId, customerId, requestId, message, latitude, longitude, status, createdAt)
VALUES (@f7, @k1, @req, N'[TEST] SOS cũ chưa xử lý, dùng để kiểm tra việc giữ GPS.', 10.020000, 105.760000, 'NEW', DATEADD(DAY, -121, @now));

COMMIT;

SELECT d.code, i.departureId, t.tourName, x.status, x.startAt, x.endAt,
	(SELECT COUNT(*) FROM dbo.TripLocation l WHERE l.departureId = i.departureId) gps,
	(SELECT COUNT(*) FROM dbo.StopCheckin c WHERE c.departureId = i.departureId) checkin,
	(SELECT ISNULL(SUM(b.adultCount + b.childCount), 0) FROM dbo.Booking b WHERE b.departureId = i.departureId AND b.status = 'CONFIRMED') khach,
	(SELECT STRING_AGG(u.phone, ',') FROM dbo.TripAssignment a JOIN dbo.UserAccount u ON u.userId = a.userId WHERE a.departureId = i.departureId AND a.duty = 'GUIDE') hdv
FROM #D d JOIN #DID i ON i.code = d.code JOIN dbo.Departure x ON x.departureId = i.departureId JOIN dbo.Tour t ON t.tourId = x.tourId ORDER BY x.startAt;
