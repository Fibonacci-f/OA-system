package com.oa7.controller;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.oa7.dao.ReimburseDao;
import com.oa7.pojo.Admin;
import com.oa7.pojo.Reimburse;
import com.oa7.util.RESP;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 管理端 - 报销审批
 */
@RestController
@RequestMapping("/reimburse")
public class ReimburseController {

    @Autowired
    private ReimburseDao reimburseDao;

    @GetMapping
    public RESP list(@RequestParam(value = "currentPage", defaultValue = "1") int currentPage,
                     @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                     @RequestParam(value = "status", required = false) String status) {
        PageHelper.startPage(currentPage, pageSize);
        List<Reimburse> list;
        if (status != null && !status.isEmpty()) {
            list = reimburseDao.selectByStatus(status);
        } else {
            list = reimburseDao.selectAll();
        }
        PageInfo<Reimburse> pi = new PageInfo<>(list);
        return RESP.ok(pi.getList(), pi.getPageNum(), (int) pi.getTotal());
    }

    @GetMapping("/{id}")
    public RESP detail(@PathVariable String id) {
        Reimburse r = reimburseDao.selectById(id);
        if (r == null) {
            return RESP.error("报销记录不存在");
        }
        return RESP.ok(r);
    }

    @PutMapping("/{id}/approve")
    public RESP approve(@PathVariable String id, HttpSession session) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            return RESP.error(401, "未登录");
        }
        Reimburse r = reimburseDao.selectById(id);
        if (r == null) {
            return RESP.error("报销记录不存在");
        }
        r.setStatus("已批准");
        r.setApprover(admin.getName());
        r.setApprove_time(new Date());
        r.setRemark(null);
        reimburseDao.updateStatus(r);
        return RESP.ok("审批通过");
    }

    @PutMapping("/{id}/reject")
    public RESP reject(@PathVariable String id, @RequestBody Map<String, String> body, HttpSession session) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            return RESP.error(401, "未登录");
        }
        Reimburse r = reimburseDao.selectById(id);
        if (r == null) {
            return RESP.error("报销记录不存在");
        }
        r.setStatus("已拒绝");
        r.setApprover(admin.getName());
        r.setApprove_time(new Date());
        r.setRemark(body.get("remark"));
        reimburseDao.updateStatus(r);
        return RESP.ok("已拒绝");
    }
}
