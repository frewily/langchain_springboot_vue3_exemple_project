package com.admin.mapper;

import com.admin.entity.Menu;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface MenuMapper {
    
    @Select("SELECT * FROM sys_menu WHERE status = 1 ORDER BY sort_order ASC")
    List<Menu> findAll();
    
    @Select("SELECT * FROM sys_menu WHERE parent_id = #{parentId} AND status = 1 ORDER BY sort_order ASC")
    List<Menu> findByParentId(Long parentId);
    
    @Select("SELECT * FROM sys_menu WHERE id = #{id}")
    Menu findById(Long id);
    
    @Insert("INSERT INTO sys_menu (parent_id, menu_name, path, component, icon, sort_order, menu_type, visible, status) " +
            "VALUES (#{parentId}, #{menuName}, #{path}, #{component}, #{icon}, #{sortOrder}, #{menuType}, #{visible}, #{status})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Menu menu);
    
    @Update("UPDATE sys_menu SET menu_name = #{menuName}, path = #{path}, component = #{component}, " +
            "icon = #{icon}, sort_order = #{sortOrder}, visible = #{visible}, status = #{status} WHERE id = #{id}")
    int update(Menu menu);
    
    @Delete("DELETE FROM sys_menu WHERE id = #{id}")
    int deleteById(Long id);
}
