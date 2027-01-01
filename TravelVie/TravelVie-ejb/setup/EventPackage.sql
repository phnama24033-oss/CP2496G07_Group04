-- Goi su kien mau va yeu cau dat goi. Chay MOT LAN, chi them bang moi.
CREATE TABLE EventPackage (
	packageId		INT IDENTITY PRIMARY KEY,
	packageName		NVARCHAR(200) NOT NULL,
	eventType		NVARCHAR(100) NOT NULL,
	description		NVARCHAR(MAX),
	imageUrl		VARCHAR(500),
	locationName	NVARCHAR(255),
	latitude		DECIMAL(9,6),
	longitude		DECIMAL(9,6),
	minGuests		INT NOT NULL CHECK (minGuests > 0),
	maxGuests		INT NOT NULL,
	basePrice		DECIMAL(18,2) NOT NULL CHECK (basePrice >= 0),
	status			VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
		CHECK (status IN ('DRAFT','PENDING','APPROVED','REJECTED','HIDDEN')),
	creatorId		INT NOT NULL REFERENCES UserAccount(userId),
	createdAt		DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
	reviewerId		INT REFERENCES UserAccount(userId),
	reviewNote		NVARCHAR(500),
	publishedAt		DATETIME2(0) NULL,
	CHECK (maxGuests >= minGuests)
);

CREATE TABLE EventPackageRequest (
	requestId		INT IDENTITY PRIMARY KEY,
	packageId		INT NOT NULL REFERENCES EventPackage(packageId),
	customerId		INT NOT NULL REFERENCES UserAccount(userId),
	startAt			DATETIME2(0) NOT NULL,
	guestCount		INT NOT NULL CHECK (guestCount > 0),
	note			NVARCHAR(500),
	status			VARCHAR(20) NOT NULL DEFAULT 'NEW'
		CHECK (status IN ('NEW','CONSULTING','CONFIRMED','CANCELLED')),
	handlerId		INT REFERENCES UserAccount(userId),
	eventId			INT REFERENCES EventPlan(eventId),
	createdAt		DATETIME2(0) NOT NULL DEFAULT SYSDATETIME()
);
