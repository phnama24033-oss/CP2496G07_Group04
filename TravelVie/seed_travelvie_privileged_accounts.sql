USE TourManagement;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO

IF EXISTS (
	SELECT 1
	FROM dbo.UserAccount
	WHERE email IN (
		'admin@gmail.com',
		'dieuhanh@gmail.com',
		'taotour@gmail.com'
	)
)
BEGIN
	THROW 50020, N'Một hoặc nhiều email đã tồn tại. Không có tài khoản nào được tạo.', 1;
END;
GO

BEGIN TRY
	BEGIN TRANSACTION;

	INSERT INTO dbo.UserAccount
		(roleName, fullName, email, passwordHash, failedCount, status)
	VALUES
		('ADMIN', N'Admin TravelVie', 'admin@gmail.com',
		 'pbkdf2$120000$4hiyCGh8HVpT75njBu8rHw==$b3Pr2vWEzen8UcS/4yw8lc9JAMzhWlMvfMNJIPTBP1Q=', 0, 'ACTIVE'),
		('OPERATOR', N'Dieu hanh TravelVie', 'dieuhanh@gmail.com',
		 'pbkdf2$120000$Ewa58EsBd+ZTut4/OrczLg==$xVcE5kruTOiY01KGQi2hM1fOROJty63Xanj0Dko20pk=', 0, 'ACTIVE'),
		('OPERATOR', N'Nguoi tao tour TravelVie', 'taotour@gmail.com',
		 'pbkdf2$120000$7EC6PMk3Q+xM0OeqWqDeeg==$GweuOWdMrADvv1uOU+cNyeny1ZZ4OtjrdoWT0iFaGvo=', 0, 'ACTIVE');

	COMMIT TRANSACTION;
END TRY
BEGIN CATCH
	IF @@TRANCOUNT > 0
		ROLLBACK TRANSACTION;
	THROW;
END CATCH;
GO
