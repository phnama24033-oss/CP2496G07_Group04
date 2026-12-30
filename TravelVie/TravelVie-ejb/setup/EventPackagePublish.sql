-- Danh dau goi da dang bai. Chay MOT LAN.
IF COL_LENGTH(N'dbo.EventPackage', N'publishedAt') IS NULL
	ALTER TABLE dbo.EventPackage ADD publishedAt DATETIME2(0) NULL;
