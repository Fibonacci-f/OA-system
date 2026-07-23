package com.oa2.controller;

import com.oa2.service.EmpService;
import com.oa2.pojo.Emp;
import com.oa2.service.impl.EmpServiceImpl;
import com.oa2.util.RESP;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;

@RestController
@RequestMapping
public class EmpController {

   @Autowired
   private EmpService service;

    @PostMapping("/login")
    public String login(@RequestBody Emp emp,HttpSession session) {
        return service.emplogin(emp,session);
    }

    @GetMapping("/profile")
    public RESP getprofile(HttpSession session){
        Emp emp = (Emp)session.getAttribute("emp");
        return RESP.ok(emp);
    }

    //oldPassword  旧的密码  用来和数据库进行匹配
    //emp.getPassword  新密码
    @PutMapping("/password")
    public String updatePassword(@RequestBody Emp emp,@RequestParam("oldPassword") String oldPassword){

        return service.updateEmpPassword(emp,oldPassword);

    }

    @PutMapping("/profile")
    public RESP updateEmp(@RequestBody Emp emp, HttpSession session){
        return service.updateEmp(emp, session);
    }

    // 员工退出登录：清除 session 中的登录态
    @PostMapping("/logout")
    public RESP logout(HttpSession session) {
        session.removeAttribute("emp");
        return RESP.ok("退出登录成功");
    }
}
