USE TourManagement;
GO

IF OBJECT_ID(N'dbo.CashEntry', N'U') IS NULL
	THROW 50001, 'Table dbo.CashEntry was not found.', 1;
IF OBJECT_ID(N'dbo.TaxDeclaration', N'U') IS NULL
	THROW 50002, 'Table dbo.TaxDeclaration was not found.', 1;
GO

IF COL_LENGTH(N'dbo.CashEntry', N'taxDeclarationId') IS NULL
	ALTER TABLE dbo.CashEntry ADD taxDeclarationId int NULL;
GO

IF NOT EXISTS (
	SELECT 1 FROM sys.foreign_keys
	WHERE name = N'FK_CashEntry_TaxDeclaration'
		AND parent_object_id = OBJECT_ID(N'dbo.CashEntry')
)
	ALTER TABLE dbo.CashEntry WITH CHECK
		ADD CONSTRAINT FK_CashEntry_TaxDeclaration
		FOREIGN KEY (taxDeclarationId)
		REFERENCES dbo.TaxDeclaration (declarationId);
GO

IF NOT EXISTS (
	SELECT 1 FROM sys.indexes
	WHERE name = N'IX_CashEntry_taxDeclarationId'
		AND object_id = OBJECT_ID(N'dbo.CashEntry')
)
	CREATE INDEX IX_CashEntry_taxDeclarationId
		ON dbo.CashEntry (taxDeclarationId, status, entryType);
GO

UPDATE entry
SET taxDeclarationId = matched.declarationId
FROM dbo.CashEntry AS entry
CROSS APPLY (
	SELECT TOP (1) declaration.declarationId
	FROM dbo.TaxDeclaration AS declaration
	WHERE entry.note LIKE N'Nộp thuế kỳ '
			+ RIGHT(N'0' + CONVERT(nvarchar(2),
					MONTH(declaration.periodMonth)), 2)
			+ N'/' + CONVERT(nvarchar(4),
					YEAR(declaration.periodMonth)) + N'.%'
	ORDER BY declaration.declarationId
) AS matched
WHERE entry.taxDeclarationId IS NULL
	AND entry.entryType = N'TAX'
	AND entry.direction = N'OUT';
GO

UPDATE offsetEntry
SET taxDeclarationId = originalEntry.taxDeclarationId
FROM dbo.CashEntry AS offsetEntry
JOIN dbo.CashEntry AS originalEntry
	ON offsetEntry.note LIKE N'Bù trừ dòng '
		+ originalEntry.referenceCode + N'%'
WHERE offsetEntry.taxDeclarationId IS NULL
	AND offsetEntry.entryType = N'TAX'
	AND offsetEntry.direction = N'IN'
	AND originalEntry.entryType = N'TAX'
	AND originalEntry.direction = N'OUT'
	AND originalEntry.taxDeclarationId IS NOT NULL;
GO
