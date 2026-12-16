--------------------------------- MAIN ---------------------------------
--	Filename	:	TourManagementDatabase.sql
--	Purpose		:	CSDL he thong quan ly tour va su kien
--	Create date	:	08/12/2026
--	Author		:	Pan
--	Version		:	2.1
--	Copyright	:	Pan
------------------------------------------------------------------------
-- Quy uoc: bang PascalCase, cot camelCase, hang trang thai VIET_HOA.
-- Bang danh muc co tien to Dm. Chay tren CSDL chua ton tai
-- (neu da co ban cu: DROP DATABASE TourManagement truoc).

CREATE DATABASE TourManagement;
GO
USE TourManagement;
GO
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO

------------------------- TAI KHOAN, NHAT KY ---------------------------

CREATE TABLE UserAccount (
	userId			INT IDENTITY PRIMARY KEY,
	roleName		VARCHAR(20) NOT NULL CHECK (roleName IN
			('ADMIN', 'OPERATOR', 'TOUR_CREATOR', 'GUIDE',
			'ACCOUNTANT', 'CUSTOMER')),
	fullName		NVARCHAR(100) NOT NULL,
	email			VARCHAR(100),
	phone			VARCHAR(15),
	passwordHash	VARCHAR(255),		-- NULL neu chi dung Google
	googleId		VARCHAR(100),
	birthDate		DATE,
	gender			NVARCHAR(10),
	address			NVARCHAR(255),
	avatarUrl		VARCHAR(500),
	failedCount		INT NOT NULL DEFAULT 0,
	lockedUntil		DATETIME2(0),		-- khoa tam
	status			VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
			CHECK (status IN ('PENDING', 'ACTIVE', 'LOCKED')),
	createdAt		DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
	CHECK (email IS NOT NULL OR phone IS NOT NULL)
);
CREATE UNIQUE INDEX uxUserEmail ON UserAccount(email)
	WHERE email IS NOT NULL;
CREATE UNIQUE INDEX uxUserPhone ON UserAccount(phone)
	WHERE phone IS NOT NULL;
CREATE UNIQUE INDEX uxUserGoogle ON UserAccount(googleId)
	WHERE googleId IS NOT NULL;

-- Quen mat khau, xac thuc so dien thoai
CREATE TABLE AuthToken (
	tokenId			INT IDENTITY PRIMARY KEY,
	userId			INT NOT NULL REFERENCES UserAccount(userId),
	purpose			VARCHAR(20) NOT NULL CHECK (purpose IN
			('RESET_PASSWORD', 'VERIFY_PHONE')),
	tokenHash		VARCHAR(255) NOT NULL,
	expiresAt		DATETIME2(0) NOT NULL,
	usedAt			DATETIME2(0)
);

CREATE TABLE AuditLog (
	logId			BIGINT IDENTITY PRIMARY KEY,
	userId			INT NOT NULL REFERENCES UserAccount(userId),
	moduleName		VARCHAR(50) NOT NULL,
	actionName		VARCHAR(10) NOT NULL CHECK (actionName IN
			('INSERT', 'UPDATE', 'DELETE')),
	recordId		VARCHAR(50) NOT NULL,
	oldData			NVARCHAR(MAX),		-- JSON truoc khi sua
	newData			NVARCHAR(MAX),		-- JSON sau khi sua
	createdAt		DATETIME2(0) NOT NULL DEFAULT SYSDATETIME()
);
CREATE INDEX ixAuditSearch
	ON AuditLog(createdAt, moduleName, userId, actionName);

------------------------------- DANH MUC -------------------------------

CREATE TABLE DmCategory (
	categoryId		INT IDENTITY PRIMARY KEY,
	categoryName	NVARCHAR(100) NOT NULL UNIQUE,
	priority		TINYINT NOT NULL DEFAULT 3
			CHECK (priority BETWEEN 1 AND 5),
	isHidden		BIT NOT NULL DEFAULT 0
);

-- Doi tac: nha xe, khach san, khu du lich, noi to chuc su kien,
-- nha hang, bao hiem. Doi tac ngung hop tac thi an, khong xoa.
CREATE TABLE DmPartner (
	partnerId		INT IDENTITY PRIMARY KEY,
	partnerType		VARCHAR(20) NOT NULL CHECK (partnerType IN
			('VEHICLE', 'HOTEL', 'ATTRACTION', 'VENUE',
			'RESTAURANT', 'INSURANCE', 'EVENT', 'OTHER')),
	partnerName		NVARCHAR(150) NOT NULL,
	phone			VARCHAR(15),		-- hotline neu la bao hiem
	email			VARCHAR(100),
	address			NVARCHAR(255),
	taxCode			VARCHAR(20),
	priority		TINYINT NOT NULL DEFAULT 3
			CHECK (priority BETWEEN 1 AND 5),
	isHidden		BIT NOT NULL DEFAULT 0
);

