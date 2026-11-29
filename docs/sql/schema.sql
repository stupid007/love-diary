-- ============================================================
-- 恋爱日记 - 数据库结构
-- 执行方式：
--   mysql -uroot -p < docs/sql/schema.sql
-- 或在 MySQL 客户端里直接粘贴执行
-- ============================================================

CREATE DATABASE IF NOT EXISTS love_diary
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE love_diary;

-- ------------------------------------------------------------
-- 用户表
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `username`    VARCHAR(50)  NOT NULL                COMMENT '登录名',
    `password`    VARCHAR(255) NOT NULL                COMMENT 'BCrypt 密文，固定 60 字符，留足余量',
    `nick_name`   VARCHAR(50)  DEFAULT NULL            COMMENT '昵称',
    `deleted`     TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除：0未删 1已删',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
                                        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = '用户表';

-- ============================================================
-- 踩坑记录（都是本表实际踩过的）
-- ============================================================
-- 1. 逻辑删除列不要叫 `delete`！
--    delete / update / insert / select / order / group 等都是 MySQL 保留字。
--    用作列名时，MP 生成的 SQL（WHERE delete = 0）会直接语法报错 1064。
--    统一用 `deleted`，实体字段也用 deleted，靠下划线转驼峰自动映射。
--
-- 2. 逻辑删除列必须 NOT NULL DEFAULT 0。
--    实体里 @TableLogic 字段如果为 null，MP 默认（NOT_NULL 策略）会把它从
--    INSERT 语句里省掉。此时若列既 NOT NULL 又没默认值，就会报：
--      Field 'deleted' doesn't have a default value
--
-- 3. 不要用 tinyint(2) unsigned zerofill。
--    (2) 只是显示宽度、zerofill 是数字补零，都是早期 MySQL 的遗留写法，
--    MySQL 8 已废弃，直接写 TINYINT 即可。
--
-- 4. update_time 要带 ON UPDATE CURRENT_TIMESTAMP，否则更新时不会自动刷新。
-- ============================================================
