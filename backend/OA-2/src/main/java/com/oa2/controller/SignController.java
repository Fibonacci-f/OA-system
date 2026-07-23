package com.oa2.controller;

import com.oa2.pojo.Emp;
import com.oa2.pojo.Sign;
import com.oa2.service.SignService;
import com.oa2.util.RESP;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;

@RestController
@RequestMapping("/sign")
public class SignController {

    @Autowired
    private SignService signService;

    /**
     * 员工签到
     * 前端可传 Sign 对象（如 sign_address 签到地址），工号/姓名/部门以服务端登录信息为准
     */
    @PostMapping
    public RESP sign(@RequestBody(required = false) Sign sign, HttpSession session) {
        return signService.sign(sign, session);
    }

    /**
     * 查询当前登录员工的签到记录
     */
    @GetMapping("/records")
    public RESP getRecords(HttpSession session) {
        Emp emp = (Emp) session.getAttribute("emp");
        if (emp == null) {
            return RESP.error("未登录");
        }
        return signService.getRecords(emp.getNumber());
    }
}