-- Kho dia diem dung chung: tham quan, khach san, noi to chuc su kien,
-- nha hang. Toa do bat buoc de check-in va hien thi tren ban do.
CREATE TABLE DmPlace (
	placeId			INT IDENTITY PRIMARY KEY,
	partnerId		INT REFERENCES DmPartner(partnerId),
	placeType		VARCHAR(20) NOT NULL CHECK (placeType IN
			('ATTRACTION', 'HOTEL', 'VENUE', 'RESTAURANT',
			'OTHER')),
	placeName		NVARCHAR(150) NOT NULL,
	province		NVARCHAR(100) NOT NULL,
	country			NVARCHAR(100) NOT NULL DEFAULT N'Việt Nam',
	address			NVARCHAR(255),
	latitude		DECIMAL(9,6) NOT NULL,
	longitude		DECIMAL(9,6) NOT NULL,
	capacity		INT CHECK (capacity > 0),
	phone			VARCHAR(15),
	cuisineType		NVARCHAR(50),		-- chi nha hang
	mealPrice		DECIMAL(18,2) CHECK (mealPrice >= 0),
	vegPrice		DECIMAL(18,2) CHECK (vegPrice >= 0),
	priority		TINYINT NOT NULL DEFAULT 3
			CHECK (priority BETWEEN 1 AND 5),
	isHidden		BIT NOT NULL DEFAULT 0
);

CREATE TABLE DmVehicle (
	vehicleId		INT IDENTITY PRIMARY KEY,
	partnerId		INT NOT NULL REFERENCES DmPartner(partnerId),
	vehicleName		NVARCHAR(100) NOT NULL,	-- dong xe
	plateNumber		VARCHAR(20) NOT NULL UNIQUE,
	seatCount		INT NOT NULL CHECK (seatCount > 0),
	priority		TINYINT NOT NULL DEFAULT 3
			CHECK (priority BETWEEN 1 AND 5),
	isHidden		BIT NOT NULL DEFAULT 0	-- bao tri dai han
);

CREATE TABLE DmInsurance (
	insuranceId		INT IDENTITY PRIMARY KEY,
	partnerId		INT NOT NULL REFERENCES DmPartner(partnerId),
	planName		NVARCHAR(150) NOT NULL,
	benefits		NVARCHAR(500),	-- y te, huy chuyen, hanh ly
	feePerDay		DECIMAL(18,2) NOT NULL CHECK (feePerDay >= 0),
	minAge			TINYINT NOT NULL DEFAULT 0,
	maxAge			TINYINT NOT NULL DEFAULT 100,
	validFrom		DATE NOT NULL,
	validTo			DATE NOT NULL,
	priority		TINYINT NOT NULL DEFAULT 3
			CHECK (priority BETWEEN 1 AND 5),
	isHidden		BIT NOT NULL DEFAULT 0,
	CHECK (validTo >= validFrom AND maxAge >= minAge)
);

------------------------- TOUR, CHUYEN, LICH ---------------------------

-- GROUP: tour ghep, lich trinh cai san.
-- FAMILY: moi yeu cau cua khach la mot tour rieng, status PENDING
-- cho nguoi tao tour xu ly (APPROVED/REJECTED), creatorId duoc gan
-- khi nguoi tao tour nhan xu ly.
CREATE TABLE Tour (
	tourId			INT IDENTITY PRIMARY KEY,
	tourType		VARCHAR(10) NOT NULL DEFAULT 'GROUP'
			CHECK (tourType IN ('GROUP', 'FAMILY')),
	categoryId		INT NOT NULL REFERENCES DmCategory(categoryId),
	creatorId		INT REFERENCES UserAccount(userId),
	tourName		NVARCHAR(200) NOT NULL,
	description		NVARCHAR(MAX),
	imageUrl		VARCHAR(500),
	durationDays	INT NOT NULL CHECK (durationDays > 0),
	basePrice		DECIMAL(18,2) NOT NULL DEFAULT 0
			CHECK (basePrice >= 0),
	status			VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
			CHECK (status IN ('DRAFT', 'PENDING', 'APPROVED',
			'REJECTED', 'PAUSED', 'SUSPENDED', 'DELETED')),
	pendingAction	VARCHAR(10)	-- tour da co nguoi dat: cho admin dong y
			CHECK (pendingAction IN ('PAUSE', 'DELETE')),
	reviewerId		INT REFERENCES UserAccount(userId),
	reviewNote		NVARCHAR(500),		-- ly do tu choi/vi pham
	reviewedAt		DATETIME2(0),
	createdAt		DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
	CHECK (tourType = 'FAMILY' OR creatorId IS NOT NULL)
);
CREATE INDEX ixTourSearch ON Tour(tourType, status, categoryId);

