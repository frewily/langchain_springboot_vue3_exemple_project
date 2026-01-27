package com.admin.entity;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class Menu {
    private Long id;
    private Long parentId;
    private String menuName;
    private String path;
    private String component;
    private String icon;
    private Integer sortOrder;
    private Integer menuType;
    private Integer visible;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    
    private List<Menu> children;
}
