-- Persist real provider-returned embedding vectors locally so semantic search
-- works without fabricating vector IDs or requiring a separate demo store.
SET @has_vector_json := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='knowledge_chunk' AND column_name='vector_json');
SET @sql_vector_json := IF(@has_vector_json=0,'ALTER TABLE knowledge_chunk ADD COLUMN vector_json MEDIUMTEXT NULL AFTER vector_id','SELECT 1'); PREPARE stmt_vector_json FROM @sql_vector_json; EXECUTE stmt_vector_json; DEALLOCATE PREPARE stmt_vector_json;

SET @has_embedding_dimension := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='knowledge_chunk' AND column_name='embedding_dimension');
SET @sql_embedding_dimension := IF(@has_embedding_dimension=0,'ALTER TABLE knowledge_chunk ADD COLUMN embedding_dimension INT NULL AFTER embedding_model','SELECT 1'); PREPARE stmt_embedding_dimension FROM @sql_embedding_dimension; EXECUTE stmt_embedding_dimension; DEALLOCATE PREPARE stmt_embedding_dimension;
