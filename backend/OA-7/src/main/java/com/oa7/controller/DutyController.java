package com.oa7.controller;

import com.oa7.dao.DutyDao;
import com.oa7.pojo.Duty;
import com.oa7.util.RESP;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 管理员端 - 职务管理
 * 完整路由前缀：/api/v1/admin/duties
 */
@RestController
@RequestMapping("/duties")
public class DutyController {

    @Autowired
    private DutyDao dutyDao;

    @GetMapping
    public RESP list() {
        return RESP.ok(dutyDao.selectByPageHelper());
    }

    @PostMapping
    public RESP add(@RequestBody Duty duty) {
        dutyDao.addDuty(duty);
        return RESP.ok("true");
    }

    @PutMapping("/{duty_id}")
    public RESP update(@PathVariable int duty_id, @RequestBody Duty duty) {
        duty.setDuty_id(duty_id);
        dutyDao.updateDutyNameById(duty);
        return RESP.ok("true");
    }
}