-- Chinh sach huy: tourId NULL = chinh sach mac dinh.
-- Huy truoc >= minDays ngay duoc hoan refundRate %.
CREATE TABLE CancelPolicy (
	policyId		INT IDENTITY PRIMARY KEY,
	tourId			INT REFERENCES Tour(tourId),
	minDays			INT NOT NULL CHECK (minDays >= 0),
	refundRate		DECIMAL(5,2) NOT NULL
			CHECK (refundRate BETWEEN 0 AND 100),
	UNIQUE (tourId, minDays)
);

CREATE TABLE TourDay (
	tourId			INT NOT NULL REFERENCES Tour(tourId),
	dayNumber		INT NOT NULL CHECK (dayNumber > 0),
	title			NVARCHAR(200) NOT NULL,
	content			NVARCHAR(MAX),
	PRIMARY KEY (tourId, dayNumber)
);

-- Diem dung (nha hang cung la mot dia diem trong kho)
CREATE TABLE TourStop (
	stopId			INT IDENTITY PRIMARY KEY,
	tourId			INT NOT NULL,
	dayNumber		INT NOT NULL,
	placeId			INT NOT NULL REFERENCES DmPlace(placeId),
	stopOrder		INT NOT NULL,
	plannedTime		TIME(0) NOT NULL,
	activity		NVARCHAR(500),
	FOREIGN KEY (tourId, dayNumber)
			REFERENCES TourDay(tourId, dayNumber),
	UNIQUE (tourId, dayNumber, stopOrder)
);

-- Gia, ty le gia tre em va so cho dat theo tung chuyen.
-- Tour gia dinh chi co mot chuyen cho mot don.
CREATE TABLE Departure (
	departureId		INT IDENTITY PRIMARY KEY,
	tourId			INT NOT NULL REFERENCES Tour(tourId),
	vehicleId		INT REFERENCES DmVehicle(vehicleId),
	startAt			DATETIME2(0) NOT NULL,
	endAt			DATETIME2(0) NOT NULL,
	adultPrice		DECIMAL(18,2) NOT NULL DEFAULT 0
			CHECK (adultPrice >= 0),
	childRate		DECIMAL(5,2) NOT NULL DEFAULT 100
			CHECK (childRate BETWEEN 0 AND 100),	-- % gia nguoi lon
	seatCount		INT NOT NULL CHECK (seatCount > 0),
	meetingPoint	NVARCHAR(255),
	driverName		NVARCHAR(100),
	driverPhone		VARCHAR(15),
	status			VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED'
			CHECK (status IN ('SCHEDULED', 'RUNNING',
			'FINISHED', 'CANCELLED')),
	cancelReason	NVARCHAR(500),
	startedAt		DATETIME2(0),
	finishedAt		DATETIME2(0),
	CHECK (endAt > startAt)
);

-- Phan cong, lich ca nhan, lich su dan tour, hoa hong
CREATE TABLE TripAssignment (
	departureId		INT NOT NULL REFERENCES Departure(departureId),
	userId			INT NOT NULL REFERENCES UserAccount(userId),
	duty			VARCHAR(10) NOT NULL
			CHECK (duty IN ('GUIDE', 'STAFF')),
	commission		DECIMAL(18,2) NOT NULL DEFAULT 0
			CHECK (commission >= 0),
	PRIMARY KEY (departureId, userId)
);

------------------------------- DAT TOUR -------------------------------

-- REQUESTED: yeu cau tour gia dinh cho nguoi tao tour bao gia.
-- HOLDING: giu cho cho thanh toan. PENDING: cho dieu hanh xac nhan.
CREATE TABLE Booking (
	bookingId		INT IDENTITY PRIMARY KEY,
	departureId		INT NOT NULL REFERENCES Departure(departureId),
	customerId		INT REFERENCES UserAccount(userId),
	createdBy		INT NOT NULL REFERENCES UserAccount(userId),
	contactName		NVARCHAR(100) NOT NULL,
	contactPhone	VARCHAR(15) NOT NULL,
	contactEmail	VARCHAR(100),
	adultCount		INT NOT NULL CHECK (adultCount >= 0),
	childCount		INT NOT NULL DEFAULT 0 CHECK (childCount >= 0),
	insuranceId		INT REFERENCES DmInsurance(insuranceId),
	insuranceFee	DECIMAL(18,2) NOT NULL DEFAULT 0
			CHECK (insuranceFee >= 0),
	totalAmount		DECIMAL(18,2) NOT NULL CHECK (totalAmount >= 0),
	status			VARCHAR(20) NOT NULL DEFAULT 'HOLDING'
			CHECK (status IN ('REQUESTED', 'HOLDING', 'PENDING',
			'CONFIRMED', 'REJECTED', 'CANCELLED', 'EXPIRED')),
	priority		TINYINT NOT NULL DEFAULT 3
			CHECK (priority BETWEEN 1 AND 5),
	holdUntil		DATETIME2(0),		-- giu cho 24 gio
	resentAt		DATETIME2(0),		-- gui lai yeu cau
	statusNote		NVARCHAR(500),		-- ly do tu choi/huy
	cancelledAt		DATETIME2(0),
	createdAt		DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
	CHECK (adultCount + childCount > 0)
);
CREATE INDEX ixBookingTrip ON Booking(departureId, status);
CREATE INDEX ixBookingUser ON Booking(customerId, createdAt);

