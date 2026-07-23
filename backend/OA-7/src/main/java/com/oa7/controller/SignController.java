package com.oa7.controller;

import com.oa7.service.SignService;
import com.oa7.util.RESP;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 管理员端 - 考勤管理控制器
 * 完整路由前缀：/api/v1/admin/attendance
 */
@RestController
@RequestMapping("/attendance")
public class SignController {

    @Autowired
    private SignService signService;

    @GetMapping("/unsigned")
    public RESP unsigned(@RequestParam(value = "currentPage", defaultValue = "1") int currentPage,
                         @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        return signService.unsignedList(currentPage, pageSize);
    }

    @GetMapping("/today/unsigned")
    public RESP todayUnsigned(@RequestParam(value = "currentPage", defaultValue = "1") int currentPage,
                              @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        return signService.todayUnsignedList(currentPage, pageSize);
    }

    @GetMapping("/signed")
    public RESP signed(@RequestParam(value = "currentPage", defaultValue = "1") int currentPage,
                       @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        return signService.signedList(currentPage, pageSize);
    }

    @GetMapping("/today/signed")
    public RESP todaySigned(@RequestParam(value = "currentPage", defaultValue = "1") int currentPage,
                            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        return signService.todaySignedList(currentPage, pageSize);
    }

    @PutMapping("/{id}/approve")
    public RESP approve(@PathVariable String id) {
        return signService.approve(id);
    }

    @GetMapping("/statistics/chart")
    public RESP chart() {
        return signService.statisticsChart();
    }

    @GetMapping("/daily-statistics")
    public RESP dailyStatistics(@RequestParam(value = "currentPage", defaultValue = "1") int currentPage,
                                @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        return signService.dailyStatistics(currentPage, pageSize);
    }

    @GetMapping("/daily-details")
    public RESP dailyDetails(@RequestParam("date") String date) {
        return signService.dailyDetails(date);
    }
}
