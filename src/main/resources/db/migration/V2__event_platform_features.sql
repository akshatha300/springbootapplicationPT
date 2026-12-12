-- Extend the current schema in place. No existing account or event is removed.
ALTER TABLE users MODIFY role VARCHAR(20) NOT NULL DEFAULT 'USER';
ALTER TABLE users ADD COLUMN enabled BOOLEAN NOT NULL DEFAULT TRUE;

CREATE TABLE event_categories (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(80) NOT NULL,
  slug VARCHAR(90) NOT NULL,
  description VARCHAR(500) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_event_categories_slug (slug)
) ENGINE=InnoDB;

INSERT INTO event_categories (name, slug, description) VALUES
 ('Arts & Culture', 'arts-culture', 'Creative gatherings, exhibitions, and cultural events'),
 ('Food & Drink', 'food-drink', 'Shared meals, tastings, and food experiences'),
 ('Fitness & Outdoors', 'fitness-outdoors', 'Movement, sports, and outdoor activities'),
 ('Technology', 'technology', 'Technology, coding, and maker communities'),
 ('Community', 'community', 'Neighborhood and community gatherings'),
 ('Music', 'music', 'Live music and listening events'),
 ('Learning', 'learning', 'Workshops, talks, and skill sharing'),
 ('Wellness', 'wellness', 'Wellbeing and mindful activities')
ON DUPLICATE KEY UPDATE name = VALUES(name);

ALTER TABLE events
  ADD COLUMN category_id BIGINT NULL,
  ADD COLUMN event_type VARCHAR(20) NOT NULL DEFAULT 'IN_PERSON',
  ADD COLUMN poster_url VARCHAR(500) NULL,
  ADD COLUMN registration_deadline DATETIME(6) NULL,
  ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED',
  ADD COLUMN version BIGINT NOT NULL DEFAULT 0,
  ADD KEY ix_events_starts_at (starts_at),
  ADD KEY ix_events_location (location),
  ADD KEY ix_events_category (category_id),
  ADD KEY ix_events_type_status (event_type, status),
  ADD CONSTRAINT fk_events_category FOREIGN KEY (category_id) REFERENCES event_categories(id);

CREATE TABLE event_registrations (
  id BIGINT NOT NULL AUTO_INCREMENT,
  event_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'REGISTERED',
  registered_at DATETIME(6) NOT NULL,
  cancelled_at DATETIME(6) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_registration_event_user (event_id, user_id),
  KEY ix_registration_user_status (user_id, status),
  KEY ix_registration_event_status (event_id, status),
  CONSTRAINT fk_registration_event FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE,
  CONSTRAINT fk_registration_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

INSERT IGNORE INTO event_registrations (event_id, user_id, status, registered_at)
SELECT event_id, user_id, 'REGISTERED', CURRENT_TIMESTAMP(6) FROM event_attendees;

CREATE TABLE event_bookmarks (
  id BIGINT NOT NULL AUTO_INCREMENT,
  event_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_bookmark_event_user (event_id, user_id),
  KEY ix_bookmark_user_created (user_id, created_at),
  CONSTRAINT fk_bookmark_event FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE,
  CONSTRAINT fk_bookmark_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE user_profiles (
  user_id BIGINT NOT NULL,
  bio VARCHAR(1000) NULL,
  location VARCHAR(160) NULL,
  avatar_url VARCHAR(500) NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (user_id),
  CONSTRAINT fk_profile_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE event_reviews (
  id BIGINT NOT NULL AUTO_INCREMENT,
  event_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  rating TINYINT NOT NULL,
  comment VARCHAR(2000) NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_review_event_user (event_id, user_id),
  KEY ix_reviews_event_created (event_id, created_at),
  CONSTRAINT fk_review_event FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE,
  CONSTRAINT fk_review_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT ck_review_rating CHECK (rating BETWEEN 1 AND 5)
) ENGINE=InnoDB;

CREATE TABLE notifications (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  type VARCHAR(40) NOT NULL,
  message VARCHAR(500) NOT NULL,
  event_id BIGINT NULL,
  read_at DATETIME(6) NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  KEY ix_notifications_user_created (user_id, created_at),
  CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_notification_event FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE admin_activity (
  id BIGINT NOT NULL AUTO_INCREMENT,
  actor_id BIGINT NULL,
  action VARCHAR(80) NOT NULL,
  target_type VARCHAR(40) NOT NULL,
  target_id BIGINT NULL,
  details VARCHAR(1000) NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  KEY ix_admin_activity_created (created_at),
  KEY ix_admin_activity_actor (actor_id),
  CONSTRAINT fk_admin_activity_actor FOREIGN KEY (actor_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB;
