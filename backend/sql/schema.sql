-- 归物 · 校园失物招领平台 建表脚本
-- 使用方式：mysql --default-character-set=utf8mb4 -uroot -p < sql/schema.sql

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS guiwu
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE guiwu;

-- 用户表（沿用原工程结构）
CREATE TABLE IF NOT EXISTS `user` (
    `id`         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `username`   VARCHAR(50)  NOT NULL COMMENT '用户名',
    `email`      VARCHAR(100) NOT NULL COMMENT '邮箱',
    `phone`      VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    `password`   VARCHAR(255) NOT NULL COMMENT 'BCrypt 密码',
    `nickname`   VARCHAR(50)  DEFAULT NULL COMMENT '昵称',
    `avatar`     VARCHAR(255) DEFAULT NULL COMMENT '头像',
    `gender`     INT          DEFAULT 0 COMMENT '性别 0未知 1男 2女',
    `birthday`   DATE         DEFAULT NULL COMMENT '生日',
    `user_type`  INT          DEFAULT 1 COMMENT '1普通用户 2管理员',
    `status`     INT          DEFAULT 1 COMMENT '0禁用 1正常',
    `created_at` DATETIME     DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    UNIQUE KEY `uk_email` (`email`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='用户表';

-- 物品表：同时承载“丢失”和“拾取”两条信息
CREATE TABLE IF NOT EXISTS `lost_item` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '物品ID',
    `user_id`     BIGINT       NOT NULL COMMENT '发布人ID',
    `item_type`   VARCHAR(10)  NOT NULL COMMENT 'LOST丢失 / FOUND拾取',
    `title`       VARCHAR(100) NOT NULL COMMENT '标题',
    `description` VARCHAR(1000) DEFAULT NULL COMMENT '描述',
    `category`    VARCHAR(30)  NOT NULL COMMENT '分类',
    `area`        VARCHAR(30)  DEFAULT NULL COMMENT '校区/区域',
    `location`    VARCHAR(200) DEFAULT NULL COMMENT '具体地点',
    `event_time`  DATETIME     DEFAULT NULL COMMENT '丢失/拾取时间',
    `contact`     VARCHAR(100) DEFAULT NULL COMMENT '联系方式，认领通过后展示',
    `cover_url`   VARCHAR(255) DEFAULT NULL COMMENT '封面图片路径',
    `image_hash`  BIGINT       DEFAULT NULL COMMENT '64位图像指纹',
    `status`      VARCHAR(20)  NOT NULL DEFAULT 'PUBLISHED' COMMENT 'PUBLISHED/CLAIMING/COMPLETED/OFFLINE',
    `match_count` INT          NOT NULL DEFAULT 0 COMMENT '匹配数量',
    `created_at`  DATETIME     DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_item_type_status` (`item_type`, `status`),
    KEY `idx_item_category` (`category`),
    KEY `idx_item_user` (`user_id`),
    KEY `idx_item_created` (`created_at`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='失物/拾取物品表';

-- 匹配记录表：lost_item_id 固定存放“丢失”一侧，found_item_id 固定存放“拾取”一侧
CREATE TABLE IF NOT EXISTS `item_match` (
    `id`           BIGINT        NOT NULL AUTO_INCREMENT,
    `lost_item_id` BIGINT        NOT NULL COMMENT '丢失物品ID',
    `found_item_id` BIGINT       NOT NULL COMMENT '拾取物品ID',
    `score`        DECIMAL(5, 4) NOT NULL COMMENT '综合相似度 0-1',
    `image_score`  DECIMAL(5, 4) DEFAULT NULL COMMENT '图像相似度',
    `text_score`   DECIMAL(5, 4) DEFAULT NULL COMMENT '文本相似度',
    `status`       VARCHAR(20)   NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/CONFIRMED/IGNORED',
    `created_at`   DATETIME      DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_match_pair` (`lost_item_id`, `found_item_id`),
    KEY `idx_match_lost` (`lost_item_id`),
    KEY `idx_match_found` (`found_item_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='物品匹配记录表';

-- 认领单表：active_key 在认领进行中时等于 item_id，结束后置 NULL。
-- MySQL 唯一索引允许多个 NULL，因此同一物品同时只能存在一笔进行中的认领。
CREATE TABLE IF NOT EXISTS `claim` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT,
    `item_id`      BIGINT       NOT NULL COMMENT '被认领的物品ID',
    `match_id`     BIGINT       DEFAULT NULL COMMENT '来源匹配记录ID',
    `applicant_id` BIGINT       NOT NULL COMMENT '申请认领人ID',
    `owner_id`     BIGINT       NOT NULL COMMENT '物品发布人ID',
    `message`      VARCHAR(500) DEFAULT NULL COMMENT '认领说明',
    `status`       VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED/COMPLETED',
    `active_key`   BIGINT       DEFAULT NULL COMMENT '进行中=item_id，结束后=NULL',
    `created_at`   DATETIME     DEFAULT CURRENT_TIMESTAMP,
    `handled_at`   DATETIME     DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_claim_item_active` (`item_id`, `active_key`),
    KEY `idx_claim_applicant` (`applicant_id`),
    KEY `idx_claim_owner` (`owner_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='认领单表';

-- 站内通知表
CREATE TABLE IF NOT EXISTS `notification` (
    `id`         BIGINT       NOT NULL AUTO_INCREMENT,
    `user_id`    BIGINT       NOT NULL COMMENT '接收人ID',
    `biz_type`   VARCHAR(30)  NOT NULL COMMENT 'MATCH/CLAIM/CLAIM_RESULT/SYSTEM',
    `title`      VARCHAR(100) NOT NULL,
    `content`    VARCHAR(500) DEFAULT NULL,
    `related_id` BIGINT       DEFAULT NULL COMMENT '关联业务ID',
    `is_read`    TINYINT      NOT NULL DEFAULT 0 COMMENT '0未读 1已读',
    `created_at` DATETIME     DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_notify_user_read` (`user_id`, `is_read`),
    KEY `idx_notify_created` (`created_at`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='站内通知表';
