-- Chạy một lần trên database đang dùng, trước khi deploy
ALTER TABLE SupportMessage ADD messageType VARCHAR(10) NOT NULL
	DEFAULT 'TEXT' CHECK (messageType IN ('TEXT', 'IMAGE', 'LOCATION'));
