-- 回声音乐 · 管理后台库表（幂等，可重复执行）

CREATE TABLE IF NOT EXISTS admin_user (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  username    VARCHAR(50)  NOT NULL,
  password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 哈希',
  name        VARCHAR(50)  NOT NULL,
  role        VARCHAR(20)  NOT NULL DEFAULT 'OPERATOR' COMMENT 'SUPER_ADMIN/OPERATOR/AUDITOR',
  status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1 启用 0 停用',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_admin_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台账号';

CREATE TABLE IF NOT EXISTS app_user (
  id           BIGINT      NOT NULL AUTO_INCREMENT,
  nickname     VARCHAR(50) NOT NULL,
  avatar_grad  VARCHAR(120)         DEFAULT NULL,
  role         VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT 'USER/MUSICIAN',
  status       VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT 'NORMAL/PENDING/BAN',
  review_count INT         NOT NULL DEFAULT 0,
  created_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_user_status (status),
  KEY idx_user_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='C 端用户';

CREATE TABLE IF NOT EXISTS album (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  title        VARCHAR(120) NOT NULL,
  artist       VARCHAR(80)  NOT NULL,
  genre        VARCHAR(20)  NOT NULL DEFAULT 'OTHER',
  cover_grad   VARCHAR(120)          DEFAULT NULL COMMENT '原型渐变封面，接入真实图后改为 URL',
  cover_url    VARCHAR(255)          DEFAULT NULL,
  release_date DATE                  DEFAULT NULL,
  track_count  INT          NOT NULL DEFAULT 0,
  play_count   BIGINT       NOT NULL DEFAULT 0,
  avg_rating   DECIMAL(2,1) NOT NULL DEFAULT 0.0,
  rating_count INT          NOT NULL DEFAULT 0,
  status       VARCHAR(10)  NOT NULL DEFAULT 'ON' COMMENT 'ON 上架 OFF 下架',
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_album_genre (genre),
  KEY idx_album_status (status),
  KEY idx_album_title (title)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='专辑';

CREATE TABLE IF NOT EXISTS track (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  album_id     BIGINT       NOT NULL,
  seq          INT          NOT NULL DEFAULT 1,
  title        VARCHAR(120) NOT NULL,
  duration_sec INT          NOT NULL DEFAULT 0,
  audio_url    VARCHAR(255)          DEFAULT NULL COMMENT '可播放地址，空表示暂不可听',
  lyric        TEXT                  DEFAULT NULL COMMENT 'LRC 歌词原文，空表示纯音乐',
  source_credit VARCHAR(200)         DEFAULT NULL COMMENT '音频署名（CC BY 要求）',
  license      VARCHAR(40)           DEFAULT NULL COMMENT '音频许可协议',
  PRIMARY KEY (id),
  KEY idx_track_album (album_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='曲目';

-- 老库补列：MySQL 不支持 ADD COLUMN IF NOT EXISTS，用 information_schema 判断后动态执行
SET @c := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'track' AND COLUMN_NAME = 'audio_url');
SET @s := IF(@c = 0, 'ALTER TABLE track ADD COLUMN audio_url VARCHAR(255) DEFAULT NULL', 'DO 0');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'track' AND COLUMN_NAME = 'lyric');
SET @s := IF(@c = 0, 'ALTER TABLE track ADD COLUMN lyric TEXT DEFAULT NULL', 'DO 0');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'track' AND COLUMN_NAME = 'source_credit');
SET @s := IF(@c = 0, 'ALTER TABLE track ADD COLUMN source_credit VARCHAR(200) DEFAULT NULL', 'DO 0');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'track' AND COLUMN_NAME = 'license');
SET @s := IF(@c = 0, 'ALTER TABLE track ADD COLUMN license VARCHAR(40) DEFAULT NULL', 'DO 0');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'app_user' AND COLUMN_NAME = 'avatar_url');
SET @s := IF(@c = 0, 'ALTER TABLE app_user ADD COLUMN avatar_url VARCHAR(255) DEFAULT NULL', 'DO 0');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS review (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  album_id      BIGINT       NOT NULL,
  user_id       BIGINT       NOT NULL,
  rating        TINYINT      NOT NULL DEFAULT 5 COMMENT '1-5 星',
  content       TEXT         NOT NULL,
  status        VARCHAR(10)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
  report_count  INT          NOT NULL DEFAULT 0,
  reject_reason VARCHAR(200)          DEFAULT NULL,
  auditor_id    BIGINT                DEFAULT NULL,
  audited_at    DATETIME              DEFAULT NULL,
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_review_status (status),
  KEY idx_review_album (album_id),
  KEY idx_review_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='乐评';

-- C 端登录凭证。与 app_user 分表存放：
-- app_user 已在用（含种子数据），加列需 ALTER，本文件是幂等的 CREATE IF NOT EXISTS，
-- 拆表可以避免迁移脚本，账号也天然与用户资料解耦。
CREATE TABLE IF NOT EXISTS app_account (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  user_id       BIGINT       NOT NULL COMMENT '对应 app_user.id',
  username      VARCHAR(60)  NOT NULL,
  password_hash VARCHAR(100) NOT NULL COMMENT 'BCrypt',
  last_login_at DATETIME              DEFAULT NULL,
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_account_username (username),
  UNIQUE KEY uk_account_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='C 端账号';

-- 收藏与播放历史（C 端登录态）
CREATE TABLE IF NOT EXISTS favorite (
  id         BIGINT   NOT NULL AUTO_INCREMENT,
  user_id    BIGINT   NOT NULL,
  album_id   BIGINT   NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_fav_user_album (user_id, album_id),
  KEY idx_fav_album (album_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='专辑收藏';

CREATE TABLE IF NOT EXISTS play_history (
  id        BIGINT   NOT NULL AUTO_INCREMENT,
  user_id   BIGINT   NOT NULL,
  track_id  BIGINT   NOT NULL,
  album_id  BIGINT   NOT NULL,
  played_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_hist_user_track (user_id, track_id),
  KEY idx_hist_user_time (user_id, played_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='播放历史';