-- Danh sach hanh khach (diem danh, bao hiem theo do tuoi)
CREATE TABLE Passenger (
	passengerId		INT IDENTITY PRIMARY KEY,
	bookingId		INT NOT NULL REFERENCES Booking(bookingId),
	fullName		NVARCHAR(100) NOT NULL,
	birthDate		DATE,
	phone			VARCHAR(15)
);
CREATE INDEX ixPassengerBooking ON Passenger(bookingId);

------------------------------ VAN HANH --------------------------------

CREATE TABLE TripLocation (
	locationId		BIGINT IDENTITY PRIMARY KEY,
	departureId		INT NOT NULL REFERENCES Departure(departureId),
	latitude		DECIMAL(9,6) NOT NULL,
	longitude		DECIMAL(9,6) NOT NULL,
	recordedAt		DATETIME2(0) NOT NULL DEFAULT SYSDATETIME()
);
CREATE INDEX ixLocationTrip
	ON TripLocation(departureId, recordedAt);

-- Moi diem dung chi check-in mot lan. Tre khi delayMinutes > 10.
CREATE TABLE StopCheckin (
	departureId		INT NOT NULL REFERENCES Departure(departureId),
	stopId			INT NOT NULL REFERENCES TourStop(stopId),
	checkedAt		DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
	latitude		DECIMAL(9,6),
	longitude		DECIMAL(9,6),
	delayMinutes	INT NOT NULL DEFAULT 0,
	note			NVARCHAR(500),
	PRIMARY KEY (departureId, stopId)
);

-- Diem danh (chuyen di suy ra tu passenger -> booking)
CREATE TABLE Attendance (
	passengerId		INT NOT NULL REFERENCES Passenger(passengerId),
	stopId			INT NOT NULL REFERENCES TourStop(stopId),
	isPresent		BIT NOT NULL,
	checkedAt		DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
	PRIMARY KEY (passengerId, stopId)
);

-- Moi nguoi nhan la mot dong (de biet ai da doc: readAt).
-- departureId NULL = thong bao ca nhan
CREATE TABLE Notification (
	notificationId	INT IDENTITY PRIMARY KEY,
	departureId		INT REFERENCES Departure(departureId),
	userId			INT REFERENCES UserAccount(userId),
	senderId		INT REFERENCES UserAccount(userId),
	noticeType		VARCHAR(20) NOT NULL CHECK (noticeType IN
			('DELAY', 'SCHEDULE_CHANGE', 'WEATHER', 'EMERGENCY',
			'CANCEL', 'REVIEW_REMINDER', 'SOS', 'BOOKING_INFO',
			'CHAT', 'GENERAL')),
	title			NVARCHAR(200) NOT NULL,
	content			NVARCHAR(1000) NOT NULL,
	createdAt		DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
	readAt			DATETIME2(0),
	CHECK (departureId IS NOT NULL OR userId IS NOT NULL)
);

-- Thiet bi da cho phep thong bao day (Web Push).
-- Mot nguoi dung co the co nhieu thiet bi.
CREATE TABLE PushSubscription (
	subscriptionId	INT IDENTITY PRIMARY KEY,
	userId			INT NOT NULL REFERENCES UserAccount(userId),
	endpoint		VARCHAR(500) NOT NULL UNIQUE,
	publicKey		VARCHAR(200) NOT NULL,
	authKey			VARCHAR(100) NOT NULL,
	createdAt		DATETIME2(0) NOT NULL DEFAULT SYSDATETIME()
);
CREATE INDEX ixPushUser ON PushSubscription(userId);

CREATE TABLE ShareLink (
	linkId			INT IDENTITY PRIMARY KEY,
	departureId		INT NOT NULL REFERENCES Departure(departureId),
	userId			INT NOT NULL REFERENCES UserAccount(userId),
	recipientLabel	NVARCHAR(100),
	secretCode		VARCHAR(100) NOT NULL UNIQUE,
	expiresAt		DATETIME2(0) NOT NULL,
	revokedAt		DATETIME2(0),
	createdAt		DATETIME2(0) NOT NULL DEFAULT SYSDATETIME()
);

------------------------ CHAT VA SOS (HO TRO) --------------------------

-- Dung chung: chat voi dieu hanh va phong chat cua mot SOS
CREATE TABLE SupportRequest (
	requestId		INT IDENTITY PRIMARY KEY,
	requestType		VARCHAR(10) NOT NULL
			CHECK (requestType IN ('CHAT', 'SOS')),
	customerId		INT NOT NULL REFERENCES UserAccount(userId),
	assigneeId		INT REFERENCES UserAccount(userId),
	status			VARCHAR(20) NOT NULL DEFAULT 'OPEN'
			CHECK (status IN ('OPEN', 'IN_PROGRESS', 'CLOSED')),
	createdAt		DATETIME2(0) NOT NULL DEFAULT SYSDATETIME()
);

