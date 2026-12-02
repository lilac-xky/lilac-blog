package com.lilac.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 设备免密登录凭证
 */
@TableName(value = "user_device")
@Data
public class UserDevice implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 归属用户 id
     */
    private Long userId;

    /**
     * 凭证摘要（SHA-256），不存明文
     */
    private String tokenHash;

    /**
     * 设备展示名，用于「登录设备管理」里让用户认出是哪台
     */
    private String deviceName;

    /**
     * 最近一次使用时间
     */
    private Date lastUsedTime;

    /**
     * 过期时间
     */
    private Date expireTime;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 0正常，1删除（吊销）
     * 必须显式赋初值 0：该列是 NOT NULL 且无默认值兜底，
     * MyBatis-Plus 会把 null 一并写进 INSERT，导致 "Column 'isDeleted' cannot be null"
     */
    @TableLogic
    private Integer isDeleted = 0;
}
