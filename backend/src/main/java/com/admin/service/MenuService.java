package com.admin.service;

import com.admin.entity.Menu;
import com.admin.mapper.MenuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MenuService {

    private final MenuMapper menuMapper;

    public List<Menu> getMenuTree() {
        List<Menu> allMenus = menuMapper.findAll();
        return buildTree(allMenus, 0L);
    }

    private List<Menu> buildTree(List<Menu> menus, Long parentId) {
        List<Menu> tree = new ArrayList<>();
        for (Menu menu : menus) {
            if (menu.getParentId().equals(parentId)) {
                menu.setChildren(buildTree(menus, menu.getId()));
                tree.add(menu);
            }
        }
        return tree;
    }

    public List<Menu> getAllMenus() {
        return menuMapper.findAll();
    }

    public Menu getMenuById(Long id) {
        return menuMapper.findById(id);
    }

    public int createMenu(Menu menu) {
        return menuMapper.insert(menu);
    }

    public int updateMenu(Menu menu) {
        return menuMapper.update(menu);
    }

    public int deleteMenu(Long id) {
        return menuMapper.deleteById(id);
    }
}
