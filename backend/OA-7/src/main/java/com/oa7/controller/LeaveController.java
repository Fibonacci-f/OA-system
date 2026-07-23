package com.oa7.controller;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.oa7.dao.LeaveDao;
import com.oa7.pojo.Admin;
import com.oa7.pojo.Leave;
import com.oa7.util.RESP;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 管理端 - 请假审批
 */
@RestController
@RequestMapping("/leave")
public class LeaveController {

    @Autowired
    private LeaveDao leaveDao;

    @GetMapping
    public RESP list(@RequestParam(value = "currentPage", defaultValue = "1") int currentPage,
                     @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                     @RequestParam(value = "status", required = false) String status) {
        PageHelper.startPage(currentPage, pageSize);
        List<Leave> list;
        if (status != null && !status.isEmpty()) {
            list = leaveDao.selectByStatus(status);
        } else {
            list = leaveDao.selectAll();
        }
        PageInfo<Leave> pi = new PageInfo<>(list);
        return RESP.ok(pi.getList(), pi.getPageNum(), (int) pi.getTotal());
    }

    @GetMapping("/{id}")
    public RESP detail(@PathVariable String id) {
        Leave leave = leaveDao.selectById(id);
        if (leave == null) {
            return RESP.error("请假记录不存在");
        }
        return RESP.ok(leave);
    }

    @PutMapping("/{id}/approve")
    public RESP approve(@PathVariable String id, HttpSession session) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            return RESP.error(401, "未登录");
        }
        Leave leave = leaveDao.selectById(id);
        if (leave == null) {
            return RESP.error("请假记录不存在");
        }
        leave.setStatus("已批准");
        leave.setApprover(admin.getName());
        leave.setApprove_time(new Date());
        leave.setRemark(null);
        leaveDao.updateStatus(leave);
        return RESP.ok("审批通过");
    }

    @PutMapping("/{id}/reject")
    public RESP reject(@PathVariable String id, @RequestBody Map<String, String> body, HttpSession session) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            return RESP.error(401, "未登录");
        }
        Leave leave = leaveDao.selectById(id);
        if (leave == null) {
            return RESP.error("请假记录不存在");
        }
        leave.setStatus("已拒绝");
        leave.setApprover(admin.getName());
        leave.setApprove_time(new Date());
        leave.setRemark(body.get("remark"));
        leaveDao.updateStatus(leave);
        return RESP.ok("已拒绝");
    }
}