CREATE TABLE SupportMessage (
	messageId		BIGINT IDENTITY PRIMARY KEY,
	requestId		INT NOT NULL
			REFERENCES SupportRequest(requestId),
	senderId		INT NOT NULL REFERENCES UserAccount(userId),
	content			NVARCHAR(2000) NOT NULL,
	messageType		VARCHAR(10) NOT NULL DEFAULT 'TEXT'
			CHECK (messageType IN ('TEXT', 'IMAGE', 'LOCATION')),
	sentAt			DATETIME2(0) NOT NULL DEFAULT SYSDATETIME()
);
CREATE INDEX ixMessageRequest ON SupportMessage(requestId, sentAt);

CREATE TABLE SosAlert (
	sosId			INT IDENTITY PRIMARY KEY,
	departureId		INT NOT NULL REFERENCES Departure(departureId),
	customerId		INT NOT NULL REFERENCES UserAccount(userId),
	requestId		INT NOT NULL
			REFERENCES SupportRequest(requestId),
	message			NVARCHAR(500),
	latitude		DECIMAL(9,6),
	longitude		DECIMAL(9,6),
	status			VARCHAR(20) NOT NULL DEFAULT 'NEW'
			CHECK (status IN ('NEW', 'ACCEPTED', 'RESOLVED')),
	handlerId		INT REFERENCES UserAccount(userId),
	acceptedAt		DATETIME2(0),
	resolvedAt		DATETIME2(0),
	resultNote		NVARCHAR(1000),
	createdAt		DATETIME2(0) NOT NULL DEFAULT SYSDATETIME()
);
CREATE INDEX ixSosCustomer ON SosAlert(customerId, createdAt);

------------------------- BIEU MAU, TAI CHINH --------------------------

-- Truong tu dien: {{customerName}}, {{tourName}},
-- {{startDate}}, {{amount}}
CREATE TABLE FormTemplate (
	templateId		INT IDENTITY PRIMARY KEY,
	templateType	VARCHAR(20) NOT NULL CHECK (templateType IN
			('CONTRACT', 'CONFIRM_MAIL', 'REMIND_MAIL',
			'CANCEL_MAIL', 'REFUND_MAIL')),
	templateName	NVARCHAR(150) NOT NULL,
	subject			NVARCHAR(200),
	content			NVARCHAR(MAX) NOT NULL,
	isActive		BIT NOT NULL DEFAULT 1
);

-- Hop dong va hoa don dien tu (luu noi dung tai thoi diem lap)
CREATE TABLE BookingDocument (
	documentId		INT IDENTITY PRIMARY KEY,
	bookingId		INT NOT NULL REFERENCES Booking(bookingId),
	templateId		INT REFERENCES FormTemplate(templateId),
	documentType	VARCHAR(10) NOT NULL
			CHECK (documentType IN ('CONTRACT', 'INVOICE')),
	documentCode	VARCHAR(30) NOT NULL UNIQUE,
	content			NVARCHAR(MAX) NOT NULL,
	status			VARCHAR(10) NOT NULL DEFAULT 'ISSUED'
			CHECK (status IN ('ISSUED', 'SIGNED', 'CANCELLED')),
	issuedAt		DATETIME2(0) NOT NULL DEFAULT SYSDATETIME()
);

------------------------------- SU KIEN --------------------------------

CREATE TABLE EventPlan (
	eventId			INT IDENTITY PRIMARY KEY,
	operatorId		INT NOT NULL REFERENCES UserAccount(userId),
	placeId			INT REFERENCES DmPlace(placeId),
	eventName		NVARCHAR(200) NOT NULL,
	eventType		NVARCHAR(100) NOT NULL,
	startAt			DATETIME2(0) NOT NULL,
	endAt			DATETIME2(0) NOT NULL,
	guestCount		INT NOT NULL CHECK (guestCount > 0),
	budgetLimit		DECIMAL(18,2) CHECK (budgetLimit >= 0),
	status			VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
			CHECK (status IN ('DRAFT', 'PENDING', 'APPROVED',
			'REJECTED', 'PREPARING', 'RUNNING',
			'COMPLETED', 'CANCELLED')),
	reviewerId		INT REFERENCES UserAccount(userId),
	reviewNote		NVARCHAR(500),
	summaryNote		NVARCHAR(MAX),		-- tong ket
	CHECK (endAt > startAt)
);
CREATE INDEX ixEventPlace ON EventPlan(placeId, startAt, endAt);

