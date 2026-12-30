-- Gan goi su kien vao bai viet. Chay MOT LAN.
CREATE TABLE ArticlePackage (
	articleId	INT NOT NULL REFERENCES Article(articleId),
	packageId	INT NOT NULL REFERENCES EventPackage(packageId),
	PRIMARY KEY (articleId, packageId)
);
