CREATE TABLE IF NOT EXISTS rag_chunking_rule (
  id TINYINT PRIMARY KEY,
  max_chars INT NOT NULL,
  overlap_chars INT NOT NULL,
  min_chars INT NOT NULL,
  prefer_paragraph TINYINT NOT NULL DEFAULT 1,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

INSERT INTO rag_chunking_rule(id,max_chars,overlap_chars,min_chars,prefer_paragraph)
VALUES(1,400,60,100,1)
ON DUPLICATE KEY UPDATE id=id;