-- Bao gia + du toan: du toan = tong cac dong isSelected = 1.
-- placeId dung khi chon nha hang, dia diem trong kho.
CREATE TABLE EventCost (
	costId			INT IDENTITY PRIMARY KEY,
	eventId			INT NOT NULL REFERENCES EventPlan(eventId),
	partnerId		INT REFERENCES DmPartner(partnerId),
	placeId			INT REFERENCES DmPlace(placeId),
	itemName		NVARCHAR(200) NOT NULL,
	amount			DECIMAL(18,2) NOT NULL CHECK (amount >= 0),
	note			NVARCHAR(500),
	isSelected		BIT NOT NULL DEFAULT 0,
	confirmedAt		DATETIME2(0)		-- doi tac xac nhan
);

-- Timeline, phan cong va tien do
CREATE TABLE EventTask (
	taskId			INT IDENTITY PRIMARY KEY,
	eventId			INT NOT NULL REFERENCES EventPlan(eventId),
	assigneeId		INT REFERENCES UserAccount(userId),
	title			NVARCHAR(200) NOT NULL,
	startAt			DATETIME2(0) NOT NULL,
	endAt			DATETIME2(0) NOT NULL,
	status			VARCHAR(10) NOT NULL DEFAULT 'TODO'
			CHECK (status IN ('TODO', 'DOING', 'DONE')),
	CHECK (endAt > startAt)
);

CREATE TABLE EventIncident (
	incidentId		INT IDENTITY PRIMARY KEY,
	eventId			INT NOT NULL REFERENCES EventPlan(eventId),
	reporterId		INT NOT NULL REFERENCES UserAccount(userId),
	description		NVARCHAR(1000) NOT NULL,
	resolution		NVARCHAR(1000),
	createdAt		DATETIME2(0) NOT NULL DEFAULT SYSDATETIME()
);

-- De xuat cua AI (nhieu model), nhan vien duyet moi luu vao bang chinh
CREATE TABLE AiSuggestion (
	suggestionId	INT IDENTITY PRIMARY KEY,
	userId			INT NOT NULL REFERENCES UserAccount(userId),
	eventId			INT REFERENCES EventPlan(eventId),
	taskType		VARCHAR(20) NOT NULL CHECK (taskType IN
			('PLANNING', 'CHECKLIST', 'RISK', 'SIMPLE')),
	modelName		VARCHAR(50) NOT NULL,	-- model da tra loi
	prompt			NVARCHAR(MAX) NOT NULL,
	response		NVARCHAR(MAX) NOT NULL,
	status			VARCHAR(10) NOT NULL DEFAULT 'DRAFT'
			CHECK (status IN ('DRAFT', 'ACCEPTED', 'REJECTED')),
	createdAt		DATETIME2(0) NOT NULL DEFAULT SYSDATETIME()
);
CREATE INDEX ixSuggestionEvent ON AiSuggestion(eventId, createdAt);

------------------------------- SO SACH --------------------------------

CREATE TABLE PartnerDebt (
	debtId			INT IDENTITY PRIMARY KEY,
	partnerId		INT NOT NULL REFERENCES DmPartner(partnerId),
	departureId		INT REFERENCES Departure(departureId),
	eventId			INT REFERENCES EventPlan(eventId),
	amount			DECIMAL(18,2) NOT NULL CHECK (amount > 0),
	dueDate			DATE,
	note			NVARCHAR(500)
);

CREATE TABLE TaxRate (
	taxRateId		INT IDENTITY PRIMARY KEY,
	taxName			NVARCHAR(100) NOT NULL UNIQUE,
	rate			DECIMAL(5,2) NOT NULL CHECK (rate >= 0),
	isActive		BIT NOT NULL DEFAULT 1
);

-- Ke khai thue theo thang: chot so lieu khi nop
CREATE TABLE TaxDeclaration (
	declarationId	INT IDENTITY PRIMARY KEY,
	periodMonth		DATE NOT NULL UNIQUE,	-- ngay dau thang
	outputTax		DECIMAL(18,2) NOT NULL DEFAULT 0,
	inputTax		DECIMAL(18,2) NOT NULL DEFAULT 0,
	status			VARCHAR(10) NOT NULL DEFAULT 'DRAFT'
			CHECK (status IN ('DRAFT', 'FILED')),
	filedAt			DATETIME2(0),
	createdBy		INT NOT NULL REFERENCES UserAccount(userId)
);

