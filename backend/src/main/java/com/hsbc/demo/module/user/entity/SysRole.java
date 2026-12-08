package com.hsbc.demo.module.user.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 角色字典实体，对应 sys_role 表。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SysRole {

    private String roleCode;
    private String roleName;
    private String description;
}
