package com.oa7.controller;

import com.oa7.dao.DeptDao;
import com.oa7.pojo.Department;
import com.oa7.util.RESP;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 管理员端 - 部门管理
 * 完整路由前缀：/api/v1/admin/departments
 */
@RestController
@RequestMapping("/departments")
public class DeptController {

    @Autowired
    private DeptDao deptDao;

    @GetMapping
    public RESP list(@RequestParam(value = "currentPage", defaultValue = "0") int currentPage,
                     @RequestParam(value = "pageSize", defaultValue = "0") int pageSize) {
        if (currentPage > 0 && pageSize > 0) {
            PageHelper.startPage(currentPage, pageSize);
            List<Department> list = deptDao.selectByPageHelper();
            PageInfo<Department> pageInfo = new PageInfo<>(list);
            return RESP.ok(pageInfo.getList(), pageInfo.getPageNum(), (int) pageInfo.getTotal());
        }
        return RESP.ok(deptDao.selectByPageHelper());
    }

    @PostMapping
    public RESP add(@RequestBody Department dept) {
        deptDao.addDept(dept);
        return list(1, 10);
    }

    @PutMapping("/{dept_id}")
    public RESP update(@PathVariable int dept_id, @RequestBody Department dept) {
        dept.setDept_id(dept_id);
        deptDao.updateDeptNameById(dept);
        return list(1, 10);
    }
}