-- So thu chi duy nhat: thanh toan, hoan tien, tra no,
-- hoa hong, thue. amount da gom thue.
-- PENDING: dang cho/treo, FAILED: giao dich loi.
CREATE TABLE CashEntry (
	entryId			INT IDENTITY PRIMARY KEY,
	direction		VARCHAR(3) NOT NULL
			CHECK (direction IN ('IN', 'OUT')),
	entryType		VARCHAR(20) NOT NULL CHECK (entryType IN
			('BOOKING', 'REFUND', 'PARTNER', 'COMMISSION',
			'TAX', 'EVENT', 'OTHER')),
	status			VARCHAR(10) NOT NULL DEFAULT 'PAID'
			CHECK (status IN ('PENDING', 'PAID', 'FAILED')),
	amount			DECIMAL(18,2) NOT NULL CHECK (amount > 0),
	taxRate			DECIMAL(5,2) NOT NULL DEFAULT 0
			CHECK (taxRate >= 0),
	taxAmount		AS CAST(amount * taxRate / (100 + taxRate)
			AS DECIMAL(18,2)),
	payMethod		VARCHAR(20) NOT NULL,
	referenceCode	VARCHAR(100),		-- ma giao dich
	bookingId		INT REFERENCES Booking(bookingId),
	debtId			INT REFERENCES PartnerDebt(debtId),
	departureId		INT REFERENCES Departure(departureId),
	eventId			INT REFERENCES EventPlan(eventId),
	payeeId			INT REFERENCES UserAccount(userId),
	createdBy		INT REFERENCES UserAccount(userId),
	note			NVARCHAR(500),
	entryAt			DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
	reconciledAt	DATETIME2(0)		-- doi chieu voi sao ke
);
CREATE INDEX ixCashDate ON CashEntry(entryAt, direction);
CREATE UNIQUE INDEX uxCashReference ON CashEntry(referenceCode)
	WHERE referenceCode IS NOT NULL;

----------------------- BAI VIET, DANH GIA, FAQ ------------------------

CREATE TABLE Article (
	articleId		INT IDENTITY PRIMARY KEY,
	authorId		INT NOT NULL REFERENCES UserAccount(userId),
	title			NVARCHAR(250) NOT NULL,
	content			NVARCHAR(MAX) NOT NULL,
	status			VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
			CHECK (status IN ('DRAFT', 'PENDING', 'APPROVED',
			'REJECTED')),
	reviewerId		INT REFERENCES UserAccount(userId),
	reviewNote		NVARCHAR(500),
	viewCount		INT NOT NULL DEFAULT 0,
	createdAt		DATETIME2(0) NOT NULL DEFAULT SYSDATETIME()
);

-- The tour gan vao bai viet; clickCount = luot bam "Dat ngay"
CREATE TABLE ArticleTour (
	articleId		INT NOT NULL REFERENCES Article(articleId),
	tourId			INT NOT NULL REFERENCES Tour(tourId),
	clickCount		INT NOT NULL DEFAULT 0,
	PRIMARY KEY (articleId, tourId)
);

-- Binh luan, cham sao, cau hoi va tra loi (parentId).
-- userId NULL = he thong tu tra loi theo FAQ.
-- FLAGGED: bi bo loc tu cam an, cho admin va tac gia xu ly.
CREATE TABLE ArticleComment (
	commentId		INT IDENTITY PRIMARY KEY,
	articleId		INT NOT NULL REFERENCES Article(articleId),
	parentId		INT REFERENCES ArticleComment(commentId),
	userId			INT REFERENCES UserAccount(userId),
	rating			TINYINT CHECK (rating BETWEEN 1 AND 5),
	content			NVARCHAR(1000),
	status			VARCHAR(10) NOT NULL DEFAULT 'VISIBLE'
			CHECK (status IN ('VISIBLE', 'FLAGGED', 'HIDDEN')),
	createdAt		DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
	CHECK (rating IS NOT NULL OR content IS NOT NULL)
);
CREATE INDEX ixCommentArticle ON ArticleComment(articleId, parentId);

CREATE TABLE BannedWord (
	word			NVARCHAR(100) PRIMARY KEY
);

CREATE TABLE Faq (
	faqId			INT IDENTITY PRIMARY KEY,
	question		NVARCHAR(300) NOT NULL,
	keywords		NVARCHAR(500) NOT NULL,
	answer			NVARCHAR(MAX) NOT NULL,
	isActive		BIT NOT NULL DEFAULT 1
);

-- bookingId la khoa chinh: moi don chi danh gia mot lan.
-- Cham 1-5 sao cho 5 nhom tieu chi, content la ghi chu mo.
CREATE TABLE TourReview (
	bookingId		INT PRIMARY KEY REFERENCES Booking(bookingId),
	guideId			INT REFERENCES UserAccount(userId),
	vehicleRating	TINYINT NOT NULL
			CHECK (vehicleRating BETWEEN 1 AND 5),
	hotelRating		TINYINT NOT NULL
			CHECK (hotelRating BETWEEN 1 AND 5),
	programRating	TINYINT NOT NULL
			CHECK (programRating BETWEEN 1 AND 5),
	guideRating		TINYINT NOT NULL
			CHECK (guideRating BETWEEN 1 AND 5),
	priceRating		TINYINT NOT NULL
			CHECK (priceRating BETWEEN 1 AND 5),
	content			NVARCHAR(1000),
	reply			NVARCHAR(1000),
	status			VARCHAR(10) NOT NULL DEFAULT 'VISIBLE'
			CHECK (status IN ('VISIBLE', 'FLAGGED', 'HIDDEN')),
	createdAt		DATETIME2(0) NOT NULL DEFAULT SYSDATETIME()
);
GO

------------------------------- TRIGGER --------------------------------

