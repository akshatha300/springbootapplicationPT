-- Keep the Java integer rating field and SQL type aligned across MySQL versions.
ALTER TABLE event_reviews MODIFY rating INT NOT NULL;
