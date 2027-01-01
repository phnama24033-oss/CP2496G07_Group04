/*
* [LOAN] Du lieu mau goi su kien.
* An toan chay lai: khong chen trung ten goi co danh dau [SAMPLE].
* Tao goi da duyet/cong khai de thu trang NT_GoiSuKien va gan bai COMMUNITY.
* Chi dung cho development/test; khong chay tren production.
*/
USE [TourManagement];
GO

SET XACT_ABORT ON;
BEGIN TRANSACTION;

DECLARE @creatorId INT;
DECLARE @reviewerId INT;

SELECT TOP (1) @creatorId = userId
FROM dbo.UserAccount
WHERE roleName = 'OPERATOR' AND status = 'ACTIVE'
ORDER BY userId;

SELECT TOP (1) @reviewerId = userId
FROM dbo.UserAccount
WHERE roleName = 'ADMIN' AND status = 'ACTIVE'
ORDER BY userId;

IF @creatorId IS NULL OR @reviewerId IS NULL
BEGIN
	THROW 50011, N'Can co it nhat mot tai khoan OPERATOR va ADMIN dang hoat dong de tao goi mau.', 1;
END;

IF COL_LENGTH(N'dbo.EventPackage', N'publishedAt') IS NULL
BEGIN
	THROW 50012, N'Thieu cot publishedAt. Hay chay fix_event_package_database.sql truoc.', 1;
END;

DECLARE @samples TABLE (
	packageName NVARCHAR(200) NOT NULL,
	eventType NVARCHAR(100) NOT NULL,
	description NVARCHAR(MAX) NOT NULL,
	locationName NVARCHAR(255) NOT NULL,
	latitude DECIMAL(9,6) NOT NULL,
	longitude DECIMAL(9,6) NOT NULL,
	minGuests INT NOT NULL,
	maxGuests INT NOT NULL,
	basePrice DECIMAL(18,2) NOT NULL
);

INSERT INTO @samples
	(packageName, eventType, description, locationName, latitude, longitude,
	 minGuests, maxGuests, basePrice)
VALUES
	(N'[SAMPLE] Hội nghị doanh nghiệp miền Tây',
	 N'Hội nghị',
	 N'Gói tham khảo cho hội nghị doanh nghiệp, gồm bố trí không gian, khu vực đón khách và hỗ trợ điều phối chương trình.',
	 N'Ninh Kiều, Cần Thơ', 10.034000, 105.787000, 30, 150, 18000000),
	(N'[SAMPLE] Gala dinner bên sông',
	 N'Tiệc / Gala dinner',
	 N'Gói tiệc tối cho đoàn công ty, phù hợp tổng kết, tri ân hoặc gặp mặt đối tác; có thể điều chỉnh theo quy mô khách.',
	 N'Ninh Kiều, Cần Thơ', 10.045000, 105.746000, 50, 250, 32000000),
	(N'[SAMPLE] Team building biển',
	 N'Team building',
	 N'Gói hoạt động tập thể ngoài trời, gồm khu vực tổ chức và thời lượng chương trình linh hoạt theo nhu cầu đoàn.',
	 N'Bãi Trường, Phú Quốc', 10.127000, 103.984000, 20, 120, 24000000),
	(N'[SAMPLE] Hội thảo kết hợp nghỉ dưỡng',
	 N'Hội thảo',
	 N'Gói tham khảo cho hội thảo quy mô vừa, có không gian trình bày và khu vực giao lưu sau chương trình.',
	 N'Phường 3, Đà Lạt', 11.940000, 108.438000, 25, 100, 27500000);

INSERT INTO dbo.EventPackage
	(packageName, eventType, description, imageUrl, locationName,
	 latitude, longitude, minGuests, maxGuests, basePrice, status,
	 creatorId, createdAt, reviewerId, reviewNote, publishedAt)
SELECT s.packageName, s.eventType, s.description, NULL, s.locationName,
	   s.latitude, s.longitude, s.minGuests, s.maxGuests, s.basePrice,
	   'APPROVED', @creatorId, SYSDATETIME(), @reviewerId,
	   N'Dữ liệu mẫu phục vụ kiểm thử.', SYSDATETIME()
FROM @samples s
WHERE NOT EXISTS (
	SELECT 1
	FROM dbo.EventPackage existing
	WHERE existing.packageName = s.packageName
);

COMMIT TRANSACTION;

SELECT packageId, packageName, eventType, locationName, minGuests, maxGuests,
	   basePrice, status, publishedAt
FROM dbo.EventPackage
WHERE packageName LIKE N'[[]SAMPLE]%'
ORDER BY packageId;
GO