-- Chan gui SOS lien tuc trong 2 phut
CREATE TRIGGER trgSosLimit ON SosAlert AFTER INSERT AS
BEGIN
	SET NOCOUNT ON;
	IF EXISTS (SELECT 1 FROM inserted i
			JOIN SosAlert s WITH (UPDLOCK, HOLDLOCK)
				ON s.customerId = i.customerId
				AND s.sosId <> i.sosId
				AND s.createdAt > DATEADD(MINUTE, -2, i.createdAt)
				AND s.createdAt <= i.createdAt)
	BEGIN
		THROW 50001, N'Vui lòng đợi 2 phút để gửi SOS tiếp.', 1;
	END
END;
GO

-- Chi ghi vi tri khi tour dang chay
CREATE TRIGGER trgLocationRunning ON TripLocation AFTER INSERT AS
BEGIN
	SET NOCOUNT ON;
	IF EXISTS (SELECT 1 FROM inserted i
			JOIN Departure d ON d.departureId = i.departureId
			WHERE d.status <> 'RUNNING')
	BEGIN
		THROW 50002, N'Chuyến chưa chạy hoặc đã kết thúc.', 1;
	END
END;
GO

-- So cho mo ban khong vuot qua so ghe cua xe
CREATE TRIGGER trgDepartureSeat ON Departure
AFTER INSERT, UPDATE AS
BEGIN
	SET NOCOUNT ON;
	IF EXISTS (SELECT 1 FROM inserted i
			JOIN DmVehicle v ON v.vehicleId = i.vehicleId
			WHERE i.seatCount > v.seatCount)
	BEGIN
		THROW 50003, N'Số chỗ vượt quá số ghế của xe.', 1;
	END
END;
GO

------------------------- VIEW (BAO CAO) -------------------------------

-- So cho da ban va con lai
CREATE VIEW vwDepartureSeat AS
SELECT d.departureId, d.tourId, d.startAt, d.seatCount,
	ISNULL(SUM(b.adultCount + b.childCount), 0) AS soldCount,
	d.seatCount - ISNULL(SUM(b.adultCount + b.childCount), 0)
		AS freeCount
FROM Departure d
LEFT JOIN Booking b ON b.departureId = d.departureId
	AND (b.status IN ('PENDING', 'CONFIRMED')
		OR (b.status = 'HOLDING' AND b.holdUntil > SYSDATETIME()))
GROUP BY d.departureId, d.tourId, d.startAt, d.seatCount;
GO

-- Bao cao dat tour, don cho xu ly, theo tour/danh muc, doanh thu
-- (admin xem tat ca, nguoi tao tour loc theo creatorId)
CREATE VIEW vwBookingReport AS
SELECT b.bookingId, b.status, b.totalAmount, b.insuranceFee,
	b.createdAt, b.contactName, d.departureId, d.startAt,
	t.tourId, t.tourName, t.tourType, t.creatorId,
	c.categoryId, c.categoryName,
	ISNULL(m.paidAmount, 0) AS paidAmount
FROM Booking b
JOIN Departure d ON d.departureId = b.departureId
JOIN Tour t ON t.tourId = d.tourId
JOIN DmCategory c ON c.categoryId = t.categoryId
LEFT JOIN (
	SELECT bookingId, SUM(CASE direction WHEN 'IN' THEN amount
			ELSE -amount END) AS paidAmount
	FROM CashEntry
	WHERE bookingId IS NOT NULL AND status = 'PAID'
	GROUP BY bookingId
) m ON m.bookingId = b.bookingId;
GO

CREATE VIEW vwPartnerDebt AS
SELECT d.debtId, d.partnerId, d.amount, d.dueDate,
	d.amount - ISNULL(SUM(e.amount), 0) AS remainAmount
FROM PartnerDebt d
LEFT JOIN CashEntry e ON e.debtId = d.debtId
	AND e.direction = 'OUT' AND e.status = 'PAID'
GROUP BY d.debtId, d.partnerId, d.amount, d.dueDate;
GO

-- Tre khi check-in qua 10 phut
CREATE VIEW vwDelayReport AS
SELECT d.departureId, d.tourId, d.startAt,
	COUNT(*) AS checkinCount,
	SUM(CASE WHEN s.delayMinutes > 10 THEN 1 ELSE 0 END)
		AS lateCount,
	MAX(s.delayMinutes) AS maxDelay
FROM Departure d
JOIN StopCheckin s ON s.departureId = d.departureId
GROUP BY d.departureId, d.tourId, d.startAt;
GO

-- Bao cao SOS: thoi gian tiep nhan va xu ly
CREATE VIEW vwSosReport AS
SELECT sosId, departureId, status, handlerId, createdAt,
	DATEDIFF(MINUTE, createdAt, acceptedAt) AS acceptMinutes,
	DATEDIFF(MINUTE, createdAt, resolvedAt) AS resolveMinutes
FROM SosAlert;
GO
