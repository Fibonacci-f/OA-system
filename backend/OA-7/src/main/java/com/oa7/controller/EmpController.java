package com.oa7.controller;

import com.oa7.pojo.Emp;
import com.oa7.service.EmpService;
import com.oa7.util.RESP;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 管理员端 - 员工管理控制器
 * 完整路由前缀：/api/v1/admin/employees
 */
@RestController
@RequestMapping("/employees")
public class EmpController {

    @Autowired
    private EmpService empService;

    @GetMapping
    public RESP list(@RequestParam(value = "currentPage", defaultValue = "1") int currentPage,
                     @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        return empService.listEmployees(currentPage, pageSize);
    }

    @GetMapping("/departments")
    public RESP departments() {
        return empService.getDepartments();
    }

    @GetMapping("/duties")
    public RESP duties() {
        return empService.getDuties();
    }

    @PostMapping
    public RESP add(@RequestBody Emp emp) {
        return empService.addEmp(emp);
    }

    @PutMapping("/{number}")
    public RESP update(@PathVariable int number,
                       @RequestBody Emp emp,
                       @RequestParam(value = "currentPage", defaultValue = "1") int currentPage,
                       @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        emp.setNumber(number);
        return empService.updateEmp(emp, currentPage, pageSize);
    }

    @DeleteMapping("/{number}")
    public RESP delete(@PathVariable int number) {
        return empService.deleteEmp(number);
    }
}
